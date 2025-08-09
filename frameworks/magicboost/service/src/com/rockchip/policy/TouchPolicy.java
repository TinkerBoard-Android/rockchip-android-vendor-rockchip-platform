package com.rockchip.policy;

import android.rockchip.app.PlfEvent;
import android.rockchip.app.PlfEventData;
import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.os.Trace;
import android.util.Slog;
import android.view.MotionEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TouchPolicy extends PolicyBase {
    private static final String FLING_BOOST_TAG = "flingBoost";
    private static final String TIMING_MOVE = "move";
    private static final String TIMING_FLING = "fling";
    private static final String TIMING_UP_CANCEL = "up_or_cancel";
    private static final int MSG_STOP_BOOST = 0;

    private boolean mMoveBoost = false;
    private String mCurrentCn = "";
    private Handler mHandler;

    // Per-component boost count tracking
    private final Map<String, Integer> mBoostCounts = new HashMap<>();
    private int mCurrentBoostLimit = -1;
    private boolean mAlwaysBoost = false;

    public TouchPolicy(Context context, PolicyInfo info) {
        super(context, info);
        initHandler();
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
        switch (eventName) {
            case PlfEvent.PLATFORM_EVENT_MOTION_EVENT:
                int event = Integer.parseInt(eventData.getData());
                if (event == MotionEvent.ACTION_MOVE) {
                    moveBoost();
                } else if (event == MotionEvent.ACTION_CANCEL || event == MotionEvent.ACTION_UP) {
                    if (mMoveBoost) {
                        execActions(TIMING_UP_CANCEL, mCurrentCn);
                        mMoveBoost = false;
                        if (DEBUG) Slog.d(TAG, "stop move boost");
                    }
                }
                break;
            case PlfEvent.PLATFORM_EVENT_ACTIVITY_RESUMED:
                mCurrentCn = eventData.getData();
                updateBoostLimit();
                break;
            case PlfEvent.PLATFORM_EVENT_FLING_EVENT:
                flingBoost();
                break;
        }
        return false;
    }
    
    private void updateBoostLimit() {
        mBoostCounts.putIfAbsent(mCurrentCn, 0);
        List<PolicyInfo.ExecutableAction> actions = mInfo.getActions(TIMING_MOVE, mCurrentCn);
        mCurrentBoostLimit = -1; // Reset
        mAlwaysBoost = false;

        if (!actions.isEmpty()) {
            Object count = actions.get(0).getParams().get("boost_count");
            if (count instanceof Number) {
                mCurrentBoostLimit = ((Number) count).intValue();
                if (mCurrentBoostLimit == 0) mAlwaysBoost = true;
            }
        }
    }

    private void moveBoost() {
        Integer currentCount = mBoostCounts.get(mCurrentCn);
        if (currentCount == null) currentCount = 0;

        if (!mMoveBoost && (mAlwaysBoost || currentCount < mCurrentBoostLimit)) {
             if (mHandler.hasMessages(MSG_STOP_BOOST)) {
                mHandler.removeMessages(MSG_STOP_BOOST);
                execActions(TIMING_UP_CANCEL, mCurrentCn);
            }
            execActions(TIMING_MOVE, mCurrentCn);
            mMoveBoost = true;
            mBoostCounts.put(mCurrentCn, currentCount + 1);
            if (DEBUG) Slog.d(TAG, "start move boost for " + mCurrentCn + ", count: " + (currentCount + 1));
        }
    }

    private void flingBoost() {
        if (mMoveBoost) {
            execActions(TIMING_UP_CANCEL, mCurrentCn);
            mMoveBoost = false;
        }
        if (mHandler.hasMessages(MSG_STOP_BOOST)) {
            mHandler.removeMessages(MSG_STOP_BOOST);
        } else {
            Trace.beginAsyncSection(FLING_BOOST_TAG, 0);
            execActions(TIMING_FLING, mCurrentCn);
        }
        
        int duration = 1000; // Default
        for (PolicyInfo.ExecutableAction action : mInfo.getActions(TIMING_FLING, mCurrentCn)) {
            Object d = action.getParams().get("duration");
            if (d instanceof Number) {
                duration = ((Number) d).intValue();
                break;
            }
        }
        mHandler.sendEmptyMessageDelayed(MSG_STOP_BOOST, duration);
    }

    private void initHandler() {
        HandlerThread thread = new HandlerThread(TAG);
        thread.start();
        mHandler = new Handler(thread.getLooper()) {
            @Override
            public void handleMessage(Message msg) {
                if (msg.what == MSG_STOP_BOOST) {
                    execActions(TIMING_UP_CANCEL, mCurrentCn);
                    Trace.endAsyncSection(FLING_BOOST_TAG, 0);
                }
            }
        };
    }
}
