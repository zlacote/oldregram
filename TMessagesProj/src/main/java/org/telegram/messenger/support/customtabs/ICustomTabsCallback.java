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

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;

public interface ICustomTabsCallback extends IInterface {
    void onNavigationEvent(int var1, Bundle var2) throws RemoteException;

    void extraCallback(String var1, Bundle var2) throws RemoteException;

    void onMessageChannelReady(Bundle var1) throws RemoteException;

    void onPostMessage(String var1, Bundle var2) throws RemoteException;

    abstract class Stub extends Binder implements ICustomTabsCallback {
        private static final String DESCRIPTOR = "android.support.customtabs.ICustomTabsCallback";
        static final int TRANSACTION_onNavigationEvent = 2;
        static final int TRANSACTION_extraCallback = 3;
        static final int TRANSACTION_onMessageChannelReady = 4;
        static final int TRANSACTION_onPostMessage = 5;

        public Stub() {
            this.attachInterface(this, DESCRIPTOR);
        }

        public static ICustomTabsCallback asInterface(IBinder obj) {
            return CustomTabsStubHelper.asInterface(obj, DESCRIPTOR, ICustomTabsCallback.class, Proxy::new);
        }

        public IBinder asBinder() {
            return this;
        }

        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            String _arg0;
            Bundle _arg1;
            switch(code) {
                case TRANSACTION_onNavigationEvent:
                    data.enforceInterface(DESCRIPTOR);
                    int _arg02 = data.readInt();
                    _arg1 = CustomTabsStubHelper.readParcelable(data, Bundle.CREATOR);
                    this.onNavigationEvent(_arg02, _arg1);
                    reply.writeNoException();
                    return true;
                case TRANSACTION_extraCallback:
                    data.enforceInterface(DESCRIPTOR);
                    _arg0 = data.readString();
                    _arg1 = CustomTabsStubHelper.readParcelable(data, Bundle.CREATOR);
                    this.extraCallback(_arg0, _arg1);
                    reply.writeNoException();
                    return true;
                case TRANSACTION_onMessageChannelReady:
                    data.enforceInterface(DESCRIPTOR);
                    _arg1 = CustomTabsStubHelper.readParcelable(data, Bundle.CREATOR);
                    this.onMessageChannelReady(_arg1);
                    reply.writeNoException();
                    return true;
                case TRANSACTION_onPostMessage:
                    data.enforceInterface(DESCRIPTOR);
                    _arg0 = data.readString();
                    _arg1 = CustomTabsStubHelper.readParcelable(data, Bundle.CREATOR);
                    this.onPostMessage(_arg0, _arg1);
                    reply.writeNoException();
                    return true;
                case 1598968902:
                    reply.writeString(DESCRIPTOR);
                    return true;
                default:
                    return super.onTransact(code, data, reply, flags);
            }
        }

        private static class Proxy implements ICustomTabsCallback {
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

            public void onNavigationEvent(int navigationEvent, Bundle extras) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeInt(navigationEvent);
                    CustomTabsStubHelper.writeParcelable(_data, extras);

                    this.mRemote.transact(TRANSACTION_onNavigationEvent, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

            }

            public void extraCallback(String callbackName, Bundle args) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(callbackName);
                    CustomTabsStubHelper.writeParcelable(_data, args);

                    this.mRemote.transact(TRANSACTION_extraCallback, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

            }

            public void onMessageChannelReady(Bundle extras) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    CustomTabsStubHelper.writeParcelable(_data, extras);

                    this.mRemote.transact(TRANSACTION_onMessageChannelReady, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

            }

            public void onPostMessage(String message, Bundle extras) throws RemoteException {
                Parcel _data = Parcel.obtain();
                Parcel _reply = Parcel.obtain();

                try {
                    _data.writeInterfaceToken(DESCRIPTOR);
                    _data.writeString(message);
                    CustomTabsStubHelper.writeParcelable(_data, extras);

                    this.mRemote.transact(TRANSACTION_onPostMessage, _data, _reply, 0);
                    _reply.readException();
                } finally {
                    _reply.recycle();
                    _data.recycle();
                }

            }
        }
    }
}
