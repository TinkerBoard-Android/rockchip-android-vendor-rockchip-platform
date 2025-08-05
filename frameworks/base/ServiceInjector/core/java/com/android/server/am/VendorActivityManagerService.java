package com.android.server.am;

import android.content.Context;
import android.util.Slog;

// service
import com.android.server.am.ActivityManagerService;
import com.android.server.wm.ActivityTaskManagerService;

// service injector
import com.android.server.am.VendorActivityManagerServiceExt;

/**
 * Vendor扩展的ActivityManagerService实现类
 * @hide
 */
public class VendorActivityManagerService extends ActivityManagerService {
    private static final String TAG = "VendorActivityManagerService";

    private VendorActivityManagerServiceExt mVendorAmsExt;

    public VendorActivityManagerService(Context systemContext, ActivityTaskManagerService sAtm) {
        super(systemContext, sAtm);
        Slog.i(TAG, "VendorActivityManagerService create");
        mVendorAmsExt = new VendorActivityManagerServiceExt(systemContext, this);
    }

    public VendorActivityManagerServiceExt getVendorAmsExt() {
        return mVendorAmsExt;
    }
}
