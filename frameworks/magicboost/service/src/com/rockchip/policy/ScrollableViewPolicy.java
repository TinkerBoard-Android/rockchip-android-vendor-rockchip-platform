package com.rockchip.policy;

import android.rockchip.app.PlfEvent;
import android.rockchip.app.PlfEventData;
import android.content.Context;
import android.os.Bundle;
import android.os.Trace;
import android.util.Slog;
import android.view.MotionEvent;

public class ScrollableViewPolicy extends PolicyBase{
    private static final String TIMING_MOVE = "move";
    private static final String TIMING_UP_CANCEL = "up_or_cancel";

    private boolean mIsScrollableView = false;
    private boolean mHasBoost = false;
    private String mCurrentPkgName = "";

    public ScrollableViewPolicy(Context context, PolicyInfo info) {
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
        Bundle bundle = eventData.getBundle();
        switch (eventName) {
            case PlfEvent.PLATFORM_EVENT_SCROLLABLE_VIEW:
                if (bundle != null) {
                    mIsScrollableView = bundle.getBoolean("isScrollableView");
                    mCurrentPkgName = eventData.getData();
                    if (DEBUG) Slog.d(TAG, "mHasScrollView is " + mIsScrollableView);
                }
                break;
            case PlfEvent.PLATFORM_EVENT_MOTION_EVENT:
                int event = Integer.parseInt(eventData.getData());
                if (event == MotionEvent.ACTION_MOVE) {
                    if (!mHasBoost && mIsScrollableView) {
                        execActions(TIMING_MOVE, mCurrentPkgName);
                        mHasBoost = true;
                        if (DEBUG) Slog.d(TAG, "start boost");
                    }
                } else if (event == MotionEvent.ACTION_CANCEL || event == MotionEvent.ACTION_UP) {
                    if (mHasBoost) {
                        execActions(TIMING_UP_CANCEL, mCurrentPkgName);
                        mHasBoost = false;
                        if (DEBUG) Slog.d(TAG, "stop boost");
                    }
                }
                break;
            default:
                break;
        }
        return false;
    }
}