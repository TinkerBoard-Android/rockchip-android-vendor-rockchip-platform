package android.rockchip.app;

import android.content.Context;
import android.os.Bundle;
import android.content.RKFeatureManager;

import android.rockchip.app.PlfEventData;

/**
 * @hide
 * */
public class PlfEvent {
    public static final String PLATFORM_EVENT_ACTIVITY_PRESTART = "platform_event_activity_prestart";
    public static final String PLATFORM_EVENT_ACTIVITY_START = "platform_event_activity_start";
    public static final String PLATFORM_EVENT_ACTIVITY_RESUMED = "platform_event_activity_resumed";
    public static final String PLATFORM_EVENT_ACTIVITY_PAUSED = "platform_event_activity_paused";
    public static final String PLATFORM_EVENT_ACTIVITY_STOP = "platform_event_activity_stop";
    public static final String PLATFORM_EVENT_ACTIVITY_FINISH = "platform_event_activity_finish";
    public static final String PLATFORM_EVENT_ACTIVITY_LAUNCHDONE = "platform_event_activity_launchdone";
    public static final String PLATFORM_EVENT_ACTIVITY_PROC_START = "platform_event_proc_start";
    public static final String PLATFORM_EVENT_ACTIVITY_FOCUSED = "platform_event_focus_activity";

    public static final String PLATFORM_EVENT_SCROLLABLE_VIEW = "platform_event_scrollable_view";
    public static final String PLATFORM_EVENT_MOTION_EVENT = "platform_event_motion_event";
    public static final String PLATFORM_EVENT_FLING_EVENT = "platform_event_fling_event";

    public static final String PLATFORM_EVENT_INSTRUMENTATION_CHANGED = "platform_event_instrumentation_changed";

    public static final String PLATFORM_EVENT_ORIENTATION_CHANGED = "platform_event_orientation_changed";

    public static void reportEvent(Context context, String eventName) {
        if (context != null && context.getPackageManager().hasSystemFeature(RKFeatureManager.FEATURE_ROCKCHIP_MAGICBOOST)) {
            reportEvent(context, eventName, null, null);
        }
    }

    public static void reportEvent(Context context, String eventName, String data) {
        if (context != null && context.getPackageManager().hasSystemFeature(RKFeatureManager.FEATURE_ROCKCHIP_MAGICBOOST)) {
            reportEvent(context, eventName, data, null);
        }
    }

    public static void reportEvent(Context context, String eventName, String data, Bundle bundle) {
        if (context != null && context.getPackageManager().hasSystemFeature(RKFeatureManager.FEATURE_ROCKCHIP_MAGICBOOST)) {
            MagicBoostClient.get().reportEvent(PlfEventData.obtain(eventName, data, bundle));
        }
    }

    public static void reportNativeEvent(Context context, String eventName, int data1, int data2, int data3, int data4) {
        if (context != null && context.getPackageManager().hasSystemFeature(RKFeatureManager.FEATURE_ROCKCHIP_MAGICBOOST)) {
            MagicBoostClient.get().reportNativeEvent(eventName, data1, data2, data3, data4);
        }
    }
}
