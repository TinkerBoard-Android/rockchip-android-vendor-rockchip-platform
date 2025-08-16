package com.rockchip.server;

import android.annotation.NonNull;

import android.content.Context;
import android.content.RKContext;
import android.content.RKFeatureManager;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.os.UserHandle;
import android.util.Slog;

import android.rockchip.app.IMagicBoostNotifier;
import android.rockchip.app.PlfEventData;

import com.android.internal.util.DumpUtils;
import com.android.server.FgThread;
import com.android.server.LocalServices;
import com.android.server.SystemService;

import com.android.server.am.VendorActivityManagerServiceInternal;
import com.android.server.ProcessStateInfo;

import com.rockchip.policy.PolicyInfo;
import com.rockchip.policy.PolicyBase;
import com.rockchip.server.action.ActionExecutor;
import com.rockchip.server.action.PowerHALBoost;
import com.rockchip.server.action.ProcessSched;
import com.rockchip.server.action.KSwapdLimit;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MagicBoostCoreService extends SystemService {
    private static Boolean DEBUG = false;
    private static final String TAG = "MagicBoostCoreService";
    private final Context mContext;
    private PolicyManager mPolicyManager;
    private EventManager mEventManager;
    private MagicBoostInternal mLocalService;
    private VendorActivityManagerServiceInternal mVendorAmsInternal;
    private VendorPackageMonitor mVendorPackageMonitor;

    // Action execution units
    private PowerHALBoost mPowerHalBoostAction;
    private ProcessSched mProcessSchedAction;
    private KSwapdLimit mKSwapdLimitAction;

    private boolean mIsSupported = false;

    private final Map<String, ActionExecutor> mActionRegistry = new HashMap<>();

    private void registerDefaultExecutors() {
        mActionRegistry.put("POWER_BOOST", new PowerHALBoost(mContext));

        mActionRegistry.put("PROCESS_SCHED", new ProcessSched(mContext));

        mActionRegistry.put("KSWAPD_LIMIT", new KSwapdLimit(mContext));
    }

    public MagicBoostCoreService(Context context) {
        super(context);
        mContext = context;
        mIsSupported = context.getPackageManager().hasSystemFeature(RKFeatureManager.FEATURE_ROCKCHIP_MAGICBOOST);
        if (mIsSupported) {
            mPolicyManager = new PolicyManager(mContext);
            mEventManager = new EventManager(mContext, mPolicyManager);
            mLocalService = new LocalServiceInternal();

            registerDefaultExecutors();
        }
    }

    @Override
    public void onStart() {
        if (!mIsSupported) {
            Slog.e(TAG, "MagicBoostCoreService not supported");
            return;
        }

        Slog.i(TAG, "MagicBoostCoreService starting...");

        publishBinderService(RKContext.PLATFORM_MAGICBOOST_SERVICE, mBinder);
        LocalServices.addService(MagicBoostInternal.class, mLocalService);
        mVendorAmsInternal = LocalServices.getService(VendorActivityManagerServiceInternal.class);
        mPolicyManager.loadPolicies("/apex/com.rockchip.fwkservices/etc/policies/");
    }

    @Override
    public void onBootPhase(@BootPhase int phase) {
        if (!mIsSupported) {
            Slog.e(TAG, "MagicBoostCoreService not supported");
            return;
        }

        Slog.i(TAG, "MagicBoostCoreService onBootPhase: " + phase);
        if (phase == SystemService.PHASE_BOOT_COMPLETED) {
            Slog.i(TAG, "MagicBoostCoreService onBootPhase: PHASE_BOOT_COMPLETED");
            mEventManager.onSystemReady();
            mVendorPackageMonitor = new VendorPackageMonitor(mEventManager);
            mVendorPackageMonitor.register(mContext, FgThread.get().getLooper(), UserHandle.ALL, true);
        }
    }

    private final IBinder mBinder = new IMagicBoostNotifier.Stub() {
        @Override
        public void reportEvent(PlfEventData eventData) throws RemoteException {
            if (mEventManager != null) {
                mEventManager.onReportEvent(eventData);
            }
        }

        @Override
        public void reportNativeEvent(String eventName, int data1, int data2, int data3, int data4) throws RemoteException {
            // Handle native events if necessary
        }

        @Override
        public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            if (!DumpUtils.checkDumpPermission(mContext, TAG, pw)) return;

            if (args.length > 0) {
                if ("debug".equals(args[0])) {
                    boolean debugPolicy = false;
                    boolean debugEvent = false;
                    boolean debugCore = false;
                    boolean debugPowerHalBoost = false;
                    boolean debugProcessSched = false;

                    if (args.length > 1) {
                        String debugCompString = args[1];
                        if (debugCompString.equals("all")) {
                            debugPolicy = true;
                            debugEvent = true;
                            debugCore = true;
                            debugPowerHalBoost = true;
                            debugProcessSched = true;
                        } else if (debugCompString.equals("policy")) {
                            debugPolicy = true;
                        } else if (debugCompString.equals("event")) {
                            debugEvent = true;
                        } else if (debugCompString.equals("core")) {
                            debugCore = true;
                        } else if (debugCompString.equals("power")) {
                            debugPowerHalBoost = true;
                        } else if (debugCompString.equals("process")) {
                            debugProcessSched = true;
                        } else {
                            pw.println("Invalid debug component: " + debugCompString);
                            return;
                        }
                    } else {
                        debugCore = true;
                        pw.println("[core] debug state will be switched");
                        pw.println("usage: dumpsys "+ RKContext.PLATFORM_MAGICBOOST_SERVICE + " debug [component]");
                        pw.println("component: all, policy, event, core, power, process");
                    }

                    if (debugPolicy) {
                        if (mPolicyManager != null) {
                            boolean debug = mPolicyManager.switchDebug();
                            pw.println("[policy] debug state will be switched to " + debug);
                        }
                    }
                    if (debugEvent) {
                        if (mEventManager != null) {
                            boolean debug = mEventManager.switchDebug();
                            pw.println("[event] debug state will be switched to " + debug);
                        }
                    }
                    if (debugCore) {
                        DEBUG = !DEBUG;
                        pw.println("[core] has been " + (DEBUG ? "enabled" : "disabled"));
                    }
                    if (debugPowerHalBoost) {
                        boolean debug = mActionRegistry.get("POWER_BOOST").switchDebug();
                        pw.println("[power] debug state will be switched to " + debug);
                    }
                    if (debugProcessSched) {
                        boolean debug = mActionRegistry.get("PROCESS_SCHED").switchDebug();
                        pw.println("[process] debug state will be switched to " + debug);
                    }
                    return;
                } else if ("test".equals(args[0])) {
                    if (args.length < 2) {
                        pw.println("usage: dumpsys "+ RKContext.PLATFORM_MAGICBOOST_SERVICE + " test [policy] [event] [data]");
                        pw.println("policy: " + mPolicyManager.getPolicyNames());
                        pw.println("event: activity_start, activity_end, activity_resumed, activity_paused, orientation_changed, move, start, end, fling, up_or_cancel");
                        pw.println("data: component name, e.g. com.android.settings/com.android.settings.Settings");
                        pw.println("************************************************");
                    }
                    String testName = "AppPolicy";
                    String testEvent = "activity_start";
                    String testData = "com.android.settings/com.android.settings.Settings";
                    if (args.length > 1) {
                        testName = args[1];
                    }
                    if (args.length > 2) {
                        testEvent = args[2];
                    }
                    if (args.length > 3) {
                        testData = args[3];
                    }
                    PolicyBase policy = mPolicyManager.getPolicy(testName);
                    if (policy != null) {
                        String result = policy.test(testEvent, testData);
                        pw.println("[test] " + testName + " " + testEvent + " " + testData);
                        pw.println(result);
                    } else {
                        pw.println("No policy found for " + testName);
                    }
                } else if ("load".equals(args[0])) {
                    if (args.length < 2) {
                        pw.println("usage: dumpsys "+ RKContext.PLATFORM_MAGICBOOST_SERVICE + " load [policy dir]");
                        pw.println("policy dir: /data/media/0/");
                        return;
                    }
                    pw.println("[load] loading policy from: " + args[1]);
                    String policyDir = args[1];
                    mPolicyManager.loadPolicies(policyDir);
                }
                return;
            }

            pw.println("MagicBoostCoreService dump:");
            if (mPolicyManager != null) {
                mPolicyManager.dump(fd, pw, args);
            }
        }
    };

    private final class LocalServiceInternal extends MagicBoostInternal {
        @Override
        public boolean doAction(int policyId, PolicyInfo.ExecutableAction action, String data) {
            if (DEBUG) {
                Slog.i(TAG, "doAction: " + mPolicyManager.getPolicyNameByPolicyId(policyId) + " " + action.getName());
            }
            ActionExecutor executor = mActionRegistry.get(action.getName());
            if (executor != null) {
                return executor.execute(action, data);
            } else {
                Slog.e(TAG, "No executor found for action: " + action.getName());
                return false;
            }
        }

        @Override
        public Object exec(String policyName, String fun, Object... args) {
            if (DEBUG) {
                Slog.i(TAG, "exec: " + policyName + " " + fun + " " + args);
            }
            return mPolicyManager.execPolicyFunction(policyName, fun, args);
        }

        @Override
        public Object exec(int policyId, String fun, Object... args) {
            if (DEBUG) {
                Slog.i(TAG, "exec: " + mPolicyManager.getPolicyNameByPolicyId(policyId) + " " + fun + " " + args);
            }
            return mPolicyManager.execPolicyFunction(policyId, fun, args);
        }

        @Override
        public PolicyInfo getPolicyInfo(String name) {
            PolicyInfo policyInfo = mPolicyManager.getPolicyInfo(name);
            if (DEBUG) {
                Slog.i(TAG, "getPolicyInfo: " + name + " " + policyInfo);
            }
            return policyInfo;
        }

        @Override
        public List<ProcessStateInfo> getRunningProcesses() {
            if (mVendorAmsInternal != null) {
                return mVendorAmsInternal.getRunningProcesses();
            }
            return new ArrayList<>();
        }

        @Override
        public ProcessStateInfo getTopApp() {
            if (mVendorAmsInternal != null) {
                List<ProcessStateInfo> runningProcesses = mVendorAmsInternal.getRunningProcesses();
                if (runningProcesses != null && !runningProcesses.isEmpty()) {
                    return runningProcesses.get(0);
                }
            }
            return null;
        }
    }
}
