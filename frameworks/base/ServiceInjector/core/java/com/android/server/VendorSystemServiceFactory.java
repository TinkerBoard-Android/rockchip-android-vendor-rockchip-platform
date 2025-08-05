package com.android.server;

import android.content.Context;
import android.util.Slog;

// service
import com.android.server.wm.ActivityTaskManagerService;
import com.android.server.am.ActivityManagerService;

// service injector
import com.android.server.am.VendorActivityManagerService;

/**
 * Vendor系统服务工厂类，用于创建扩展系统服务实例
 * 通过扩展实例，引出一些接口给外部系统服务使用，这样可以访问系统服务内部的一些数据以及调用一些内部方法。
 * 例如 VendorActivityManagerService 用于扩展 ActivityManagerService
 * 通过 *Internal类，可以将扩展功能开放给 LocalService, 供 MagicBoostCoreService 这样的外部系统服务使用
 * 有些系统服务没有提供 *Internal 接口，通过这个类，能够在极少直接修改 AOSP Frameworks 的情况下
 * 引出一些接口给外部系统服务使用。
 * @hide
 */
public class VendorSystemServiceFactory {
    private static final String TAG = "VendorSystemServiceFactory";
    private static VendorSystemServiceFactory sInstance;
    private VendorActivityManagerService mAmsImpl;

    /**
     * 获取VendorSystemServiceFactory单例实例
     * @return VendorSystemServiceFactory实例
     */
    public static VendorSystemServiceFactory getInstance() {
        synchronized (VendorSystemServiceFactory.class) {
            if (sInstance == null) {
                sInstance = new VendorSystemServiceFactory();
            }
            return sInstance;
        }
    }

    /**
     * 工厂方法，创建扩展的ActivityManagerService实例
     * @param systemContext 系统上下文
     * @param atm ActivityTaskManagerService实例
     * @return 扩展的ActivityManagerService实例
     */
    public ActivityManagerService makeActivityManagerService(Context systemContext,
            ActivityTaskManagerService atm) {
        Slog.d(TAG, "VendorActivityManagerService make success");
        mAmsImpl = new VendorActivityManagerService(systemContext, atm);
        return mAmsImpl;
    }

    /**
     * 获取PlatformActivityManagerService实例
     * @return PlatformActivityManagerService实例
     */
    public VendorActivityManagerService getAmsExtension() {
        return mAmsImpl;
    }
}
