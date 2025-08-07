package com.rockchip.policy;

import android.rockchip.app.PlfEvent;
import android.rockchip.app.PlfEventData;
import com.android.server.ProcessStateInfo;
import android.content.Context;
import com.rockchip.policy.PolicyBase;
import com.rockchip.policy.PolicyInfo;
import android.util.Slog;

public class RotatePolicy extends PolicyBase {
    private static final String TAG = RotatePolicy.class.getSimpleName();

    private static final String ORIENTATION_CHANGED = "orientation_changed";
    public RotatePolicy(Context context, PolicyInfo info) {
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
        if (eventData.getEventName().equals(PlfEvent.PLATFORM_EVENT_ORIENTATION_CHANGED)) {
            if (mInternal != null) {
                ProcessStateInfo topProcess = mInternal.getTopApp();
                if (DEBUG) {
                    Slog.i(TAG, "topProcess is " + topProcess);
                }
                if (topProcess != null) {
                    execActions(ORIENTATION_CHANGED, topProcess.getPackageName());
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public Object execFunction(String fun, Object... args) {
        return null;
    }
}