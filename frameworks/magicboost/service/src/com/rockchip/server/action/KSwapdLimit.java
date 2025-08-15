package com.rockchip.server.action;

import com.rockchip.policy.PolicyInfo;
import com.rockchip.poweradapter.PowerHALManager;
import android.content.Context;
import android.util.Slog;
import com.rockchip.generic.Definations;
import com.rockchip.generic.ProcessUtils;

import java.util.ArrayList;

public class KSwapdLimit extends ActionExecutor {
    private volatile boolean mIsRunning = false;

    public KSwapdLimit(Context context) {
        super(context);
    }

    @Override
    protected boolean doActionStub(PolicyInfo.ExecutableAction action, String runtimeData) {
        ArrayList<Integer> kswapdPids = ProcessUtils.getPidsByName("kswapd");
        if (DEBUG) Slog.d(TAG, "kswapd count: " + kswapdPids.size());
        if (kswapdPids.isEmpty()) {
            Slog.e(TAG, "kswapd not found");
            return false;
        }

        if (mIsRunning == action.isEnable()) {
            return false;
        }

        for (int kswapdPid : kswapdPids) {
            if (action.isEnable()) {
                mPowerHALManager.setAffinity(kswapdPid, Definations.AFFINITY_LITTLE);
            } else {
                mPowerHALManager.setAffinity(kswapdPid, Definations.AFFINITY_ALL);
            }
        }
        mIsRunning = action.isEnable();
        return true;
    }
}
