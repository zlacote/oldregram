package org.telegram.messenger.support.customtabs;

import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.Parcelable;

final class CustomTabsStubHelper {

    interface ProxyFactory<T> {
        T create(IBinder remote);
    }

    private CustomTabsStubHelper() {
    }

    static <T extends IInterface> T asInterface(IBinder obj, String descriptor, Class<T> interfaceClass, ProxyFactory<T> proxyFactory) {
        if (obj == null) {
            return null;
        }
        IInterface iin = obj.queryLocalInterface(descriptor);
        return iin != null && interfaceClass.isInstance(iin) ? interfaceClass.cast(iin) : proxyFactory.create(obj);
    }

    static <T> T readParcelable(Parcel data, Parcelable.Creator<T> creator) {
        if (0 != data.readInt()) {
            return creator.createFromParcel(data);
        } else {
            return null;
        }
    }

    static void writeParcelable(Parcel dest, Parcelable value) {
        writeParcelable(dest, value, 0);
    }

    static void writeParcelable(Parcel dest, Parcelable value, int flags) {
        if (value != null) {
            dest.writeInt(1);
            value.writeToParcel(dest, flags);
        } else {
            dest.writeInt(0);
        }
    }

    static ICustomTabsCallback readCallback(Parcel data) {
        return ICustomTabsCallback.Stub.asInterface(data.readStrongBinder());
    }

    static void writeCallback(Parcel dest, ICustomTabsCallback callback) {
        dest.writeStrongBinder(callback != null ? callback.asBinder() : null);
    }
}
