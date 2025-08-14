/**
 * ProcessSched 是一个高级线程调度控制器，用于根据预设策略或直接API调用，
 * 精细化地调整指定进程内特定线程的调度策略和优先级。
 * 它旨在优化关键应用场景（如应用启动、游戏、重负载计算）的性能，
 * 并在任务结束后自动恢复线程状态，以平衡性能与功耗。
 *
 * <h3>核心功能:</h3>
 * <ul>
 *   <li><b>策略驱动调度 (Policy-Driven Scheduling):</b> 通过 {@link #doAction} 方法接收一个包含详细规则的策略。
 *       这是该类的核心工作流程。</li>
 *   <li><b>直接API调用 (Direct API Calls):</b> 提供 {@link #scheduleBoostRRForThread} 接口，允许外部调用者
 *       按需对特定线程进行即时的性能提升（boost）或恢复。这部分API主要用于简单的提速场景或开发调试。</li>
 *   <li><b>异步执行:</b> 所有调度相关的操作都在一个独立的后台 {@link HandlerThread} 中执行，避免阻塞调用者线程。</li>
 *   <li><b>状态保存与恢复:</b>
 *     <ul>
 *       <li>对于有持续时间的提升，任务到期后会自动恢复线程的原始调度状态。</li>
 *       <li>对于前台应用提升，当应用切换到后台时，需要外部机制调用 {@link #restoreThread()} 来恢复状态。</li>
 *     </ul>
 *   </li>
 * </ul>
 *
 * <h3>工作流程图 (文字版):</h3>
 * <pre>
 * [调用方]
 *    |
 *    v
 * [ProcessSched 类]
 *    |
 *    +-------------------------------------------------+
 *    |                                                 |
 *    v                                                 v
 * [主工作流程: doAction(策略)]                      [直接控制/测试API: scheduleBoostRRForThread(...)]
 *    |                                                 |
 *    | 1. 解析基本参数 (processName, duration...)        | 1. 根据 tid 或 threadName 确定目标
 *    | 2. 获取 PID                                      |
 *    | 3. 调用 updateSchedProcessInfo                   |
 *    |    - 将 List<ThreadRule> 规则转换为               |
 *    |      以线程名为Key的HashMap，方便快速查找           |
 *    |                                                 |
 *    v                                                 v
 * [封装成调度任务 (Runnable)]                     [封装成 BOOST_PR Message]
 *    |                                                 |
 *    +-----------------+-------------------------------+
 *                      |
 *                      v
 * [后台 HandlerThread 队列]
 *                      |
 *                      v
 * [后台 Handler 执行]
 *    |
 *    +--> [任务类型?] ---------------------------------+
 *    |                                                |
 *    v                                                v
 * [调度任务 (来自doAction)]:                            [BOOST_PR (来自直接API)]:
 *  1. 遍历 /proc/[pid]/task/ 下所有线程              1. 根据 boost 参数应用或恢复 SCHED_RR
 *  2. 读取每个线程的名字 (comm)
 *  3. 在准备好的HashMap中查找该线程有无规则
 *  4. (若有) 保存当前调度状态
 *  5.        应用新调度策略/优先级
 *  6. (若有duration) 发送延迟恢复(DEBOOST)消息
 *
 * [延迟恢复消息 (DEBOOST)]:
 *  1. 恢复已保存的线程状态
 * </pre>
 */
package com.rockchip.server.action;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.os.Process;
import android.os.Trace;
import android.util.Slog;

