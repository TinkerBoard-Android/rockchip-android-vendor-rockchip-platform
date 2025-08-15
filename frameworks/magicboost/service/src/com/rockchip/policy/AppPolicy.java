package com.rockchip.policy;

import android.rockchip.app.PlfEvent;
import android.rockchip.app.PlfEventData;
import com.android.server.ProcessStateInfo;
import android.content.ComponentName;
import android.content.Context;
import android.util.Slog;

import java.util.ArrayList;
import java.util.List;

public class AppPolicy extends PolicyBase {
    private static final String ACTIVITY_START = "activity_start";
    private static final String ACTIVITY_LAUNCHDONE = "activity_launchdone";
    private static final String ACTIVITY_RESUMED = "activity_resumed";
    private static final String ACTIVITY_PAUSED = "activity_paused";
    private static final String ACTIVITY_STOP = "activity_stop";

    public AppPolicy(Context context, PolicyInfo info) {
        super(context, info);
    }

    @Override
    public boolean disable() { return false; }

    @Override
    public boolean enable() { return false; }

    @Override
    public Object execFunction(String fun, Object... args) { return null; }

    @Override
    public boolean onReceiveEvent(PlfEventData eventData) {
        String eventName = eventData.getEventName();
        ComponentName cn = ComponentName.unflattenFromString(eventData.getData());
        
        if (cn == null) return false;
        
        String action = null;
        if (PlfEvent.PLATFORM_EVENT_ACTIVITY_START.equals(eventName)) {
            action = ACTIVITY_START;
        } else if (PlfEvent.PLATFORM_EVENT_ACTIVITY_LAUNCHDONE.equals(eventName)) {
            action = ACTIVITY_LAUNCHDONE;
        } else if (PlfEvent.PLATFORM_EVENT_ACTIVITY_RESUMED.equals(eventName)) {
            action = ACTIVITY_RESUMED;
        } else if (PlfEvent.PLATFORM_EVENT_ACTIVITY_PAUSED.equals(eventName)) {
            action = ACTIVITY_PAUSED;
        } else if (PlfEvent.PLATFORM_EVENT_ACTIVITY_STOP.equals(eventName)) {
            action = ACTIVITY_STOP;
        }
        
        if (action != null) {
            if (DEBUG) Slog.i(TAG, "onReceiveEvent " + eventName + " cn:" + cn + " action:" + action);
            execActions(action, cn.flattenToShortString());
            return true;
        }
        
        return false;
    }
}
