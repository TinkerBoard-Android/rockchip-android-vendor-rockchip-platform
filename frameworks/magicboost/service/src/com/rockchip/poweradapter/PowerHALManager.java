package com.rockchip.poweradapter;

import rockchip.hardware.power.IMagicBoost;
import rockchip.hardware.power.IBoostSession;
import rockchip.hardware.power.BoostSessionTag;
import rockchip.hardware.power.IBoostSessionCallback;
import rockchip.hardware.power.BoostConfig;

import java.util.NoSuchElementException;

import android.content.Context;
import android.hardware.power.IPower;
import android.os.IBinder;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;

/**
 * Manages the connection to the Power HAL and the MagicBoost extension.
 * This class provides a session-based interface for performance control.
 */
/**
 * @hide
 * */
public final class PowerHALManager {
    private static final String TAG = "PowerHALManager";
    private static final String POWER_HAL_INSTANCE = "android.hardware.power.IPower/default";

    private volatile static PowerHALManager sInstance;
    private final Object mLock = new Object();
    private IPower mPowerService;
    private IMagicBoost mMagicBoostService;
    private IBoostSession mSession;

    private PowerHALManager(Context context) {
        connectToPowerHAL();
    }

    public static PowerHALManager getInstance(Context context) {
        if (sInstance == null) {
            synchronized (PowerHALManager.class) {
                if (sInstance == null) {
                    sInstance = new PowerHALManager(context.getApplicationContext());
                }
            }
        }
        return sInstance;
    }

    private void connectToPowerHAL() {
        synchronized (mLock) {
            if (mPowerService != null) return;
            try {
                IBinder binder = ServiceManager.getService(POWER_HAL_INSTANCE);
                if (binder == null) {
                    Log.e(TAG, "Failed to get Power HAL service.");
                    return;
                }
                mPowerService = IPower.Stub.asInterface(binder);
                IBinder extension = mPowerService.asBinder().getExtension();
                if (extension == null) {
                    Log.e(TAG, "Failed to get MagicBoost extension from Power HAL.");
                    return;
                }
                mMagicBoostService = IMagicBoost.Stub.asInterface(extension);
                Log.i(TAG, "Successfully connected to Power HAL and MagicBoost extension.");

                BoostSessionTag tag = new BoostSessionTag();
                tag.pid = Process.myPid();
                tag.tid = Process.myTid();
                tag.tag = "system_server"; // Or a more specific tag
                mMagicBoostService.openSessionAsync(tag, new IBoostSessionCallback.Stub() {
                    @Override
                    public void onSessionCreated(int status, IBoostSession session) {
                        if (status == 0) {
                            mSession = session;
                            Log.i(TAG, "Session created successfully.");
                        } else {
                            Log.e(TAG, "Failed to create session: " + status);
                        }
                    }
                    @Override
                    public String getInterfaceHash() {
                        return IBoostSessionCallback.HASH;
                    }

                    @Override
                    public int getInterfaceVersion() {
                        return IBoostSessionCallback.VERSION;
                    }
                });
            } catch (RemoteException | NoSuchElementException e) {
                Log.e(TAG, "Failed to connect to Power HAL service", e);
                mPowerService = null;
                mMagicBoostService = null;
            }
        }
    }

    /**
     * Checks if a profile is supported by the MagicBoost service.
     *
     * @param profileName The name of the profile to check.
     * @return True if the profile is supported, false otherwise.
     */
    public boolean isProfileSupported(String profileName) {
        synchronized (mLock) {
            if (mMagicBoostService == null) {
                return false;
            }
            return true;
            // TODO: check if the profile is supported with getAvailableProfiles
            // try {
            //     return mMagicBoostService.isProfileSupported(profileName);
            // } catch (RemoteException e) {
            //     Log.e(TAG, "Failed to check if profile is supported: " + profileName, e);
            //     return false;
            // }
        }
    }

    private IBoostSession getSession() {
        synchronized (mLock) {
            if (mMagicBoostService == null) {
                Log.w(TAG, "MagicBoost service not available, cannot create session.");
                return null;
            }
            return mSession;
        }
    }

    /**
     * Acquires a performance profile for a given duration.
     *
     * @param profileName The name of the profile to acquire (e.g., from PowerHintVendor).
     * @param durationMs  The duration in milliseconds. 0 for indefinite.
     */
    public void acquireProfile(String profileName, int durationMs) {
        if (mMagicBoostService == null) {
            return;
        }
        IBoostSession session = getSession();
        if (session != null) {
            try {
                session.acquire(profileName, durationMs);
            } catch (RemoteException e) {
                Log.e(TAG, "Failed to acquire profile: " + profileName, e);
            }
        }
    }

    /**
     * Releases a previously acquired performance profile.
     *
     * @param profileName The name of the profile to release.
     */
    public void releaseProfile(String profileName) {
        if (mMagicBoostService == null) {
            return;
        }
        IBoostSession session = getSession();
        if (session != null) {
            try {
                if (profileName != null) {
                    session.release(profileName);
                } else {
                    // release all profiles
                    session.close();
                }
            } catch (RemoteException e) {
                Log.e(TAG, "Failed to release profile: " + profileName, e);
            }
        }
    }

    /**
     * Sets the CPU affinity for a specific thread.
     *
     * @param tid  The thread ID.
     * @param mask The CPU core mask.
     * @return 0 on success, otherwise an error code.
     */
    public int setAffinity(int tid, int mask) {
        synchronized (mLock) {
            if (mMagicBoostService != null) {
                try {
                    mMagicBoostService.setThreadAffinity(tid, mask);
                    return 0;
                } catch (RemoteException e) {
                    Log.e(TAG, "Failed to set thread affinity for tid: " + tid, e);
                    return -1;
                }
            }
        }
        return -1;
    }

    /**
     * Registers a new dynamic performance profile from a configuration.
     *
     * @param name The name for the new combined profile.
     * @param constituentProfiles An array of predefined profile names to combine.
     */
    public void registerBoostConfig(String name, String[] constituentProfiles) {
        synchronized (mLock) {
            if (mMagicBoostService != null) {
                try {
                    BoostConfig config = new BoostConfig();
                    config.name = name;
                    config.constituentProfiles = constituentProfiles;
                    mMagicBoostService.registerBoostConfig(config);
                } catch (RemoteException e) {
                    Log.e(TAG, "Failed to register boost config: " + name, e);
                }
            }
        }
    }

    /**
     * Unregisters a previously registered dynamic performance profile.
     *
     * @param name The name of the profile to unregister.
     */
    public void unregisterBoostConfig(String name) {
        synchronized (mLock) {
            if (mMagicBoostService != null) {
                try {
                    mMagicBoostService.unregisterBoostConfig(name);
                } catch (RemoteException e) {
                    Log.e(TAG, "Failed to unregister boost config: " + name, e);
                }
            }
        }
    }
}
