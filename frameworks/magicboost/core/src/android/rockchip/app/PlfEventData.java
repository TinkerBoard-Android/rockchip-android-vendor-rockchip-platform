package android.rockchip.app;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.TextUtils;

/**
 * @hide
 */
public class PlfEventData implements Parcelable {
    private static final int MAX_POOL_SIZE = 10;
    private static final Object POOL_SYNC = new Object();
    private static PlfEventData sPool;
    private static int sPoolSize = 0;
    PlfEventData next;

    private String mEventName;
    private String mData;
    private long mTimeStamp;
    private Bundle mBundle;

    public static final Creator<PlfEventData> CREATOR = new Creator<PlfEventData>() {
        public PlfEventData createFromParcel(Parcel parcel) {
            PlfEventData PlfEventData = new PlfEventData(parcel);
            return PlfEventData;
        }

        public PlfEventData[] newArray(int i) {
            return new PlfEventData[i];
        }
    };

    public PlfEventData() {
        this("", "", null);
    }

    public PlfEventData(String eventName) {
        this(eventName, "", null);
    }

    public PlfEventData(String eventName , String data) {
        this(eventName, data, null);
    }

    public PlfEventData(String name, Bundle bundle) {
        this(name, "",  bundle);
    }

    public PlfEventData(String name, String data, Bundle bundle) {
        mEventName = name;
        mData = data;
        mTimeStamp = System.currentTimeMillis();
        mBundle = bundle;
    }

    public static PlfEventData obtain() {
        synchronized (POOL_SYNC) {
            if (sPool == null) {
                return new PlfEventData();
            }
            PlfEventData data = sPool;
            sPool = data.next;
            data.next = null;
            sPoolSize--;
            return data;
        }
    }

    public void recycle() {
        mEventName = "";
        mData = "";
        mTimeStamp = 0;
        mBundle = null;
        synchronized (POOL_SYNC) {
            if (sPoolSize < MAX_POOL_SIZE) {
                next = sPool;
                sPool = this;
                sPoolSize++;
            }
        }
    }   

    public static PlfEventData obtain(String eventName) {
        return obtain(eventName, "", null);
    }

    public static PlfEventData obtain(String eventName, String data) {
        return obtain(eventName, data, null);
    }

    public static PlfEventData obtain(String eventName, Bundle bundle) {
        return obtain(eventName, "", bundle);
    }

    public static PlfEventData obtain(String name, String data, Bundle bundle) {
        PlfEventData obtain = obtain();
        obtain.mEventName = name;
        obtain.mTimeStamp = System.currentTimeMillis();
        obtain.mData = data;
        obtain.mBundle = bundle;
        return obtain;
    }

    public PlfEventData(Parcel in) {
        readFromParcel(in);
    }

    public String getEventName() {
        return mEventName;
    }

    public long getTimeStamp() {
        return mTimeStamp;
    }

    public String getData() {
        return mData;
    }

    /**
     * @hide
     */
    public Bundle getBundle() {
        return mBundle;
    }

    public String toString() {
        String sb = "[mEventName=" +
                mEventName +
                ", mData=" +
                mData +
                ", mTimeStamp=" +
                mTimeStamp +
                ", mBundle=" +
                (mBundle != null ? mBundle.toString() : mBundle) +
                "]";
        return sb;
    }

    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flag) {
        parcel.writeString(mEventName);
        if (!TextUtils.isEmpty(mData)) {
            parcel.writeInt(1);
            parcel.writeString(mData);
        } else {
            parcel.writeInt(0);
        }
        parcel.writeLong(mTimeStamp);
        if (mBundle != null) {
            parcel.writeInt(1);
            parcel.writeBundle(mBundle);
        } else {
            parcel.writeInt(0);
        }
    }

    public void readFromParcel(Parcel in) {
        mEventName = in.readString();
        if (in.readInt() != 0) {
            mData = in.readString();
        }
        mTimeStamp = in.readLong();
        if (in.readInt() != 0) {
            mBundle = in.readBundle();
        }
    }
}
