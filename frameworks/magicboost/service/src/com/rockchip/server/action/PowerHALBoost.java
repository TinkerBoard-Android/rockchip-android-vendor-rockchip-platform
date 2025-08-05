package com.rockchip.server.action;

import android.content.Context;
import com.rockchip.poweradapter.PowerHALManager;
import android.util.Slog;

import org.json.JSONException;
import org.json.JSONObject;

public class PowerHALBoost {
    private static final String TAG = PowerHALBoost.class.getSimpleName();
    private final PowerHALManager mPowerHALManager;

    public PowerHALBoost(Context context) {
        mPowerHALManager = PowerHALManager.getInstance(context);
    }

    public void doAction(String actionInfo, boolean enable) {
        if (actionInfo == null) {
            return;
        }
        try {
            JSONObject json = new JSONObject(actionInfo);
            String profileName = json.getString("profile_name");
            int timeout = json.optInt("timeout", 0); // Default to 0 (indefinite)

            if (!mPowerHALManager.isProfileSupported(profileName)) {
                Slog.e(TAG, "Power profile: '" + profileName + "' not found");
                return;
            }
            if (enable) {
                Slog.d(TAG, "Acquiring power profile: '" + profileName + "' with timeout: " + timeout + "ms");
                mPowerHALManager.acquireProfile(profileName, timeout);
            } else {
                Slog.d(TAG, "Releasing power profile: '" + profileName + "'");
                mPowerHALManager.releaseProfile(profileName);
            }
        } catch (JSONException e) {
            Slog.e(TAG, "Error parsing PowerHALBoost action info", e);
        }
    }
}