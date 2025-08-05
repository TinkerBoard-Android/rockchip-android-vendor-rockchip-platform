package com.rockchip.policy;

import android.rockchip.app.PlfEvent;
import android.rockchip.app.PlfEventData;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.os.SystemProperties;
import android.os.Trace;
import com.rockchip.policy.PolicyBase;
import com.rockchip.policy.PolicyInfo;
import com.rockchip.server.Action;
import com.rockchip.server.ActionMapper;
import android.text.TextUtils;
import android.util.Slog;
import android.view.MotionEvent;

import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class TouchPolicy extends PolicyBase{
    private final static String TAG = TouchPolicy.class.getSimpleName();

    private static final String FLING_BOOST_TAG = "flingBoost";
    private static final int FLING_BOOST_SESSION = 1;
    private static final Boolean DEBUG = true;
    private static final String TIMING_MOVE = "move";
    private static final String TIMING_FLING = "fling";
    private static final String TIMING_UP_CANCEL = "up_or_cancel";
    private static final int MSG_STOP_BOOST = 0;
    private boolean mMoveBoost = false;
    private int mBoostCount = 0;
    private boolean mAlwaysBoost = false;
    private int mTotalBoostCount = -1;
    private String mCurrentCn = "";
    ArrayList<TouchAppInfo> mTouchApps = new ArrayList<>();
    private Handler mHandler ;
    public TouchPolicy(Context context, PolicyInfo info) {
        super(context, info);
        initConfig();
        initHandler();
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
        String eventName = eventData.getEventName();
        switch (eventName) {
            case PlfEvent.PLATFORM_EVENT_MOTION_EVENT:
                int event = Integer.parseInt(eventData.getData());
                if (event == MotionEvent.ACTION_MOVE) {
                    moveBoost();
                } else if (event == MotionEvent.ACTION_CANCEL || event == MotionEvent.ACTION_UP) {
                    if (mMoveBoost) {
                        execActions(TIMING_UP_CANCEL, null);
                        mMoveBoost = false;
                        if (DEBUG) Slog.d(TAG, "stop boost");
                    }
                }
                break;
            case PlfEvent.PLATFORM_EVENT_ACTIVITY_RESUMED:
                mCurrentCn = eventData.getData();
                if (DEBUG) Slog.d(TAG, "Component resumed =" + mCurrentCn);
                mBoostCount = 0;
                registerMotionEventIfNeeded(isSupportTouchBoost(mCurrentCn));
                break;
            case PlfEvent.PLATFORM_EVENT_ACTIVITY_PAUSED:
                String cn = eventData.getData();
                if (DEBUG) Slog.d(TAG, "Component paused = " + mCurrentCn);
                if (cn.equals(mCurrentCn)) {
                    mTotalBoostCount = mBoostCount;
                    if (DEBUG) Slog.d(TAG, "cancel touch boost");
                }
                break;
            case PlfEvent.PLATFORM_EVENT_FLING_EVENT:
                int duration = Integer.parseInt(eventData.getData());
                flingBoost(duration);
                break;
            default:
                break;
        }
        return false;
    }

    private void moveBoost() {
        if (DEBUG) Slog.i(TAG, "mMoveBoost = " + mMoveBoost + "; mAlwaysBoost ="
                + mAlwaysBoost + "; mBoostCount = " + mBoostCount);
        if (!mMoveBoost && (mAlwaysBoost || mBoostCount < mTotalBoostCount)) {
            if (mHandler.hasMessages(MSG_STOP_BOOST)) {
                mHandler.removeMessages(MSG_STOP_BOOST);
                execActions(TIMING_UP_CANCEL, null);
                if (DEBUG) Slog.d(TAG, "stop fling_boost");
            }
            execActions(TIMING_MOVE, mCurrentCn);
            mMoveBoost = true;
            mBoostCount++;
            if (DEBUG) Slog.d(TAG, "start boost");
        }
    }

    private void flingBoost(int duration) {
        if (DEBUG) Slog.d(TAG, "start fling , duration = " + duration);
        if (mMoveBoost) {
            execActions(TIMING_UP_CANCEL, null);
            mMoveBoost = false;
            if (DEBUG) Slog.d(TAG, "stop move_boost");
        }
        if (mHandler.hasMessages(MSG_STOP_BOOST)) {
            mHandler.removeMessages(MSG_STOP_BOOST);
        } else {
            Trace.beginAsyncSection(FLING_BOOST_TAG, FLING_BOOST_SESSION);
            execActions(TIMING_FLING, mCurrentCn);
        }
        mHandler.sendEmptyMessageDelayed(MSG_STOP_BOOST, duration);
    }

    private void initConfig() {
        JSONArray array = mInfo.getActionMapper(TIMING_MOVE);
        if(array != null){
            String  actionName = "";
            ActionMapper actionMapper ;
            for(int i = 0; i < array.length(); i++){
                try{
                    JSONObject jo = array.getJSONObject(i);
                    actionName = jo.getString("name");
                    JSONArray boot_list = jo.getJSONArray("boost_list");
                    for(int j = 0; j < boot_list.length(); j++){
                        JSONObject boot_jo = boot_list.getJSONObject(j);
                        String componentName = boot_jo.getString("package");
                        int count = boot_jo.getInt("boot_count");
                        mTouchApps.add(new TouchAppInfo( componentName, count));
                        if (DEBUG) Slog.i(TAG, "AppInfo =" +componentName
                                + "; boost times = " + count);
                    }
                } catch(JSONException e){
                    e.printStackTrace();
                }
            }
        }
    }

    private void initHandler(){
        HandlerThread thread = new HandlerThread(TAG);
        thread.start();
        mHandler = new Handler(thread.getLooper()) {
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case MSG_STOP_BOOST:
                        execActions(TIMING_UP_CANCEL, null);
                        if (DEBUG) Slog.d(TAG, "stop fling");
                        Trace.endAsyncSection(FLING_BOOST_TAG, FLING_BOOST_SESSION);
                        break;
                    default:
                        break;
                }
            }
        };
    }

    private boolean isSupportTouchBoost(String cn) {
        if (TextUtils.isEmpty(cn)) {
            return false;
        }
        for (TouchAppInfo info : mTouchApps) {
            if (info.cn.equals(cn)) {
                mTotalBoostCount = info.totalBoostCount;
                mAlwaysBoost = mTotalBoostCount == 0;
                return true;
            }
        }
        return false;
    }

    public static class TouchAppInfo {
        String cn;
        int totalBoostCount;

        public TouchAppInfo(String cn, int count) {
            this.cn = cn;
            this.totalBoostCount = count;
        }

        @Override
        public String toString() {
            return "\n TouchAppInfo{" + "cn='" + cn + ", totalBoostCount='" + totalBoostCount + '}';
        }
    }

    private void registerMotionEventIfNeeded(boolean need) {
        if (need) {
            mInfo.addEvent(PlfEvent.PLATFORM_EVENT_MOTION_EVENT);
        } else {
            mInfo.removeEvent(PlfEvent.PLATFORM_EVENT_MOTION_EVENT);
        }
    }

    @Override
    public Object execFunction(String fun, Object... args) {
        return null;
    }


}
