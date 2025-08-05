package android.rockchip.app;

import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Singleton;

import android.rockchip.app.IMagicBoostNotifier;
import android.rockchip.app.PlfEventData;
import android.content.RKContext;

/**
 * Client-side interface for the MagicBoostCoreService.
 * @hide
 */
public class MagicBoostClient {
    private static final String TAG = "MagicBoostClient";

    private static final Singleton<IMagicBoostNotifier> sServiceSingleton = new Singleton<IMagicBoostNotifier>() {
        @Override
        protected IMagicBoostNotifier create() {
            final IBinder binder = ServiceManager.getService(RKContext.PLATFORM_MAGICBOOST_SERVICE);
            if (binder == null) {
                return null;
            }
            return IMagicBoostNotifier.Stub.asInterface(binder);
        }
    };

    public static MagicBoostClient get() {
        return new MagicBoostClient();
    }

    public void reportEvent(PlfEventData plfEventData) {
        IMagicBoostNotifier service = sServiceSingleton.get();
        if (service != null) {
            try {
                service.reportEvent(plfEventData);
            } catch (RemoteException e) {
                // Ignore, the service will handle it.
            }
        }
    }

    public void reportNativeEvent(String eventName, int data1, int data2, int data3, int data4) {
        IMagicBoostNotifier service = sServiceSingleton.get();
        if (service != null) {
            try {
                service.reportNativeEvent(eventName, data1, data2, data3, data4);
            } catch (RemoteException e) {
                // Ignore.
            }
        }
    }
}
