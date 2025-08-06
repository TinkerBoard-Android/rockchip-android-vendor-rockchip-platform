package com.rockchip.server;

import java.util.List;

import android.rockchip.app.PlfEventData;
import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import com.rockchip.policy.PolicyBase;
import android.util.Slog;

import java.io.FileDescriptor;
import java.io.PrintWriter;

public class EventManager {
    private static final String TAG = EventManager.class.getSimpleName();
    private static Boolean DEBUG = false;
    private final Handler mEventHandler;
    private final PolicyManager mPolicyManager;
    private final Context mContext;
    private SystemListener mSystemListener;
    private volatile boolean mIsSystemReady = false;

    public EventManager(Context context, PolicyManager policyManager) {
        mContext = context;
        mPolicyManager = policyManager;
        HandlerThread handlerThread = new HandlerThread("MagicBoostEventManager");
        handlerThread.start();
        mEventHandler = new Handler(handlerThread.getLooper()) {
            @Override
            public void handleMessage(Message msg) {
                PlfEventData eventData = (PlfEventData) msg.obj;
                dispatchEvent(eventData);
            }
        };
    }

    public void onSystemReady() {
        Slog.i(TAG, "onSystemReady");
        mIsSystemReady = true;
        mSystemListener = new SystemListener(mContext, this);
        mSystemListener.onSystemReady();
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (args.length > 0 && "debug".equals(args[0])) {
            DEBUG = true;
        }
    }

    public void onReportEvent(PlfEventData eventData) {
        if (DEBUG) {
            Slog.i(TAG, "onReportEvent: " + eventData);
        }
        if (mIsSystemReady) {
            Message msg = mEventHandler.obtainMessage(0, eventData);
            mEventHandler.sendMessage(msg);
        }
    }

    private void dispatchEvent(PlfEventData eventData) {
        if (DEBUG) {
            Slog.i(TAG, "dispatchEvent: " + eventData);
        }
        List<PolicyBase> policies = mPolicyManager.getAllPolicies();
        for (PolicyBase policy : policies) {
            if (policy.getPolicyInfo().events.contains(eventData.getEventName())) {
                policy.onReceiveEvent(eventData);
            }
        }
    }
}
