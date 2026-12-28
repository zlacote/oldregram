/*
 * This is the source code of Regram.
 *
 * Clean-room compatibility implementation for a class that AyuGram4A's public
 * tree references from its private "proprietary" submodule.
 *
 * TODO: implement real message mapping (see AyuMessageBase, AyuSavePreferences).
 */

package com.radolyn.ayugram.proprietary;

import com.radolyn.ayugram.database.entities.AyuMessageBase;
import com.radolyn.ayugram.database.entities.EditedMessage;
import com.radolyn.ayugram.messages.AyuSavePreferences;
import org.telegram.tgnet.TLRPC;

public final class AyuMessageUtils {
    private AyuMessageUtils() {
    }

    public static void map(AyuSavePreferences prefs, AyuMessageBase target) {
        // Stub: mapping from AyuSavePreferences to a database entity.
    }

    public static void mapMedia(AyuSavePreferences prefs, AyuMessageBase target, boolean copyMedia) {
        // Stub: mapping and copying of message media.
    }

    public static void map(EditedMessage editedMessage, TLRPC.Message msg, int currentAccount) {
        // Stub: restoring a TL message from a stored edit revision.
    }

    public static void mapMedia(EditedMessage editedMessage, TLRPC.Message msg) {
        // Stub: restoring media of a stored edit revision.
    }
}
