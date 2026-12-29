/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2023
 */

package com.radolyn.ayugram.easy;

import androidx.media3.common.util.Log;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationCenter;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

// music for real coders
// https://music.youtube.com/watch?v=Cw_tD7MXeEI
// https://music.youtube.com/watch?v=uLxUmn3qOjA
public abstract class EasyWaiter implements NotificationCenter.NotificationCenterDelegate {

    protected final ArrayList<Integer> notifications;
    protected final CountDownLatch latch;
    protected final int currentAccount;
    private final AtomicBoolean unsubscribed = new AtomicBoolean(false);

    public EasyWaiter(int currentAccount) {
        this.currentAccount = currentAccount;
        this.notifications = new ArrayList<>();

        latch = new CountDownLatch(1);
    }

    private void updateObservers(boolean add) {
        Runnable action = () -> {
            NotificationCenter center = NotificationCenter.getInstance(currentAccount);
            for (var notification : notifications) {
                if (add) {
                    center.addObserver(this, notification);
                } else {
                    center.removeObserver(this, notification);
                }
            }
        };

        if (Thread.currentThread() != ApplicationLoader.applicationHandler.getLooper().getThread()) {
            var syncLatch = new CountDownLatch(1);

            AndroidUtilities.runOnUIThread(() -> {
                try {
                    action.run();
                } finally {
                    syncLatch.countDown();
                }
            });

            try {
                syncLatch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Log.w("AyuGran", "wtf", e);
            }
        } else {
            action.run();
        }
    }

    public void subscribe() {
        if (notifications.isEmpty()) {
            Log.e("Regram", "saving some hours of debugging just for you <3");
            throw new IllegalStateException("NO NOTIFICATIONS SPECIFIED");
        }

        unsubscribed.set(false);
        updateObservers(true);
    }

    protected void unsubscribe() {
        if (unsubscribed.compareAndSet(false, true)) {
            updateObservers(false);
        }

        latch.countDown();
    }

    public void await() {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Log.w("AyuGran", "wtf", e);
        }
    }
}
