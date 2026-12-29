/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2023
 */

package com.radolyn.ayugram.easy;

import com.radolyn.ayugram.utils.AyuGhostUtils;
import org.telegram.messenger.*;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.HashMap;

public class AyuEasyUtils {
    public static void loadDocumentsSync(int currentAccount, ArrayList<MessageObject> toBeDownloaded) {
        if (toBeDownloaded == null || toBeDownloaded.isEmpty()) {
            return;
        }

        var loadable = new ArrayList<MessageObject>(toBeDownloaded.size());
        for (var message : toBeDownloaded) {
            if (message == null || message.messageOwner == null) {
                continue;
            }
            if (message.getDocument() != null) {
                loadable.add(message);
            } else {
                var photo = MessageObject.getPhoto(message.messageOwner);
                if (photo != null && photo.sizes != null && FileLoader.getClosestPhotoSizeWithSize(photo.sizes, AndroidUtilities.getPhotoSize()) != null) {
                    loadable.add(message);
                }
            }
        }

        if (loadable.isEmpty()) {
            return;
        }

        var waiter = new DummyFileLoadWaiter(currentAccount, loadable);
        waiter.subscribe();

        var fileLoader = FileLoader.getInstance(currentAccount);

        for (var message : loadable) {
            var doc = message.getDocument();
            var photo = MessageObject.getPhoto(message.messageOwner);

            if (doc != null) {
                fileLoader.loadFile(doc, message, FileLoader.PRIORITY_HIGH, 0);
            } else if (photo != null) {
                var path = ImageLocation.getForPhoto(FileLoader.getClosestPhotoSizeWithSize(photo.sizes, AndroidUtilities.getPhotoSize()), photo);
                fileLoader.loadFile(path, message, null, FileLoader.PRIORITY_HIGH, 0);
            }
        }

        waiter.await();
    }

    public static void sendTextMessageSync(
            int currentAccount,
            String message,
            long peer,
            MessageObject replyToMsg,
            MessageObject replyToTopMsg,
            TLRPC.WebPage webPage,
            boolean searchLinks,
            ArrayList<TLRPC.MessageEntity> entities,
            boolean notify
    ) {
        var dialogId = AyuGhostUtils.getDialogId(MessagesController.getInstance(currentAccount).getInputPeer(peer));

        var waiter = new DummyMessageWaiter(currentAccount);
        waiter.subscribe();

        var helper = SendMessagesHelper.getInstance(currentAccount);

        AndroidUtilities.runOnUIThread(() -> {
            helper.sendMessage(SendMessagesHelper.SendMessageParams.of(
                    message,
                    peer,
                    replyToMsg,
                    replyToTopMsg,
                    webPage,
                    searchLinks,
                    entities,
                    null,
                    null,
                    notify,
                    0,
                    0,
                    null,
                    false
            ));
        });

        waiter.trySetSendingId(dialogId);

        waiter.await();
    }

    public static void sendDocumentMessageSync(
            int currentAccount,
            TLRPC.TL_document document,
            String path,
            long peer,
            MessageObject replyToMsg,
            MessageObject replyToTopMsg,
            String caption,
            ArrayList<TLRPC.MessageEntity> entities,
            boolean notify,
            Long groupId,
            boolean isFinalInGroup
    ) {
        var dialogId = AyuGhostUtils.getDialogId(MessagesController.getInstance(currentAccount).getInputPeer(peer));

        var gid = groupId != null ? groupId : 0L;
        var waitToSend = gid == 0L || isFinalInGroup;
        DummyMessageWaiter sendWaiter = null;
        if (waitToSend) {
            sendWaiter = new DummyMessageWaiter(currentAccount);
            sendWaiter.subscribe();
        }

        DummyFileUploadWaiter uploadWaiter = null;
        if (gid == 0L) {
            uploadWaiter = new DummyFileUploadWaiter(currentAccount, path);
            uploadWaiter.subscribe();
        }

        var helper = SendMessagesHelper.getInstance(currentAccount);

        var params = createParams(gid, isFinalInGroup);

        AndroidUtilities.runOnUIThread(() -> {
            helper.sendMessage(SendMessagesHelper.SendMessageParams.of(
                    document,
                    null,
                    path,
                    peer,
                    replyToMsg,
                    replyToTopMsg,
                    caption,
                    entities,
                    null,
                    params,
                    notify,
                    0,
                    0,
                    0,
                    null,
                    null,
                    false
            ));
        });

        if (sendWaiter != null) {
            sendWaiter.trySetSendingId(dialogId);
        }

        if (uploadWaiter != null) {
            uploadWaiter.await();
        }

        if (sendWaiter != null) {
            sendWaiter.await();
        }
    }

