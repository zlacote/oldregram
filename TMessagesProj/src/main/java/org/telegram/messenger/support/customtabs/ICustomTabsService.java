/*
 * Copyright (C) 2015 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.telegram.messenger.support.customtabs;

import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

import java.util.ArrayList;
import java.util.List;

public interface ICustomTabsService extends IInterface {
    boolean warmup(long var1) throws RemoteException;

    boolean newSession(ICustomTabsCallback var1) throws RemoteException;

    boolean mayLaunchUrl(ICustomTabsCallback var1, Uri var2, Bundle var3, List<Bundle> var4) throws RemoteException;

    Bundle extraCommand(String var1, Bundle var2) throws RemoteException;

    boolean updateVisuals(ICustomTabsCallback var1, Bundle var2) throws RemoteException;

    boolean requestPostMessageChannel(ICustomTabsCallback var1, Uri var2) throws RemoteException;

    int postMessage(ICustomTabsCallback var1, String var2, Bundle var3) throws RemoteException;

    abstract class Stub extends Binder implements ICustomTabsService {
        private static final String DESCRIPTOR = "android.support.customtabs.ICustomTabsService";
        static final int TRANSACTION_warmup = 2;
        static final int TRANSACTION_newSession = 3;
        static final int TRANSACTION_mayLaunchUrl = 4;
        static final int TRANSACTION_extraCommand = 5;
        static final int TRANSACTION_updateVisuals = 6;
        static final int TRANSACTION_requestPostMessageChannel = 7;
        static final int TRANSACTION_postMessage = 8;

        public Stub() {
            this.attachInterface(this, DESCRIPTOR);
        }

        public static ICustomTabsService asInterface(IBinder obj) {
            return CustomTabsStubHelper.asInterface(obj, DESCRIPTOR, ICustomTabsService.class, Proxy::new);
        }

        public IBinder asBinder() {
            return this;
        }

        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            switch(code) {
                case TRANSACTION_warmup: {
                    data.enforceInterface(DESCRIPTOR);
                    long _arg02 = data.readLong();
                    boolean _result = this.warmup(_arg02);
                    reply.writeNoException();
                    reply.writeInt(_result ? 1 : 0);
                    return true;
                }
                case TRANSACTION_newSession: {
                    data.enforceInterface(DESCRIPTOR);
                    ICustomTabsCallback _arg0 = CustomTabsStubHelper.readCallback(data);
                    boolean _result = this.newSession(_arg0);
                    reply.writeNoException();
                    reply.writeInt(_result ? 1 : 0);
                    return true;
                }
                case TRANSACTION_mayLaunchUrl: {
                    data.enforceInterface(DESCRIPTOR);
                    ICustomTabsCallback _arg0 = CustomTabsStubHelper.readCallback(data);
                    Uri _arg11 = CustomTabsStubHelper.readParcelable(data, Uri.CREATOR);
                    Bundle _arg2 = CustomTabsStubHelper.readParcelable(data, Bundle.CREATOR);
                    ArrayList _result2 = data.createTypedArrayList(Bundle.CREATOR);
                    boolean _result = this.mayLaunchUrl(_arg0, _arg11, _arg2, _result2);
                    reply.writeNoException();
                    reply.writeInt(_result ? 1 : 0);
                    return true;
                }
                case TRANSACTION_extraCommand: {
                    data.enforceInterface(DESCRIPTOR);
                    String _arg01 = data.readString();
                    Bundle _arg12 = CustomTabsStubHelper.readParcelable(data, Bundle.CREATOR);
                    Bundle _result = this.extraCommand(_arg01, _arg12);
                    reply.writeNoException();
                    CustomTabsStubHelper.writeParcelable(reply, _result, 1);
                    return true;
                }
                case TRANSACTION_updateVisuals: {
                    data.enforceInterface(DESCRIPTOR);
                    ICustomTabsCallback _arg0 = CustomTabsStubHelper.readCallback(data);
                    Bundle _arg12 = CustomTabsStubHelper.readParcelable(data, Bundle.CREATOR);
                    boolean _result = this.updateVisuals(_arg0, _arg12);
                    reply.writeNoException();
                    reply.writeInt(_result ? 1 : 0);
                    return true;
                }
                case TRANSACTION_requestPostMessageChannel: {
                    data.enforceInterface(DESCRIPTOR);
                    ICustomTabsCallback _arg0 = CustomTabsStubHelper.readCallback(data);
                    Uri _arg11 = CustomTabsStubHelper.readParcelable(data, Uri.CREATOR);
                    boolean _result = this.requestPostMessageChannel(_arg0, _arg11);
                    reply.writeNoException();
                    reply.writeInt(_result ? 1 : 0);
                    return true;
                }
                case TRANSACTION_postMessage: {
                    data.enforceInterface(DESCRIPTOR);
                    ICustomTabsCallback _arg0 = CustomTabsStubHelper.readCallback(data);
                    String _arg1 = data.readString();
                    Bundle _arg2 = CustomTabsStubHelper.readParcelable(data, Bundle.CREATOR);
                    int _result = this.postMessage(_arg0, _arg1, _arg2);
                    reply.writeNoException();
                    reply.writeInt(_result);
                    return true;
                }
                case 1598968902:
                    reply.writeString(DESCRIPTOR);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements ICustomTabsService {
            private IBinder mRemote;

            Proxy(IBinder remote) {
                this.mRemote = remote;
            }

            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return DESCRIPTOR;
            }

            public boolean warmup(long flags) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                boolean _result;
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeLong(flags);
                    this.mRemote.transact(TRANSACTION_warmup, _data, _reply, 0);
                    _reply.readException();
                    _result = 0 != _reply.readInt();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

                return _result;
            }

            public boolean newSession(ICustomTabsCallback callback) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                boolean _result;
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    CustomTabsStubHelper.writeCallback(_data, callback);
                    this.mRemote.transact(TRANSACTION_newSession, _data, _reply, 0);
                    _reply.readException();
                    _result = 0 != _reply.readInt();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

                return _result;
            }

            public boolean mayLaunchUrl(ICustomTabsCallback callback, Uri url, Bundle extras, List<Bundle> otherLikelyBundles) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                boolean _result;
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    CustomTabsStubHelper.writeCallback(_data, callback);
                    CustomTabsStubHelper.writeParcelable(_data, url);
                    CustomTabsStubHelper.writeParcelable(_data, extras);
                    _data.writeTypedList(otherLikelyBundles);

                    this.mRemote.transact(TRANSACTION_mayLaunchUrl, _data, _reply, 0);
                    _reply.readException();
                    _result = 0 != _reply.readInt();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

                return _result;
            }

            public Bundle extraCommand(String commandName, Bundle args) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                Bundle _result;
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(commandName);
                    CustomTabsStubHelper.writeParcelable(_data, args);

                    this.mRemote.transact(TRANSACTION_extraCommand, _data, _reply, 0);
                    _reply.readException();
                    _result = CustomTabsStubHelper.readParcelable(_reply, Bundle.CREATOR);
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

                return _result;
            }

            public boolean updateVisuals(ICustomTabsCallback callback, Bundle bundle) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                boolean _result;
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    CustomTabsStubHelper.writeCallback(_data, callback);
                    CustomTabsStubHelper.writeParcelable(_data, bundle);

                    this.mRemote.transact(TRANSACTION_updateVisuals, _data, _reply, 0);
                    _reply.readException();
                    _result = 0 != _reply.readInt();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

                return _result;
            }

            public boolean requestPostMessageChannel(ICustomTabsCallback callback, Uri postMessageOrigin) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                boolean _result;
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    CustomTabsStubHelper.writeCallback(_data, callback);
                    CustomTabsStubHelper.writeParcelable(_data, postMessageOrigin);

                    this.mRemote.transact(TRANSACTION_requestPostMessageChannel, _data, _reply, 0);
                    _reply.readException();
                    _result = 0 != _reply.readInt();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

                return _result;
            }

            public int postMessage(ICustomTabsCallback callback, String message, Bundle extras) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                int _result;
                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    CustomTabsStubHelper.writeCallback(_data, callback);
                    _data.writeString(message);
                    CustomTabsStubHelper.writeParcelable(_data, extras);

                    this.mRemote.transact(TRANSACTION_postMessage, _data, _reply, 0);
                    _reply.readException();
                    _result = _reply.readInt();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

                return _result;
            }
        }
    }
}
