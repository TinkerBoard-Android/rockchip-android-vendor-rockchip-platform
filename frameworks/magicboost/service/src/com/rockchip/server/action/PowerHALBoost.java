package com.rockchip.server.action;

import android.content.Context;
import com.rockchip.policy.PolicyInfo;
import com.rockchip.poweradapter.PowerHALManager;
import android.util.Slog;

import java.util.Map;

public class PowerHALBoost {
    private static final String TAG = PowerHALBoost.class.getSimpleName();
    private static Boolean DEBUG = false;
    private final PowerHALManager mPowerHALManager;

    public PowerHALBoost(Context context) {
        mPowerHALManager = PowerHALManager.getInstance(context);
    }

    public boolean switchDebug() {
        DEBUG = !DEBUG;
        return DEBUG;
    }

    public void doAction(PolicyInfo.ExecutableAction action, String runtimeData) {
        Map<String, Object> params = action.getParams();
        if (params == null) return;

        String profile = asString(params.get("profile"));
        Integer duration = asInt(params.get("duration"));

        if (profile == null && action.isEnable()) {
            Slog.e(TAG, "Power action missing 'profile' in params");
            return;
        }

        if (!mPowerHALManager.isProfileSupported(profile)) {
            Slog.e(TAG, "Power profile not found: " + profile);
            return;
        }

        if (action.isEnable()) {
            int timeoutValue = (duration != null) ? duration : 0;
            if (DEBUG) Slog.d(TAG, "Acquiring profile=" + profile + ", timeout=" + timeoutValue + "ms for " + runtimeData);
            mPowerHALManager.acquireProfile(profile, timeoutValue);
        } else {
            if (DEBUG) Slog.d(TAG, "Releasing profile=" + (profile != null ? profile : "all") + " for " + runtimeData);
            mPowerHALManager.releaseProfile(profile);
        }
    }

    private static String asString(Object o) {
        return (o instanceof String) ? (String) o : null;
    }

    private static Integer asInt(Object o) {
        if (o instanceof Number) return ((Number) o).intValue();
        if (o instanceof String) { try { return Integer.parseInt((String) o); } catch (Exception ignore) {} }
        return null;
    }
}
