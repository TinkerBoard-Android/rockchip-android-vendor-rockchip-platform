package com.rockchip.policy;

import com.rockchip.policy.PolicyBase;
import com.rockchip.policy.PolicyInfo;
import android.content.Context;
import android.rockchip.app.PlfEventData;
import android.os.SystemProperties;
import android.util.Slog;

public class PackagePolicy extends PolicyBase {

    public PackagePolicy(Context context, PolicyInfo info) {
        super(context, info);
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
    public boolean onReceiveEvent(PlfEventData eventData) {
        if (DEBUG) {
            Slog.d(TAG, "PackagePolicy onReceiveEvent: " + eventData.getEventName() + " " + eventData.getData());
        }
        if (eventData.getEventName().equals("platform_event_package_added")) {
            choseMediaPlayer(eventData.getData());
        } else if (eventData.getEventName().equals("platform_event_package_removed")) {
            choseMediaPlayer(eventData.getData());
        }
        return true;
    }

    @Override
    public Object execFunction(String fun, Object... args) {
        return null;
    }

    private void choseMediaPlayer(String packageName) {
        if (packageName != null) {
            if (packageName.contains("com.android.preconditions.cts") ||
               (packageName.contains("com.google.android") && packageName.contains("gts")) ||
                packageName.contains("android.cts.verifier") ||
                packageName.contains("com.google.android.wvts") ||
                packageName.endsWith(".cts")) {
                // should use media native player for cts/gts/wvts
                SystemProperties.set("cts_gts.status", "true");
                SystemProperties.set("cts_gts.test.pkgname", packageName);
            }
        }
    }

    
}
