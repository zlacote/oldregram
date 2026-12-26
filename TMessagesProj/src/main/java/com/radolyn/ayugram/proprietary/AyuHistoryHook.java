/*
 * This is the source code of Regram.
 *
 * Clean-room compatibility implementation for a class that AyuGram4A's public
 * tree references from its private "proprietary" submodule.
 *
 * TODO: implement loading of saved/deleted messages into chat history.
 */

package com.radolyn.ayugram.proprietary;

import android.util.Pair;
import android.util.SparseArray;
import org.telegram.messenger.MessageObject;

import java.util.ArrayList;

public final class AyuHistoryHook {
    private AyuHistoryHook() {
    }

    public static Pair<Integer, Integer> getMinAndMaxIds(ArrayList<MessageObject> messArr) {
        // Returning (0, 0) makes the non-secret-chat hook a no-op.
        return new Pair<>(0, 0);
    }

    public static void doHook(
            int currentAccount,
            ArrayList<MessageObject> messArr,
            SparseArray<MessageObject>[] messagesDict,
            int startId,
            int endId,
            long dialogId,
            int limit,
            int topicId,
            boolean isSecretChat
    ) {
        // Stub: no-op.
    }
}
