package com.android.server.am;

import android.annotation.NonNull;
import android.content.Context;
import android.util.Slog;
import android.view.WindowManagerPolicyConstants;

// service
import com.android.server.am.ActivityManagerService;
import com.android.server.am.ProcessRecord;
import com.android.server.LocalServices;

// service injector
import com.android.server.ProcessStateInfo;
import com.android.server.am.VendorActivityManagerServiceInternal;
import com.android.server.wm.VendorWindowManagerServiceInternal;

import java.util.ArrayList;

/**
 * Platform扩展的ActivityManagerService扩展功能类
 * @hide
 */
public class VendorActivityManagerServiceExt {
    private static final String TAG = "VendorActivityManagerServiceExt";

    private Context mContext;
    private ActivityManagerService mAms;
    
    private VendorActivityManagerServiceInternal vendorActivityManagerServiceInternal;
    private VendorWindowManagerServiceInternal vendorWindowManagerServiceInternal;
    
    public VendorActivityManagerServiceExt(Context context, ActivityManagerService ams) {
        mContext = context;
        mAms = ams;
        
        vendorActivityManagerServiceInternal = new VendorAmsLocalService();
        LocalServices.addService(VendorActivityManagerServiceInternal.class, vendorActivityManagerServiceInternal);

        vendorWindowManagerServiceInternal = new VendorWmsLocalService();
        LocalServices.addService(VendorWindowManagerServiceInternal.class, vendorWindowManagerServiceInternal);
    }

    public final class VendorAmsLocalService extends VendorActivityManagerServiceInternal {
        @Override
        public ArrayList<ProcessStateInfo> getRunningProcesses() {
            return getRunningProcessesInfo();
        }
    }

    public final class VendorWmsLocalService extends VendorWindowManagerServiceInternal {
        @Override
        public void registerPointerEventListener(@NonNull WindowManagerPolicyConstants.PointerEventListener listener, int displayId) {
            if (mAms != null && mAms.mWindowManager != null) {
                mAms.mWindowManager.registerPointerEventListener(listener, displayId);
            } else {
                Slog.e(TAG, "VendorWmsLocalService registerPointerEventListener failed, mAms or mAms.mWindowManager is null");
            }
        }

        @Override
        public void unregisterPointerEventListener(@NonNull WindowManagerPolicyConstants.PointerEventListener listener, int displayId) {
            if (mAms != null && mAms.mWindowManager != null) {
                mAms.mWindowManager.unregisterPointerEventListener(listener, displayId);
            } else {
                Slog.e(TAG, "VendorWmsLocalService unregisterPointerEventListener failed, mAms or mAms.mWindowManager is null");
            }
        }
    }
    
    ArrayList<ProcessStateInfo> getRunningProcessesInfo() {
        ArrayList<ProcessStateInfo> list = new ArrayList<>();
        synchronized (mAms) {
            final ArrayList<ProcessRecord> lru = mAms.mProcessList.getLruProcessesLOSP();
            if (lru == null) return list;
            for (int i = lru.size() - 1; i >= 0; i--) {
                ProcessRecord app = lru.get(i);
                if (app != null && app.info != null) {
                    ProcessStateInfo info = createProcessStateInfo(app);
                    list.add(info);
                }
            }
        }
        return list;
    }
    
    private ProcessStateInfo createProcessStateInfo(ProcessRecord app) {
        ProcessStateInfo info = new ProcessStateInfo();
        info.setPackageName(app.info.packageName);
        info.setProcessName(app.processName);
        info.setPid(app.getPid());
        info.setUid(app.uid);
        info.setUserId(app.userId);
        info.setCurAdj(app.mState.getCurAdj());
        info.setCurAdjType(app.mState.getAdjType());
        info.setLastPss(app.mProfile.getLastPss());
        info.setCurProcState(app.mState.getCurProcState());
        info.setCurSchedGroup(app.mState.getCurrentSchedulingGroup());
        info.setFlags(app.info.flags);
        info.setPrivateFlags(app.info.privateFlags);
        info.setRenderThreadTid(app.getRenderThreadTid());
        info.resetTunningParams();
        return info;
    }
    
}