    public static void sendPhotoMessageSync(
            int currentAccount,
            TLRPC.TL_photo photo,
            String path,
            long peer,
            MessageObject replyToMsg,
            MessageObject replyToTopMsg,
            String caption,
            ArrayList<TLRPC.MessageEntity> entities,
            boolean notify,
            Long groupId,
            boolean isFinalInGroup
    ) {
        // why? because.
        var bigPhoto = photo != null ? FileLoader.getClosestPhotoSizeWithSize(photo.sizes, AndroidUtilities.getPhotoSize()) : null;
        String filename = (bigPhoto != null && bigPhoto.location != null)
                ? FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE) + "/" + bigPhoto.location.volume_id + "_" + bigPhoto.location.local_id + ".jpg"
                : null;

        var dialogId = AyuGhostUtils.getDialogId(MessagesController.getInstance(currentAccount).getInputPeer(peer));

        var gid = groupId != null ? groupId : 0L;
        var waitToSend = gid == 0L || isFinalInGroup;
        DummyMessageWaiter sendWaiter = null;
        if (waitToSend) {
            sendWaiter = new DummyMessageWaiter(currentAccount);
            sendWaiter.subscribe();
        }

        DummyFileUploadWaiter uploadWaiter = null;
        if (gid == 0L && filename != null) {
            uploadWaiter = new DummyFileUploadWaiter(currentAccount, filename);
            uploadWaiter.subscribe();
        }

        var helper = SendMessagesHelper.getInstance(currentAccount);

        var params = createParams(gid, isFinalInGroup);

        AndroidUtilities.runOnUIThread(() -> {
            helper.sendMessage(SendMessagesHelper.SendMessageParams.of(
                    photo,
                    path,
                    peer,
                    replyToMsg,
                    replyToTopMsg,
                    caption,
                    entities,
                    null,
                    params,
                    notify,
                    0,
                    0,
                    0,
                    null,
                    false,
                    false
            ));
        });

        if (sendWaiter != null) {
            sendWaiter.trySetSendingId(dialogId);
        }

        if (uploadWaiter != null) {
            uploadWaiter.await();
        }

        if (sendWaiter != null) {
            sendWaiter.await();
        }
    }

    public static void forwardMessagesSync(
            int currentAccount,
            ArrayList<MessageObject> messages,
            final long peer,
            boolean forwardFromMyName,
            boolean hideCaption,
            boolean notify,
            int scheduleDate,
            MessageObject replyToTopMsg
    ) {
        var dialogId = AyuGhostUtils.getDialogId(MessagesController.getInstance(currentAccount).getInputPeer(peer));

        var waiter = new DummyMessageWaiter(currentAccount);
        waiter.subscribe();

        var helper = SendMessagesHelper.getInstance(currentAccount);

        AndroidUtilities.runOnUIThread(() -> {
            helper.sendMessage(messages, peer, forwardFromMyName, hideCaption, notify, scheduleDate, replyToTopMsg, -1, 0);
        });

        waiter.trySetSendingId(dialogId);

        waiter.await();
    }

    private static HashMap<String, String> createParams(long groupId, boolean isFinalInGroup) {
        if (groupId == 0) {
            return null;
        }

        var params = new HashMap<String, String>();

        params.put("groupId", String.valueOf(groupId));

        if (isFinalInGroup) {
            params.put("final", "1");
        }

        return params;
    }
}
