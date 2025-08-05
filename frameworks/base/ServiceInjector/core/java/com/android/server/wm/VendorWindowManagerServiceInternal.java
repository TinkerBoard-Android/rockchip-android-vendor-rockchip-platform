package com.android.server.wm;


import android.annotation.NonNull;
import androidx.annotation.Keep;

import android.view.WindowManagerPolicyConstants;

/**
 * Vendor Window Manager Service internal interface.
 * @hide
 */
@Keep
public abstract class VendorWindowManagerServiceInternal {
    public abstract void registerPointerEventListener(@NonNull WindowManagerPolicyConstants.PointerEventListener listener, int displayId);
    public abstract void unregisterPointerEventListener(@NonNull WindowManagerPolicyConstants.PointerEventListener listener, int displayId);
}
