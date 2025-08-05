package com.rockchip.policy;

import android.rockchip.app.PlfEvent;
import android.rockchip.app.PlfEventData;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.InstrumentationInfo;
import android.os.Bundle;
import android.os.SystemProperties;
import com.rockchip.policy.PolicyBase;
import com.rockchip.policy.PolicyInfo;
import android.text.TextUtils;
import android.util.Slog;

public class TestPolicy extends PolicyBase{
    private final static String TAG = TestPolicy.class.getSimpleName();

    private static final Boolean DEBUG = true;

    private static final String TIMING_START = "start";
    private static final String TIMING_END = "end";

    private String mCurrentTestForPkg = "";
    private String mCurrentTestCasePkg = "";
    private boolean mIsTestStatus = false;


    public TestPolicy(Context context, PolicyInfo info) {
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
        Bundle bundle = eventData.getBundle();
        if (bundle == null) {
            return false;
        }
        if (eventData.getEventName().equals(PlfEvent.PLATFORM_EVENT_INSTRUMENTATION_CHANGED)) {
            mCurrentTestForPkg = eventData.getData();
            mIsTestStatus = bundle.getBoolean("start");
            if (mIsTestStatus) {
                InstrumentationInfo info = bundle.getParcelable("InstrumentationInfo");
                String testCasePkg = info != null ? info.targetPackage : "";
                if (!TextUtils.isEmpty(mCurrentTestCasePkg)
                        && !mCurrentTestCasePkg.equals(testCasePkg)) {
                    execActions(TIMING_END, null);
                }
                mCurrentTestCasePkg = testCasePkg;
                execActions(TIMING_START, testCasePkg);
                updateTestPackage();
            } else {
                if (!TextUtils.isEmpty(mCurrentTestCasePkg)) {
                    mCurrentTestCasePkg = "";
                    execActions(TIMING_END, null);
                    updateTestPackage();
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public Object execFunction(String fun, Object... args) {
        if ("isTestStatus".equals(fun)) {
            return isTestStatus();
        }
        return null;
    }

    private void updateTestPackage() {
        
        SystemProperties.set("debug.platform.test.pkgname", mCurrentTestCasePkg);
        
    }

    private boolean isTestStatus() {
        return mIsTestStatus;
    }

}