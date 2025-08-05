/*
 * Copyright (C) 2025 Rockchip Electronics Co., Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.rockchip.server;

import android.rockchip.app.PlfEvent;
import android.rockchip.app.PlfEventData;
import com.android.server.LocalServices;
import com.android.server.wm.VendorWindowManagerServiceInternal;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.SystemClock;
import android.os.UserHandle;
import android.util.Slog;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import android.widget.OverScroller;

public class SystemListener {
    private static final String TAG = SystemListener.class.getSimpleName();
    private final Context mContext;
    private final EventManager mEventManager;
    private GestureDetector mGestureDetector;
    private VendorWindowManagerServiceInternal mVendorWindowManagerServiceInternal;

    public SystemListener(Context context, EventManager eventManager) {
        mContext = context;
        mEventManager = eventManager;
    }

    public void onSystemReady() {
        Slog.i(TAG, "onSystemReady");
        registerTouchListener();
    }

    private void registerTouchListener() {
        mGestureDetector = new GestureDetector(mContext, new FlingGestureDetector());
        mVendorWindowManagerServiceInternal = LocalServices.getService(VendorWindowManagerServiceInternal.class);
        if (mVendorWindowManagerServiceInternal != null) {
            mVendorWindowManagerServiceInternal.registerPointerEventListener(new SystemTouchListener(), mContext.getDisplayId());
        }
    }

    private final class SystemTouchListener implements WindowManagerPolicyConstants.PointerEventListener {
        @Override
        public void onPointerEvent(MotionEvent event) {
            if (mGestureDetector != null && event.isTouchEvent()) {
                mGestureDetector.onTouchEvent(event);
            }
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_MOVE:
                case MotionEvent.ACTION_HOVER_MOVE:
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    mEventManager.onReportEvent(PlfEventData.obtain(
                            PlfEvent.PLATFORM_EVENT_MOTION_EVENT, String.valueOf(event.getActionMasked())));
                    break;
                default:
                    Slog.d(TAG, "Ignoring " + event);
            }
        }
    }

    private final class FlingGestureDetector extends GestureDetector.SimpleOnGestureListener {
        private static final int MAX_FLING_TIME_MILLIS = 5000;
        private final OverScroller mOverscroller;
        private long mLastFlingTime;

        FlingGestureDetector() {
            mOverscroller = new OverScroller(mContext);
        }

        @Override
        public boolean onSingleTapUp(MotionEvent e) {
            return true;
        }

        @Override
        public boolean onFling(MotionEvent down, MotionEvent up,
                               float velocityX, float velocityY) {
            mOverscroller.computeScrollOffset();
            long now = SystemClock.uptimeMillis();

            if (mLastFlingTime != 0 && now > mLastFlingTime + MAX_FLING_TIME_MILLIS) {
                mOverscroller.forceFinished(true);
            }
            mOverscroller.fling(0, 0, (int) velocityX, (int) velocityY,
                    Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE);
            int duration = mOverscroller.getDuration();
            if (duration > MAX_FLING_TIME_MILLIS) {
                duration = MAX_FLING_TIME_MILLIS;
            }
            mLastFlingTime = now;
            mEventManager.onReportEvent(PlfEventData.obtain(PlfEvent.PLATFORM_EVENT_FLING_EVENT,
                    String.valueOf(duration)));
            return true;
        }
    }
}