import com.rockchip.policy.PolicyInfo;
import com.rockchip.poweradapter.PowerHALManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProcessSched {
    private static final String TAG = ProcessSched.class.getSimpleName();
    private static Boolean DEBUG = false;

    private Handler mHandler;
    private static final long SCHED_TUNNING_DELAY = 3000;
    private static final int MSG_DEBOOST = 0;
    private static final int MSG_BOOST_PR = 1;

    public ProcessSchedBoostInfo mForegroundScheduleThreads;
    public final HashMap<Integer, ProcessSchedBoostInfo> mSettingOldThreads = new HashMap<>();
    private final SchedTunningRunnable mSchedTunningRunnable = new SchedTunningRunnable();

    private final PowerHALManager mPowerHALManager;

    public ProcessSched(Context context) {
        setupHanler();
        mPowerHALManager = PowerHALManager.getInstance(context);
    }

    private void setupHanler() {
        HandlerThread thread = new HandlerThread(TAG);
        thread.start();

        mHandler = new Handler(thread.getLooper()) {
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case MSG_DEBOOST:
                        int pid = msg.arg1;
                        if (mSettingOldThreads.get(pid) != null) {
                            if (mForegroundScheduleThreads == null || mForegroundScheduleThreads.pid != pid) {
                                scheduleBoost(mSettingOldThreads.get(pid));
                            }
                            mSettingOldThreads.remove(pid);
                        }
                        // Trace.asyncTraceEnd(TRACE_TAG_ACTIVITY_MANAGER, "schedule Boost for :" + pid, 0);
                        break;
                    case MSG_BOOST_PR:
                        handleScheduleBoostRRForApp(msg);
                        return;
                    default:
                        break;
                }
            }
        };
    }

    public boolean switchDebug() {
        DEBUG = !DEBUG;
        return DEBUG;
    }

    //================================================================================
    //== 主工作流程: 由策略驱动 (Policy-Driven Main Workflow)
    //================================================================================

    @SuppressWarnings("unchecked")
    public void doAction(PolicyInfo.ExecutableAction action, String runtimeData) {
        Map<String, Object> params = action.getParams();
        if (params == null) return;

        SchedProcessInfo schedProcessInfo = new SchedProcessInfo();

        String processName = asString(params.get("processName"));
        if (processName == null) {
            Slog.w(TAG, "ProcessSched action is missing 'processName' in params. Assuming restoreThread.");
            restoreThread();
            return;
        }
        schedProcessInfo.processName = processName;

        Object durationObj = params.get("duration");
        if (durationObj instanceof Number) {
            schedProcessInfo.duration = ((Number) durationObj).intValue();
        } else {
            schedProcessInfo.duration = 0; // Default to foreground boost
        }

        Object threadRulesObj = params.get("thread_rules");
        if (!(threadRulesObj instanceof List)) {
            Slog.w(TAG, "ProcessSched action is missing 'thread_rules' or it's not a list.");
            return;
        }

        int pid = getPidByName(processName);
        if (pid == -1) {
            if (DEBUG) Slog.w(TAG, "Could not find PID for process: " + processName);
            return;
        }
        schedProcessInfo.pid = pid;

        List<PolicyInfo.ThreadRule> threadRules = (List<PolicyInfo.ThreadRule>) threadRulesObj;
        if (!updateSchedProcessInfo(threadRules, schedProcessInfo)) {
            Slog.e(TAG, "Failed to parse thread rules for " + processName);
            return;
        }

        if (DEBUG) {
            Slog.d(TAG, "Handling ProcessSched for " + processName +
                " (pid: " + pid + ") duration: " + schedProcessInfo.duration +
                " threadRules: " + threadRules.size());
        }

        mSchedTunningRunnable.setSchedProcessInfo(schedProcessInfo);
        mSchedTunningRunnable.setTopAppPid(schedProcessInfo.pid);

        if (schedProcessInfo.duration > 0) {
            if (mForegroundScheduleThreads != null && mForegroundScheduleThreads.pid == mSchedTunningRunnable.topAppPid) {
                Slog.i(TAG, "don't change sched in game mode");
                return;
            }
            // Trace.asyncTraceBegin(TRACE_TAG_ACTIVITY_MANAGER, "schedule Boost for :" + mSchedTunningRunnable.topAppPid, 0);
            mHandler.post(mSchedTunningRunnable);
            Message msg = new Message();
            msg.what = MSG_DEBOOST;
            msg.arg1 = mSchedTunningRunnable.topAppPid;
            mHandler.sendMessageDelayed(msg, schedProcessInfo.duration);
        } else {
            if (mForegroundScheduleThreads != null && mForegroundScheduleThreads.boostThreads != null) {
                boolean appSwitch = !(schedProcessInfo.pid == mForegroundScheduleThreads.pid);
                if (appSwitch) {
                    Slog.i(TAG, "tunningThreadPrio appSwitch");
                    mHandler.removeCallbacks(mSchedTunningRunnable);
                    restoreThread();
                } else {
                    if (mForegroundScheduleThreads.boostThreads.size() == 1) {
                        mHandler.post(mSchedTunningRunnable);
                        return;
                    }
                }
            }
            mHandler.postDelayed(mSchedTunningRunnable, SCHED_TUNNING_DELAY);
        }
    }
    
    private boolean updateSchedProcessInfo(List<PolicyInfo.ThreadRule> threadRules, SchedProcessInfo schedProcessInfo) {
        if (threadRules == null || schedProcessInfo == null) {
            return false;
        }

        try {
            for (PolicyInfo.ThreadRule rule : threadRules) {
                String threadName = rule.getThreadName();
                String sched = rule.getSched();
                Integer priority = rule.getPriority();

                if (threadName == null || sched == null || priority == null) {
                    Slog.w(TAG, "Skipping invalid thread rule: " + rule);
                    continue;
                }

                ThreadInfo threadInfo = new ThreadInfo();
                String threadNameTrim = threadName.trim();
                String threadTemp = threadNameTrim;
                if (threadNameTrim.equals("UI Thread") && schedProcessInfo.pid > 0) {
                    threadTemp = schedProcessInfo.processName;
                }
                // Linux kernel thread name is limited to 15 characters
                if (threadTemp.length() > 15) {
                    threadTemp = threadTemp.substring(threadTemp.length() - 15);
                }

                threadInfo.thread = threadTemp;
                threadInfo.schedClass = transferSchedPolicy(sched.trim());
                threadInfo.prio = priority;
                threadInfo.cpuMask = rule.getCpuMaskInt();

                if (DEBUG) {
                    Slog.d(TAG, "Parsed rule - Thread: " + threadInfo.thread +
                        ", Sched: " + sched.trim() + "(" + threadInfo.schedClass + ")" +
                        ", Prio: " + threadInfo.prio +
                        ", CpuMask: " + threadInfo.cpuMask);
                }
                schedProcessInfo.schedThreadInfos.put(threadInfo.thread, threadInfo);
            }
        } catch (Exception e) {
            Slog.e(TAG, "Error parsing thread rules", e);
            return false;
        }
        return true;
    }

    private void schedThreadPrio(int pid, SchedProcessInfo schedProcessInfo) {
        if (pid == 0) return;

        if (DEBUG) Slog.d(TAG, "schedThreadPrio pid: " + pid + ", processName = " + schedProcessInfo.processName);
        
        HashMap<Integer, ThreadInfo> oldTids = new HashMap<>();
        HashMap<Integer, ThreadInfo> newTids = new HashMap<>();

        synchronized (this) {
            File procTaskDir = new File("/proc/" + pid + "/task");
            File[] procTaskFiles = procTaskDir.listFiles();
            if (procTaskFiles == null) {
                Slog.e(TAG, "can't find tids for pid:" + pid);
                return;
            }

            for (File thread : procTaskFiles) {
                BufferedReader reader = null;
                try {
                    reader = new BufferedReader(new FileReader(thread.getAbsolutePath() + "/comm"));
                    String comm = reader.readLine();

                    ThreadInfo schedInfo = schedProcessInfo.schedThreadInfos.get(comm);
                    if (schedInfo == null) {
                        for (String t : schedProcessInfo.schedThreadInfos.keySet()) {
                            if (comm != null && t.endsWith("*") && comm.startsWith(t.replace("*", ""))) {
                                schedInfo = schedProcessInfo.schedThreadInfos.get(t);
                                break;
                            }
                        }
                    }
                    if (schedInfo == null) continue;
                    
                    int tid = Integer.parseInt(thread.getName());
                    try {
                        ThreadInfo oldThread = new ThreadInfo(tid,
                            Process.getThreadPriority(tid),
                            Process.getThreadScheduler(tid));
                        if (schedInfo.cpuMask != -100) {
                            // Need to restore cpu mask
                            oldThread.cpuMask = 0;
                        }
                        oldTids.put(tid, oldThread);

                        ThreadInfo newThread = new ThreadInfo(tid, schedInfo.prio, schedInfo.schedClass);
                        newThread.cpuMask = schedInfo.cpuMask;
                        newTids.put(tid, newThread);

                        if (DEBUG) {
                            Slog.i(TAG, comm + ", tid: " + oldThread.tid + " prio: " + oldThread.prio
                                + " sched: " + oldThread.schedClass + " ==> prio: "
                                + newThread.prio + " sched: " + newThread.schedClass + " cpuMask: " + newThread.cpuMask);
                        }
                    } catch (IllegalArgumentException e) {
                        // Thread might have died.
                        if (DEBUG) Slog.i(TAG, "Thread might have died. tid: " + tid + " comm: " + comm);
                        continue;
                    }
                    
                } catch (Exception e) {
                    if (DEBUG) Slog.e(TAG, "Error getting thread info for pid: " + pid, e);
                } finally {
                    try { if (reader != null) reader.close(); } catch (Exception e) {
                        if (DEBUG) Slog.e(TAG, "Error closing reader for pid: " + pid, e);
                    }
                }
            }

            ProcessSchedBoostInfo mOldThreads = new ProcessSchedBoostInfo(pid, oldTids);
            if (schedProcessInfo.duration > 0) {
                mSettingOldThreads.put(pid, mOldThreads);
            } else {
                mForegroundScheduleThreads = mOldThreads;
            }
            
            ProcessSchedBoostInfo currentBoost = new ProcessSchedBoostInfo(pid, newTids);
            scheduleBoost(currentBoost);
        }
    }
    
    public void restoreThread() {
        if (DEBUG) Slog.i(TAG, "restoreThread");
        if (mForegroundScheduleThreads != null && mForegroundScheduleThreads.boostThreads != null) {
            if (DEBUG) Slog.i(TAG, "Restoring threads for pid: " + mForegroundScheduleThreads.pid);
            scheduleBoost(mForegroundScheduleThreads);
            mForegroundScheduleThreads = null;
        }
    }

    //================================================================================
    //== 直接控制/测试 API (Direct Control / Testing APIs)
    //================================================================================
    /**
     * 为指定的线程ID或线程名应用 SCHED_RR 调度策略以提升性能。
     * 这套API提供了比策略驱动更直接的控制方式，可用于简单的性能提升场景或在开发中进行快速调试。
     *
     * @param pid 目标线程所在的进程ID。
     * @param tid 要提升的目标线程ID。如果tid不为0，则优先使用tid。
     * @param threadName 要提升的目标线程名。如果tid为0，则会根据此名称在指定pid下查找线程。
     * @param boost {@code true} 应用提升, {@code false} 恢复默认调度。
     */
    public void scheduleBoostRRForThread(int pid, int tid, String threadName, boolean boost) {
        if (tid != 0) {
            scheduleBoostRRForThreadId(tid, boost);
            return;
        }
        if (threadName != null && !threadName.isEmpty()) {
            scheduleBoostRRForThreadName(pid, threadName, boost);
            return;
        }
    }

    private void scheduleBoostRRForThreadId(int tid, boolean boost) {
        if (tid == 0) return;
        
        BoostAppInfo info = new BoostAppInfo();
        info.boost = boost;
        info.id = tid;
        info.uid = 0; // UID not available in this context
        info.isPid = false;
        Message msg = new Message();
        msg.what = MSG_BOOST_PR;
        msg.obj = info;
        mHandler.sendMessage(msg);
    }

    private void scheduleBoostRRForThreadName(int pid, String threadName, boolean boost) {
        ArrayList<Integer> tids = getBoostThreadForName(pid, threadName);
        if (tids.isEmpty()) {
            return;
        }
        for (int tid : tids) {
            scheduleBoostRRForThreadId(tid, boost);
        }
    }
    
    private void handleScheduleBoostRRForApp(Message msg) {
        BoostAppInfo info = (BoostAppInfo) msg.obj;
        // if (info.boost) {
        //     Trace.asyncTraceBegin(Trace.TRACE_TAG_ACTIVITY_MANAGER, "schedule Boost for :" + info.id, 0);
        // } else {
        //     Trace.asyncTraceEnd(Trace.TRACE_TAG_ACTIVITY_MANAGER, "schedule Boost for :" + info.id, 0);
        // }
        scheduleBoostApp(info.boost, info.uid, info.id, info.isPid);
    }

    private void scheduleBoostApp(boolean boost, int uid, int id, boolean isPid) {
        synchronized (this) {
            HashMap<Integer, ThreadInfo> threadTids = new HashMap<>();
            ArrayList<Integer> tids = new ArrayList<>();
            if (isPid) {
                // This logic is for boosting a whole process, not implemented here
                // as it requires more context (like RenderThread tid).
                // For now, we only handle the !isPid case from scheduleBoostRRForThreadId.
            } else {
                tids.add(id); // id is a thread id (tid)
            }

            for (Integer t : tids) {
                ThreadInfo threadInfo = new ThreadInfo(t, -10, Process.SCHED_OTHER);
                if (boost) {
                    threadInfo.prio = 1;
                    threadInfo.schedClass = Process.SCHED_RR;
                } else {
                    threadInfo.prio = -10;
                    threadInfo.schedClass = Process.SCHED_OTHER;
                }
                threadTids.put(t, threadInfo);
            }
            ProcessSchedBoostInfo appBoosts = new ProcessSchedBoostInfo(id, threadTids);
            scheduleBoost(appBoosts);
        }
    }

    private ArrayList<Integer> getBoostThreadForName(int pid, String threadName) {
        ArrayList<Integer> tids = new ArrayList<>();
        if (threadName == null || threadName.isEmpty()) {
            return tids;
        }
        File procTaskDir = new File("/proc/" + pid + "/task");
        File[] procTaskFiles = procTaskDir.listFiles();
        if (procTaskFiles == null) {
            return tids;
        }
        for (File thread : procTaskFiles) {
            BufferedReader reader = null;
            try {
                reader = new BufferedReader(new FileReader(thread.getAbsolutePath() + "/comm"));
                String comm = reader.readLine();
                if (comm != null && comm.startsWith(threadName)) {
                    tids.add(Integer.valueOf(thread.getName()));
                }
            } catch (Exception e) {
                // Ignore
            } finally {
                try { if (reader != null) reader.close(); } catch (IOException e) {}
            }
        }
        return tids;
    }


    //================================================================================
    //== 通用核心与辅助方法 (Common Core & Helper Methods)
    //================================================================================

    private void scheduleBoost(ProcessSchedBoostInfo processInfo) {
        for (Integer tid : processInfo.boostThreads.keySet()) {
            ThreadInfo threadInfo = processInfo.boostThreads.get(tid);
            try {
                if (threadInfo.schedClass == Process.SCHED_OTHER) {
                    Process.setThreadScheduler(threadInfo.tid, threadInfo.schedClass, 0);
                    Process.setThreadPriority(threadInfo.tid, threadInfo.prio);
                } else {
                    Process.setThreadScheduler(tid, threadInfo.schedClass | Process.SCHED_RESET_ON_FORK, 1);
                }
                if (threadInfo.cpuMask != -100) {
                    mPowerHALManager.setAffinity(threadInfo.tid, threadInfo.cpuMask);
                }
                if (DEBUG) Slog.d(TAG, "boost tid: " + threadInfo.tid + " prio: " + threadInfo.prio + " schedClass: " + threadInfo.schedClass);
            } catch (Exception e) {
                // SecurityException may happen
                Slog.e(TAG, "Error setting thread scheduler or priority for tid: " + threadInfo.tid, e);
            }
        }
    }

    private static int transferSchedPolicy(String policy) {
        switch (policy) {
            case "SCHED_RR": // 2
                return Process.SCHED_RR;
            case "SCHED_FIFO": //  1
                return Process.SCHED_FIFO;
            case "SCHED_OTHER": // 0
            default:
                return Process.SCHED_OTHER;
        }
    }

    private int getPidByName(String processName) {
        try {
            return Files.list(Paths.get("/proc"))
                    .filter(p -> p.getFileName().toString().matches("\\d+"))
                    .map(p -> Integer.parseInt(p.getFileName().toString()))
                    .filter(pid -> {
                        try {
                            byte[] bytes = Files.readAllBytes(Paths.get("/proc/" + pid + "/cmdline"));
                            String cmdline = new String(bytes).trim();
                            int idx = cmdline.indexOf('\0');
                            if (idx > 0) cmdline = cmdline.substring(0, idx);
                            return cmdline.equals(processName);
                        } catch (IOException e) {
                            return false;
                        }
                    })
                    .findFirst()
                    .orElse(-1);
        } catch (IOException e) {
            Slog.e(TAG, "Error reading /proc directory", e);
            return -1;
        }
    }

    private static String asString(Object o) {
        return (o instanceof String) ? (String) o : null;
    }

    //================================================================================
    //== 内部数据模型类 (Inner Data-Model Classes)
    //================================================================================

    private class SchedTunningRunnable implements Runnable {
        private int topAppPid = 0;
        private SchedProcessInfo schedProcessInfo;

        void setTopAppPid(int pid) {
            this.topAppPid = pid;
        }

        void setSchedProcessInfo(SchedProcessInfo schedProcessInfo) {
            this.schedProcessInfo = schedProcessInfo;
        }

        @Override
        public void run() {
            schedThreadPrio(topAppPid, schedProcessInfo);
        }
    }

    private static class ProcessSchedBoostInfo {
        Integer pid;
        HashMap<Integer, ThreadInfo> boostThreads; // Integer:tid

        private ProcessSchedBoostInfo(Integer pid, HashMap<Integer, ThreadInfo> tids) {
            this.pid = pid;
            this.boostThreads = tids;
        }
    }

    private static class ThreadInfo {
        int tid;
        int prio;
        int schedClass;
        String thread;
        int cpuMask = -100; // -100 means not set

        public ThreadInfo(int tid, int prio, int schedClass) {
            this.tid = tid;
            this.prio = prio;
            this.schedClass = schedClass;
        }

        public ThreadInfo() {}
    }

    private static class SchedProcessInfo {
        int pid = 0;
        String processName;
        final HashMap<String, ThreadInfo> schedThreadInfos = new HashMap<>();
        Integer duration = 0;
    }

    public static class BoostAppInfo {
        public boolean boost;
        public int id;
        public int uid;
        public boolean isPid;
    }
}
