package com.rockchip.server;

import com.android.internal.content.PackageMonitor;
import android.rockchip.app.PlfEventData;

public class VendorPackageMonitor extends PackageMonitor {
    private static final String TAG = "VendorPackageMonitor";

    private final EventManager mEventManager;
    public VendorPackageMonitor(EventManager eventManager) {
        mEventManager = eventManager;
    }

    @Override
    public void onPackageAdded(String packageName, int uid) {
        if (mEventManager != null && mEventManager.isReady()) {
            mEventManager.onReportEvent(PlfEventData.obtain("platform_event_package_added", packageName));
        }
    }

    @Override
    public void onPackageRemoved(String packageName, int uid) {
        if (mEventManager != null && mEventManager.isReady()) {
            mEventManager.onReportEvent(PlfEventData.obtain("platform_event_package_removed", packageName));
        }
    }
}
