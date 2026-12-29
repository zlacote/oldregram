/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2023
 */

package com.radolyn.ayugram.sync;

import androidx.media3.common.util.Log;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.radolyn.ayugram.AyuConfig;
import com.radolyn.ayugram.AyuUtils;
import dev.gustavoavila.websocketclient.WebSocketClient;
import dev.gustavoavila.websocketclient.exceptions.InvalidServerHandshakeException;

import java.net.URI;
import java.net.URISyntaxException;

public class AyuSyncWebSocketClient extends WebSocketClient {

    private static final Gson GSON = new Gson();
    private static volatile AyuSyncWebSocketClient instance;

    private AyuSyncWebSocketClient(URI uri) {
        super(uri);
    }

    public static synchronized boolean create() {
        if (instance != null) {
            return true;
        }

        URI url;
        try {
            url = new URI(AyuSyncConfig.getWebSocketURL());
        } catch (URISyntaxException e) {
            return false;
        }

        Log.d("AyuSync", "Creating new WebSocket client");

        var client = new AyuSyncWebSocketClient(url);

        client.setConnectTimeout(5000);
        client.setReadTimeout(60000);
        client.addHeader("X-APP-PACKAGE", AyuUtils.getPackageName());
        client.addHeader("X-DEVICE-IDENTIFIER", AyuUtils.getDeviceIdentifier());
        client.addHeader("Authorization", AyuSyncConfig.getToken());
        client.enableAutomaticReconnection(1500);
        instance = client;
        client.connect();

        return true;
    }

    public static AyuSyncWebSocketClient getInstance() {
        var local = instance;
        if (local == null) {
            synchronized (AyuSyncWebSocketClient.class) {
                local = instance;
                if (local == null) {
                    create();
                    local = instance;
                }
            }
        }

        return local;
    }

    public static synchronized void nullifyInstance() {
        var local = instance;
        if (local == null) {
            return;
        }
        instance = null;

        AyuSyncState.setConnectionState(AyuSyncConnectionState.Disconnected);

        try {
            // crashed once with "java.lang.IllegalStateException: Timer already cancelled."
            local.close(200, 0, "nullified");
        } catch (Exception e) {
            Log.e("AyuSync", "Error while closing WebSocket", e);
        }
    }

    @Override
    public void send(String message) {
        try {
            super.send(message);

            AyuSyncState.setLastSent((int) (System.currentTimeMillis() / 1000));
        } catch (Exception e) {
            Log.e("AyuSync", "Error while sending message", e);
        }
    }

    @Override
    public void onOpen() {
        AyuSyncController.resetRetryBackoff();
        AyuSyncState.setConnectionState(AyuSyncConnectionState.Connected);

        Log.d("AyuSync", "Connected to the origin");
    }

    @Override
    public void onTextReceived(String message) {
        AyuSyncState.setLastReceived((int) (System.currentTimeMillis() / 1000));

        try {
            var response = GSON.fromJson(message, JsonObject.class);
            if (response != null) {
                AyuSyncController.getInstance().invokeHandler(response);
            }
        } catch (Exception e) {
            Log.e("AyuSync", "Error while invoking handler", e);
        }
    }

    @Override
    public void onBinaryReceived(byte[] data) {
        Log.d("AyuSync", "binary received");
    }

    @Override
    public void onPingReceived(byte[] data) {
//        Log.d("AyuSync", "ping!");
    }

    @Override
    public void onPongReceived(byte[] data) {
//        Log.d("AyuSync", "pong!");
    }

    @Override
    public void onException(Exception e) {
        AyuSyncState.setConnectionState(AyuSyncConnectionState.Disconnected);

        Log.e("AyuSync", e.toString());

        if ((e instanceof InvalidServerHandshakeException) && AyuConfig.syncEnabled && instance == this) {
            // this library doesn't support any other exception except `IOException`
            // so we have to reinitialize instance

            // using reflection call doesn't work

            AyuSyncController.nullifyInstance();
            AyuSyncController.scheduleReconnect();
        }
    }

    @Override
    public void onCloseReceived(int reason, String description) {
        AyuSyncState.setConnectionState(AyuSyncConnectionState.Disconnected);

        Log.d("AyuSync", "Disconnected from the origin: " + description);
    }
}
