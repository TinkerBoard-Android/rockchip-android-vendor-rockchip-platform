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
import android.util.Slog;

import android.rockchip.app.IMagicBoostNotifier;
import android.rockchip.app.PlfEventData;

import com.android.internal.util.DumpUtils;
import com.android.server.LocalServices;
import com.android.server.SystemService;

import com.android.server.am.VendorActivityManagerServiceInternal;
import com.android.server.ProcessStateInfo;

import com.rockchip.server.Action;
import com.rockchip.policy.PolicyInfo;
import com.rockchip.server.action.PowerHALBoost;
import com.rockchip.server.action.ProcessSched;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class MagicBoostCoreService extends SystemService {
    private static Boolean DEBUG = false;
    private static final String TAG = "MagicBoostCoreService";
    private final Context mContext;
    private PolicyManager mPolicyManager;
    private EventManager mEventManager;
    private MagicBoostInternal mLocalService;
    private VendorActivityManagerServiceInternal mVendorAmsInternal;

    // Action execution units
    private PowerHALBoost mPowerHalBoostAction;
    private ProcessSched mProcessSchedAction;

    private boolean mIsSupported = false;

    public MagicBoostCoreService(Context context) {
        super(context);
        mContext = context;
        mIsSupported = context.getPackageManager().hasSystemFeature(RKFeatureManager.FEATURE_ROCKCHIP_MAGICBOOST);
        if (mIsSupported) {
            mPolicyManager = new PolicyManager(mContext);
            mEventManager = new EventManager(mContext, mPolicyManager);
            mLocalService = new LocalServiceInternal();

            mPowerHalBoostAction = new PowerHALBoost(mContext);
            mProcessSchedAction = new ProcessSched(mContext);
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
        loadPoliciesFromFile("/apex/com.rockchip.fwkservices/etc/magic_boost_policies.json");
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
        }
    }

    private void loadPoliciesFromFile(String filePath) {
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            StringBuilder jsonString = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonString.append(line);
            }
            mPolicyManager.loadPolicies(jsonString.toString());
        } catch (IOException e) {
            Slog.e(TAG, "Error reading policy config file: " + filePath, e);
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

                    if (args.length > 1) {
                        String debugCompString = args[1];
                        if (debugCompString.equals("all")) {
                            debugPolicy = true;
                            debugEvent = true;
                            debugCore = true;
                        } else if (debugCompString.equals("policy")) {
                            debugPolicy = true;
                        } else if (debugCompString.equals("event")) {
                            debugEvent = true;
                        } else if (debugCompString.equals("core")) {
                            debugCore = true;
                        } else {
                            pw.println("Invalid debug component: " + debugCompString);
                            return;
                        }
                    } else {
                        debugCore = true;
                        pw.println("[core] debug state will be switched");
                        pw.println("usage: dumpsys "+ RKContext.PLATFORM_MAGICBOOST_SERVICE + " debug [component]");
                        pw.println("component: all, policy, event, core");
                    }

                    if (debugPolicy) {
                        if (mPolicyManager != null) {
                            mPolicyManager.switchDebug();
                            pw.println("[policy] debug state will be switched");
                        }
                    }
                    if (debugEvent) {
                        if (mEventManager != null) {
                            mEventManager.switchDebug();
                            pw.println("[event] debug state will be switched");
                        }
                    }
                    if (debugCore) {
                        DEBUG = !DEBUG;
                        pw.println("[core] has been " + (DEBUG ? "enabled" : "disabled"));
                    }
                    return;
                }
            }

            pw.println("MagicBoostCoreService dump:");
            if (mPolicyManager != null) {
                mPolicyManager.dump(fd, pw, args);
            }
        }
    };

    private final class LocalServiceInternal extends MagicBoostInternal {
        @Override
        public boolean doAction(int policyId, String actionName, String actionInfo) {
            if (DEBUG) {
                Slog.i(TAG, "doAction: " + mPolicyManager.getPolicyNameByPolicyId(policyId) + " " + actionName + " " + actionInfo);
            }
            Action action;
            try {
                action = Action.valueOf(actionName);
            } catch (Exception e) {
                Slog.e(TAG, "Do not support this action : " + actionName);
                return false;
            }

            switch (action) {
                case POWER_BOOST:
                    mPowerHalBoostAction.doAction(actionInfo, true);
                    break;
                case STOP_POWER_BOOST:
                    mPowerHalBoostAction.doAction(actionInfo, false);
                    break;
                case PROCESS_SCHED:
                    mProcessSchedAction.doAction(actionInfo, true);
                    break;
                case STOP_PROCESS_SCHED:
                    mProcessSchedAction.doAction(actionInfo, false);
                    break;
                default:
                    return false;
            }
            return true;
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
