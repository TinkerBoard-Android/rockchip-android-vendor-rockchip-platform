package com.rockchip.policy;

import android.rockchip.app.PlfEvent;
import android.rockchip.app.PlfEventData;
import com.android.server.ProcessStateInfo;
import android.content.ComponentName;
import android.content.Context;
import com.rockchip.policy.PolicyBase;
import com.rockchip.policy.PolicyInfo;
import com.rockchip.poweradapter.PowerHALManager;
import android.util.Slog;

import java.io.IOException;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class AppPolicy extends PolicyBase {
    private final static String TAG = AppPolicy.class.getSimpleName();

    private static final String ACTIVITY_START = "activity_start";
    private static final String ACTIVITY_END = "activity_end";
    private static final String ACTIVITY_RESUMED = "activity_resumed";
    private static final String ACTIVITY_PAUSED = "activity_paused";
    private static final String PATTERN = "[0-9]+";
    private static final String ACTION_CPUSET_KSWAPD = "KSWAPD_LITTLE_CORE";
    private final ArrayList<String> mKswapdLittleApp = new ArrayList<>();
    private final PowerHALManager mPowerHALManager;

    public AppPolicy(Context context, PolicyInfo info) {
        super(context, info);
        mPowerHALManager = PowerHALManager.getInstance(context);
        JSONArray array = mInfo.getActionMapper(ACTIVITY_START);
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                try {
                    JSONObject jo = array.getJSONObject(i);
                    String actionName = jo.getString("name");
                    Slog.i(TAG, "actionName = " + actionName);
                    if (ACTION_CPUSET_KSWAPD.equals(actionName)) {
                        JSONArray appArray = jo.getJSONArray("package_list");
                        for (int j = 0; j < appArray.length(); j++) {
                            JSONObject jobj = appArray.getJSONObject(j);
                            String pkgName = jobj.getString("package");
                            Slog.i(TAG, "pkgName = " + pkgName);
                            if (pkgName != null) {
                                mKswapdLittleApp.add(pkgName);
                            }
                        }
                    }
                } catch (JSONException e) {
                    Slog.e(TAG, "json error ", e);
                }
            }
        }
    }

    @Override
    public boolean disable() {
        return false;
    }

    @Override
    public boolean enable() {
        return false;
    }

    @Override
    public Object execFunction(String fun, Object... args) {
        return null;
    }

    @Override
    public boolean onReceiveEvent(PlfEventData eventData) {
        if (PlfEvent.PLATFORM_EVENT_ACTIVITY_START.equals(eventData.getEventName())) {
            ComponentName cn = ComponentName.unflattenFromString(eventData.getData());
            if (DEBUG) {
                Slog.i(TAG, "onReceiveEvent PLATFORM_EVENT_ACTIVITY_START cn:" + cn);
            }
            if (cn != null) {
                String pkgName = cn.getPackageName();
                if (isColdStart(pkgName)) {
                    //set kswapd run little cord
                    setLittleCore(pkgName, true);
                    execActions(ACTIVITY_START, pkgName);
                }
            }
            return true;
        } else if (PlfEvent.PLATFORM_EVENT_ACTIVITY_LAUNCHDONE.equals(eventData.getEventName())) {
            ComponentName cn = ComponentName.unflattenFromString(eventData.getData());
            if (DEBUG) {
                Slog.i(TAG, "onReceiveEvent PLATFORM_EVENT_ACTIVITY_LAUNCHDONE cn:" + cn);
            }
            if (cn != null) {
                execActions(ACTIVITY_END, null);
                String pkgName = cn.getPackageName();
                setLittleCore(pkgName, false);
            }
            return true;
        } else if (PlfEvent.PLATFORM_EVENT_ACTIVITY_PROC_START.equals(eventData.getEventName())) {
            ComponentName cn = ComponentName.unflattenFromString(eventData.getData());
            if (DEBUG) {
                Slog.i(TAG, "onReceiveEvent PLATFORM_EVENT_ACTIVITY_PROC_START cn:" + cn);
            }
        } else if (PlfEvent.PLATFORM_EVENT_ACTIVITY_RESUMED.equals(eventData.getEventName())) {
            ComponentName cn = ComponentName.unflattenFromString(eventData.getData());
            if (DEBUG) {
                Slog.i(TAG, "onReceiveEvent PLATFORM_EVENT_ACTIVITY_RESUMED cn:" + cn);
            }
            if (cn != null) {
                execActions(ACTIVITY_RESUMED, cn.getPackageName());
                return true;
            }
        } else if (PlfEvent.PLATFORM_EVENT_ACTIVITY_PAUSED.equals(eventData.getEventName())) {
            ComponentName cn = ComponentName.unflattenFromString(eventData.getData());
            if (DEBUG) {
                Slog.i(TAG, "onReceiveEvent PLATFORM_EVENT_ACTIVITY_PAUSED cn:" + cn);
            }
            if (cn != null) {
                execActions(ACTIVITY_PAUSED, cn.getPackageName());
                return true;
            }
        }
        return false;
    }

    public boolean isColdStart(String pkgName) {
        if (mInternal != null) {
            List<ProcessStateInfo> runningLists = mInternal.getRunningProcesses();
            for (ProcessStateInfo info : runningLists) {
                if (info.getPackageName().equals(pkgName)) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private void setLittleCore(String pkgName, boolean enable) {
        if (!isNeedSetKswapdLittleCore(pkgName)) return;
        ArrayList<Integer> kswapdId = getPidByProcessName("kswapd");
        for (int tid : kswapdId) {
            if (DEBUG) {
                Slog.i(TAG, "kswapd tid: " + tid + ",enable=" + enable);
            }
            if (tid <= 0) {
                return;
            }
            try {
                int mask = enable ? 9 : -1;
                //if mask is 9, cpuset little cpu core ; if mask is -1, clear cpuset
                if (mPowerHALManager != null) {
                    mPowerHALManager.setAffinity(tid, mask);
                    if (DEBUG) {
                        Slog.i(TAG, "setLittleCore for tid: " + tid + ",mask: " + mask);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private boolean isNeedSetKswapdLittleCore(String pkgName) {
        if (DEBUG) {
            Slog.i(TAG, "isNeedSetKswapdLittleCore pkgName = " + pkgName);
        }

        for (String app : mKswapdLittleApp) {
            if (app.equals(pkgName)) {
                if (DEBUG) {
                    Slog.i(TAG, "isNeedSetKswapdLittleCore true");
                }
                return true;
            }
        }
        if (DEBUG) {
            Slog.i(TAG, "isNeedSetKswapdLittleCore false");
        }
        return false;
    }

    public ArrayList<Integer> getPidByProcessName(String pName) {
        ArrayList<Integer> pids = new ArrayList<>();
        BufferedReader bufferedReader = null;
        File procDir = new File("/proc");
        File[] pidFiles = procDir.listFiles();
        if (pidFiles != null) {
            for (File file : pidFiles) {
                try {
                    if (file.getName().matches(PATTERN)) {
                        int pid = Integer.parseInt(file.getName());
                        File comm = new File("/proc/" + pid + "/comm");
                        bufferedReader = new BufferedReader(new FileReader(comm));
                        String name = bufferedReader.readLine();
                        if (name != null && name.contains(pName)) {
                            pids.add(pid);
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    if (bufferedReader != null) {
                        try {
                            bufferedReader.close();
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
        }
        return pids;
    }
}