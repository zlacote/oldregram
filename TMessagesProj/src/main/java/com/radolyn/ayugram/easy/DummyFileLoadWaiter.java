/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2023
 */

package com.radolyn.ayugram.easy;

import android.text.TextUtils;
import android.util.Log;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;

import java.io.File;
import java.util.ArrayList;

public class DummyFileLoadWaiter extends EasyWaiter {

    private final ArrayList<MessageObject> messages;

    public DummyFileLoadWaiter(int currentAccount, ArrayList<MessageObject> messages) {
        super(currentAccount);
        this.messages = messages != null ? new ArrayList<>(messages) : new ArrayList<>();

        notifications.add(NotificationCenter.fileLoaded);
        notifications.add(NotificationCenter.fileLoadFailed);
    }

    private static boolean matchesFilename(String target, String name) {
        return !TextUtils.isEmpty(target) && (target.equals(name) || target.contains(name) || name.contains(target));
    }

    private void process(String name) {
        if (TextUtils.isEmpty(name)) {
            return;
        }

        boolean done = false;
        synchronized (messages) {
            for (int i = 0; i < messages.size(); i++) {
                var message = messages.get(i);
                var res = false;

                var doc = message.getDocument();
                if (doc != null) {
                    var docName = message.getDocumentName();
                    var docFilename = FileLoader.getAttachFileName(doc);
                    res = (!TextUtils.isEmpty(docName) && docName.equals(name)) || matchesFilename(docFilename, name);
                } else {
                    var photo = MessageObject.getPhoto(message.messageOwner);
                    if (photo != null && photo.sizes != null) {
                        var photoSize = FileLoader.getClosestPhotoSizeWithSize(photo.sizes, AndroidUtilities.getPhotoSize());
                        if (photoSize != null) {
                            var photoFilename = FileLoader.getAttachFileName(photoSize);
                            res = matchesFilename(photoFilename, name);
                        }
                    }
                }

                if (res) {
                    messages.remove(i);
                    break;
                }
            }

            done = messages.isEmpty();
        }

        if (done) {
            unsubscribe();
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.fileLoaded) {
            var name = (String) args[0];
            var path = (File) args[1];

            Log.w("Regram", "loaded: " + path + " " + name);

            process(name);
        } else if (id == NotificationCenter.fileLoadFailed) {
            var name = (String) args[0];

            Log.w("Regram", "failed: " + name);

            process(name);
        }
    }
}
