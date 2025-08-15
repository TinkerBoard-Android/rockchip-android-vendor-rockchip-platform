package com.rockchip.server.action;

import android.content.Context;
import com.rockchip.policy.PolicyInfo;
import com.rockchip.poweradapter.PowerHALManager;
import android.util.Slog;

import java.util.Map;

public class PowerHALBoost extends ActionExecutor {
    public PowerHALBoost(Context context) {
        super(context);
    }

    @Override
    protected boolean doActionStub(PolicyInfo.ExecutableAction action, String runtimeData) {
        Map<String, Object> params = action.getParams();
        if (params == null) return false;

        String profile = asString(params.get("profile"));
        Integer duration = asInt(params.get("duration"));

        if (profile == null && action.isEnable()) {
            Slog.e(TAG, "Power action missing 'profile' in params");
            return false;
        }

        if (!mPowerHALManager.isProfileSupported(profile)) {
            Slog.e(TAG, "Power profile not found: " + profile);
            return false;
        }

        if (action.isEnable()) {
            int timeoutValue = (duration != null) ? duration : 0;
            if (DEBUG) Slog.d(TAG, "Acquiring profile=" + profile + ", timeout=" + timeoutValue + "ms for " + runtimeData);
            mPowerHALManager.acquireProfile(profile, timeoutValue);
        } else {
            if (DEBUG) Slog.d(TAG, "Releasing profile=" + (profile != null ? profile : "all") + " for " + runtimeData);
            mPowerHALManager.releaseProfile(profile);
        }
        return true;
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
