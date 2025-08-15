package com.rockchip.server.action;

import android.content.Context;
import android.util.Slog;
import com.rockchip.policy.PolicyInfo;
import com.rockchip.server.MagicBoostInternal;
import com.android.server.LocalServices;
import com.rockchip.poweradapter.PowerHALManager;

public abstract class ActionExecutor {
    protected final String TAG = this.getClass().getSimpleName();
    protected Boolean DEBUG = false;
    protected Context mContext;

    protected PowerHALManager mPowerHALManager;
    protected MagicBoostInternal mMagicBoostInternal;

    public ActionExecutor(Context context) {
        mContext = context;
        mMagicBoostInternal = LocalServices.getService(MagicBoostInternal.class);
        mPowerHALManager = PowerHALManager.getInstance(context);
    }

    protected abstract boolean doActionStub(PolicyInfo.ExecutableAction action, String runtimeData);

    public boolean execute(PolicyInfo.ExecutableAction action, String runtimeData) {
        if (DEBUG) Slog.d(TAG, "doAction: " + action + " " + runtimeData);
        if (mMagicBoostInternal == null) {
            mMagicBoostInternal = LocalServices.getService(MagicBoostInternal.class);
        }
        if (mMagicBoostInternal == null) {
            Slog.e(TAG, "MagicBoostInternal is not initialized");
            return false;
        }
        return doActionStub(action, runtimeData);
    }

    public boolean switchDebug() {
        DEBUG = !DEBUG;
        return DEBUG;
    }
}
