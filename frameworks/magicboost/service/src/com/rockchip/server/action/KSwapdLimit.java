package com.rockchip.server.action;

import com.rockchip.policy.PolicyInfo;
import com.rockchip.poweradapter.PowerHALManager;
import android.content.Context;
import android.util.Slog;
import com.rockchip.generic.Definations;
import com.rockchip.generic.ProcessUtils;

import java.util.ArrayList;

public class KSwapdLimit {
    private static final String TAG = KSwapdLimit.class.getSimpleName();
    private static Boolean DEBUG = false;
    private final PowerHALManager mPowerHALManager;
    private volatile boolean mIsRunning = false;

    public KSwapdLimit(Context context) {
        mPowerHALManager = PowerHALManager.getInstance(context);
    }

    public boolean switchDebug() {
        DEBUG = !DEBUG;
        return DEBUG;
    }

    public void doAction(PolicyInfo.ExecutableAction action, String runtimeData) {
        ArrayList<Integer> kswapdPids = ProcessUtils.getPidsByName("kswapd");
        if (DEBUG) Slog.d(TAG, "kswapd count: " + kswapdPids.size());
        if (kswapdPids.isEmpty()) {
            Slog.e(TAG, "kswapd not found");
            return;
        }

        if (mIsRunning == action.isEnable()) {
            return;
        }

        for (int kswapdPid : kswapdPids) {
            if (action.isEnable()) {
                mPowerHALManager.setAffinity(kswapdPid, Definations.AFFINITY_LITTLE);
            } else {
                mPowerHALManager.setAffinity(kswapdPid, Definations.AFFINITY_ALL);
            }
        }
        mIsRunning = action.isEnable();
    }
}
