package com.rockchip.policy;

import com.rockchip.server.MagicBoostInternal;
import android.util.Slog;
import android.rockchip.app.PlfEventData;
import com.android.server.LocalServices;
import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.rockchip.server.Action;
import com.rockchip.server.ActionMapper;

public abstract class PolicyBase {
    private final static String TAG = PolicyBase.class.getSimpleName();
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
        mInternal = LocalServices.getService(MagicBoostInternal.class);
    }

    public void updatePolicyInfo(PolicyInfo info) {
        this.mInfo = info;
    }

    public PolicyInfo getPolicyInfo() {
        return this.mInfo;
    }

    public void execActions(String eventName, String data) {
        JSONArray array = mInfo.getActionMapper(eventName);
        if (array != null) {
            String actionName = "";
            ActionMapper actionMapper;
            for (int i = 0; i < array.length(); i++) {
                try {
                    JSONObject jo = array.getJSONObject(i);
                    actionName = jo.getString("name");
                    actionMapper = new ActionMapper(actionName, jo);
                    Slog.i(TAG, "Action name: " + actionName
                            + " Action info : " + actionMapper.getActionInfo(data)
                            + " data : " + data);
                    if (mInternal != null) {
                        mInternal.doAction(mInfo.id, actionName, actionMapper.getActionInfo(data));
                    }
                } catch (JSONException e) {
                    Slog.e(TAG, "json error ", e);
                }
            }
        }
    }
}