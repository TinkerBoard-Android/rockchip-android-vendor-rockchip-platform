package com.android.server.am;

import android.annotation.NonNull;
import androidx.annotation.Keep;

// service injector
import com.android.server.ProcessStateInfo;

import java.util.List;

/**
 * Vendor扩展的ActivityManagerService内部接口
 * 可以通过 LocalServices 提供给其他组件使用，如 MagicBoostCoreService
 * @hide
 */
@Keep
public abstract class VendorActivityManagerServiceInternal {
    @NonNull
    public abstract List<ProcessStateInfo> getRunningProcesses();
}