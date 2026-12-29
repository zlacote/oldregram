/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2023
 */

package com.radolyn.ayugram.easy;

import android.util.Log;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SendMessagesHelper;

import java.util.ArrayList;

public class DummyMessageWaiter extends EasyWaiter {
    private final Object lock = new Object();
    private final ArrayList<Integer> alreadySent;
    private int sendingId;

    public DummyMessageWaiter(int currentAccount) {
        super(currentAccount);

        alreadySent = new ArrayList<>();

        notifications.add(NotificationCenter.messageReceivedByServer);
        notifications.add(NotificationCenter.messageSendError);
        notifications.add(NotificationCenter.messageReceivedByAck);
    }

    public void trySetSendingId(long dialogId) {
        var helper = SendMessagesHelper.getInstance(currentAccount);

        var time = System.currentTimeMillis();

        int sendingId = 0;
        while (sendingId >= 0) {
            try {
                sendingId = helper.getSendingMessageId(dialogId);
            } catch (Exception e) {
                // Ignore ClassCastException from SendMessagesHelper:
                // java.lang.ClassCastException: java.lang.Object cannot be cast to org.telegram.tgnet.TLRPC$Message
            }

            if (sendingId < 0) {
                break;
            }

            if (System.currentTimeMillis() - time > 3500) {
                Log.w("Regram", "Failed to get sending message id, possibly sent already");

                unsubscribe();
                return;
            }

            try {
                Thread.sleep(25);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                unsubscribe();
                return;
            }
        }

        Log.w("Regram", "Sending message id: " + sendingId);

        if (sendingId != 0) {
            setSendingId(sendingId);
        }
    }

    private void setSendingId(int sendingId) {
        boolean shouldUnsubscribe;
        synchronized (lock) {
            this.sendingId = sendingId;
            shouldUnsubscribe = alreadySent.contains(sendingId);
        }

        if (shouldUnsubscribe) {
            unsubscribe();
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.messageReceivedByAck || id == NotificationCenter.messageReceivedByServer || id == NotificationCenter.messageSendError) {
            var msgId = (Integer) args[0];

            boolean shouldUnsubscribe = false;
            synchronized (lock) {
                if (sendingId == 0) {
                    alreadySent.add(msgId);
                } else if (msgId != null && msgId == sendingId) {
                    shouldUnsubscribe = true;
                }
            }

            if (shouldUnsubscribe) {
                unsubscribe();
            }
        }
    }
}
