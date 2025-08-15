package com.rockchip.policy;

import com.rockchip.server.MagicBoostInternal;
import android.rockchip.app.PlfEventData;
import com.android.server.LocalServices;
import android.content.Context;
import android.util.Slog;

import java.util.List;

public abstract class PolicyBase {
    protected final String TAG = this.getClass().getSimpleName();
    protected Boolean DEBUG = false;
    protected Context mContext;
    protected PolicyInfo mInfo;
    public MagicBoostInternal mInternal;

    public abstract boolean disable();
    public abstract boolean enable();
    public abstract boolean onReceiveEvent(PlfEventData eventData);
    public abstract Object execFunction(String fun, Object... args);

    public PolicyBase(Context context, PolicyInfo info) {
        this.mContext = context;
        this.mInfo = info;
    }

    public boolean switchDebug() {
        DEBUG = !DEBUG;
        return DEBUG;
    }

    public void updatePolicyInfo(PolicyInfo info) {
        this.mInfo = info;
    }

    public PolicyInfo getPolicyInfo() {
        return this.mInfo;
    }

    protected void execActions(String eventName, String runtimeKey) {
        if (mInternal == null) {
            mInternal = LocalServices.getService(MagicBoostInternal.class);
        }
        List<PolicyInfo.ExecutableAction> actions = mInfo.getActions(eventName, runtimeKey);
        for (PolicyInfo.ExecutableAction a : actions) {
            if (DEBUG) {
                Slog.d(TAG, "execActions: eventName=" + eventName + ", runtimeKey=" + runtimeKey + ", action=" + a);
            }
            if (mInternal != null) {
                mInternal.doAction(mInfo.id, a, runtimeKey);
            }
        }
    }

    public String test(String testName, String testData) {
        StringBuilder sb = new StringBuilder();
        List<PolicyInfo.ExecutableAction> actions = mInfo.getActions(testName, testData);
        for (PolicyInfo.ExecutableAction a : actions) {
            sb.append(a.toString() + "\n");
        }
        if (actions.size() == 0) {
            sb.append("No actions found for " + testName + " " + testData);
        }
        return sb.toString();
    }
}
