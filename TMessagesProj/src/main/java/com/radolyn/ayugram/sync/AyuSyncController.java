/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2023
 */

package com.radolyn.ayugram.sync;

import android.text.TextUtils;
import android.util.Log;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.radolyn.ayugram.AyuConfig;
import com.radolyn.ayugram.AyuUtils;
import com.radolyn.ayugram.sync.models.*;
import com.radolyn.ayugram.utils.AyuGhostUtils;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import org.telegram.messenger.DispatchQueue;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class AyuSyncController {

    private static final Object stateLock = new Object();
    private static volatile DispatchQueue queue;
    private static final Gson GSON = new Gson();
    private static final Gson GSON_WITH_DATE = new GsonBuilder()
            .setDateFormat("yyyy-MM-dd'T'HH:mm:ssz")
            .create();
    private static final long INITIAL_RETRY_DELAY_MS = 1500L;
    private static final long MAX_RETRY_DELAY_MS = 60000L;
    private static long retryDelayMs = INITIAL_RETRY_DELAY_MS;
    private static final Runnable retryRunnable = AyuSyncController::create;
    private static volatile AyuSyncController instance;
    private final ConcurrentHashMap<Long, Integer> accounts;
    private final OkHttpClient client;

    private static DispatchQueue getQueue() {
        DispatchQueue q = queue;
        if (q == null) {
            synchronized (stateLock) {
                q = queue;
                if (q == null) {
                    q = new DispatchQueue("AyuSyncController");
                    queue = q;
                }
            }
        }
        return q;
    }

    public AyuSyncController() {
        accounts = new ConcurrentHashMap<>();

        var clientBuilder = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(new AyuInterceptor());
        client = clientBuilder.build();
    }

    public static void create() {
        final AyuSyncController localInstance;
        synchronized (stateLock) {
            if (instance != null && !(instance instanceof AyuSyncControllerEmpty)) {
                return;
            }

            if (!AyuConfig.syncEnabled) {
                AyuSyncWebSocketClient.nullifyInstance();
                if (queue != null) {
                    queue.cancelRunnable(retryRunnable);
                }
                instance = new AyuSyncControllerEmpty();
                return;
            }

            localInstance = new AyuSyncController();
            instance = localInstance;
        }

        getQueue().postRunnable(() -> {
            localInstance.loadAccounts();
            localInstance.connect();
        });
    }

    public static AyuSyncController getInstance() {
        var local = instance;
        if (local == null) {
            create();
            local = instance;
        }

        return local;
    }

    public static void nullifyInstance() {
        final AyuSyncController previous;
        synchronized (stateLock) {
            if (instance == null || instance instanceof AyuSyncControllerEmpty) {
                return;
            }

            previous = instance;
            AyuSyncWebSocketClient.nullifyInstance();

            if (queue != null) {
                queue.cancelRunnable(retryRunnable);
            }

            AyuSyncState.setConnectionState(AyuSyncConnectionState.NotRegistered);

            instance = new AyuSyncControllerEmpty();
        }
        if (previous.client != null) {
            previous.client.connectionPool().evictAll();
        }
    }

    public static void resetRetryBackoff() {
        synchronized (stateLock) {
            retryDelayMs = INITIAL_RETRY_DELAY_MS;
            if (queue != null) {
                queue.cancelRunnable(retryRunnable);
            }
        }
    }

    public static void scheduleReconnect() {
        if (!AyuConfig.syncEnabled) {
            return;
        }
        enqueueRetry();
    }

    private static void enqueueRetry() {
        if (!AyuConfig.syncEnabled) {
            return;
        }
        synchronized (stateLock) {
            long delay = retryDelayMs;
            retryDelayMs = Math.min(retryDelayMs * 2, MAX_RETRY_DELAY_MS);
            DispatchQueue q = getQueue();
            q.cancelRunnable(retryRunnable);
            q.postRunnable(retryRunnable, delay);
        }
    }

    private void loadAccounts() {
        accounts.clear();

        for (int id = 0; id < UserConfig.MAX_ACCOUNT_COUNT; id++) {
            var userConfig = UserConfig.getInstance(id);
            if (userConfig.isClientActivated()) {
                accounts.put(userConfig.getClientUserId(), id);
            }
        }
    }

    public void connect() {
        if (TextUtils.isEmpty(AyuSyncConfig.getToken())) {
            nullifyInstance();
            AyuSyncState.setConnectionState(AyuSyncConnectionState.NoToken);
            // don't enqueue retry
            // there will be an attempt when token changed
            return;
        }

        var self = getSelfForConnect();

        if (self == null) {
            nullifyInstance();
            AyuSyncState.setConnectionState(AyuSyncConnectionState.InvalidToken);
            // retry already enqueued if needed
            return;
        }

        // note for the code explorers:
        // yes, you can nullify this code in smali, but we have server side check,
        // so you can't sync without AyuGram MVP.
        if (!self.isMVP) {
            nullifyInstance();
            AyuSyncState.setConnectionState(AyuSyncConnectionState.NoMVP);
            return;
        }

        var deviceName = AyuUtils.getDeviceName();
        var deviceIdentifier = AyuUtils.getDeviceIdentifier();

        var url = AyuSyncConfig.getRegisterDeviceURL();

        var obj = new JsonObject();
        obj.addProperty("name", deviceName);
        obj.addProperty("identifier", deviceIdentifier);

        var body = RequestBody.create(obj.toString(), MediaType.get("application/json; charset=utf-8"));

        var request = new Request.Builder()
                .url(url)
                .post(body)
                .build();

        boolean success;
        try (var response = client.newCall(request).execute()) {
            success = response.isSuccessful();
            Log.d("AyuSync", "Register device status: " + response.code());
            AyuSyncState.setRegisterStatusCode(response.code());
        } catch (IOException e) {
            success = false;
            Log.d("AyuSync", "Failed to register device: " + e.getMessage());
        }

        if (success) {
            AyuSyncState.setConnectionState(AyuSyncConnectionState.Disconnected);
        }

        if (!success) {
            nullifyInstance();
            AyuSyncState.setConnectionState(AyuSyncConnectionState.NotRegistered);
            enqueueRetry();
            return;
        }

        var res = AyuSyncWebSocketClient.create();
        Log.d("AyuSync", "WebSocket client created: " + res);
    }

    private AyuUser getSelfForConnect() {
        var url = AyuSyncConfig.getUserDataURL();

        var request = new Request.Builder()
                .url(url)
                .get()
                .build();

        try (var response = client.newCall(request).execute()) {
            int code = response.code();
            Log.d("AyuSync", "Get self status: " + code);

            var responseBody = response.body();
            if (!response.isSuccessful() || responseBody == null) {
                if (code >= 500 || code == 429) {
                    enqueueRetry();
                }
                return null;
            }

            return GSON_WITH_DATE.fromJson(responseBody.string(), AyuUser.class);
        } catch (Exception e) {
            Log.d("AyuSync", "Failed to get self: " + e.getMessage());
            enqueueRetry();
        }

        return null;
    }

    public void forceSync() {
        getQueue().postRunnable(this::forceSyncInner);
    }

    private void forceSyncInner() {
        var userId = UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId();

        var url = AyuSyncConfig.getForceSyncURL();

        var obj = new JsonObject();
        obj.addProperty("userId", userId);
        obj.addProperty("fromDate", 0);

        var body = RequestBody.create(obj.toString(), MediaType.get("application/json; charset=utf-8"));

        var request = new Request.Builder()
                .url(url)
                .post(body)
                .build();

        try (var response = client.newCall(request).execute()) {
            Log.d("AyuSync", "Force sync status: " + response.code());
        } catch (IOException e) {
            Log.d("AyuSync", "Failed to force sync: " + e.getMessage());
        }
    }

    public void onForceSync(SyncForce req) {
        if (req == null) {
            return;
        }
        var accountId = accounts.get(req.userId);
        if (accountId == null) {
            Log.w("AyuSync", "onForceSync for unknown userId: " + req.userId);
            return;
        }

        var ws = AyuSyncWebSocketClient.getInstance();
        if (ws == null) {
            return;
        }

        var controller = MessagesController.getInstance(accountId);

        // ~ sync dialog states
        var dialogs = controller.getAllDialogs();
        var readsBatchEvent = new SyncBatch();
        readsBatchEvent.userId = req.userId;

        readsBatchEvent.args = new SyncBatch.SyncBatchArgs();

        for (var dialog : dialogs) {
            var dialogId = dialog.id;
            var dialogReadMaxId = dialog.read_inbox_max_id;

            var unread = controller.getDialogUnreadCount(dialog);

            var readEv = new SyncRead();
            readEv.userId = req.userId;

            readEv.args = new SyncRead.SyncReadArgs();
            readEv.args.dialogId = dialogId;
            readEv.args.untilId = dialogReadMaxId;
            readEv.args.unread = unread;

            readsBatchEvent.args.events.add(readEv);
        }

        var readEventsMessage = GSON.toJson(readsBatchEvent);
        ws.send(readEventsMessage);

        // ~ sync edits history
//        var editedMessageDao = AyuData.getEditedMessageDao();
//        var editedMessagesCount = editedMessageDao.getSyncCount(req.userId, req.args.fromDate);
//
//        var pages = Math.ceil(editedMessagesCount / 50.0);
//        for (var page = 0; page < pages; ++page) {
//            var edits = editedMessageDao.getForSync(req.userId, req.args.fromDate, page * 50);
//
//            var editsMessage = new Gson().toJson(edits);
//            ws.send(editsMessage);
//        }

        var finishEvent = GSON.toJson(new SyncForceFinish());
        ws.send(finishEvent);
    }

    public void onBatchSync(JsonObject req) {
        if (req == null || !req.has("args") || !req.get("args").isJsonObject()) {
            return;
        }
        var args = req.getAsJsonObject("args");
        if (!args.has("events") || !args.get("events").isJsonArray()) {
            return;
        }
        for (var event : args.getAsJsonArray("events")) {
            if (event != null && event.isJsonObject()) {
                invokeHandler(event.getAsJsonObject());
            }
        }
    }

    public void syncRead(int accountId, long dialogId, int untilId) {
        var controller = MessagesController.getInstance(accountId);
        var dialog = controller.getDialog(dialogId);
        if (dialog == null) {
            return;
        }
        var unread = controller.getDialogUnreadCount(dialog);

        var req = new SyncRead();
        req.userId = UserConfig.getInstance(accountId).getClientUserId();

        req.args = new SyncRead.SyncReadArgs();
        req.args.dialogId = dialogId;
        req.args.untilId = untilId;
        req.args.unread = unread;

        Log.d("AyuSync", "count: " + unread);

        var message = GSON.toJson(req);

        Log.d("AyuSync", "Sending sync_read: " + message);
        var ws = AyuSyncWebSocketClient.getInstance();
        if (ws != null) {
            ws.send(message);
        }
    }

    public void onSyncRead(SyncRead req) {
        if (req == null || req.args == null) {
            return;
        }
        var accountId = accounts.get(req.userId);
        if (accountId == null) {
            Log.w("AyuSync", "onSyncRead for unknown userId: " + req.userId);
            return;
        }

        var controller = MessagesController.getInstance(accountId);

        var dialog = controller.getDialog(req.args.dialogId);
        if (dialog == null || dialog.unread_count <= req.args.unread) {
            return;
        }

        AyuGhostUtils.markReadLocally(accountId, req.args.dialogId, req.args.untilId, req.args.unread);
    }

    public void invokeHandler(JsonObject req) {
        if (req == null || !req.has("userId") || !req.has("type")) {
            return;
        }
        Log.d("AyuSync", req.toString());

        var userId = req.get("userId").getAsLong();
        var type = req.get("type").getAsString();

        Log.d("AyuSync", "userId: " + userId + ", type: " + type);

        if (!accountExists(userId)) {
            Log.w("AyuSync", "Sync for unknown account: " + userId);
            return;
        }

        switch (type) {
            case "sync_force":
                onForceSync(GSON.fromJson(req, SyncForce.class));
                break;
            case "sync_batch":
                onBatchSync(req);
                break;
            case "sync_read":
                onSyncRead(GSON.fromJson(req, SyncRead.class));
                break;
            default:
                Log.d("AyuSync", "Unknown sync type: " + type);
                break;
        }
    }

    public boolean accountExists(long userId) {
        return userId == 0 || accounts.containsKey(userId);
    }
}
