package org.telegram.ui.Components;

import android.util.LongSparseArray;

import org.telegram.messenger.MediaDataController;
import org.telegram.tgnet.TLRPC;

public class StickerSetInstallHelper {

    public static int preparePrimary(TLRPC.StickerSetCovered[] primaryInstallingStickerSets, TLRPC.StickerSetCovered pack, int currentAccount) {
        for (int i = 0; i < primaryInstallingStickerSets.length; i++) {
            if (primaryInstallingStickerSets[i] != null) {
                final TLRPC.TL_messages_stickerSet s = MediaDataController.getInstance(currentAccount).getStickerSetById(primaryInstallingStickerSets[i].set.id);
                if (s != null && !s.set.archived) {
                    primaryInstallingStickerSets[i] = null;
                    break;
                }
                if (primaryInstallingStickerSets[i].set.id == pack.set.id) {
                    return -1;
                }
            }
        }
        boolean primary = false;
        for (int i = 0; i < primaryInstallingStickerSets.length; i++) {
            if (primaryInstallingStickerSets[i] == null) {
                primaryInstallingStickerSets[i] = pack;
                primary = true;
                break;
            }
        }
        return primary ? 1 : 0;
    }

    public static boolean isForceInstalled(TLRPC.StickerSetCovered[] primaryInstallingStickerSets, long setId, int currentAccount) {
        boolean forceInstalled = false;
        for (int i = 0; i < primaryInstallingStickerSets.length; i++) {
            if (primaryInstallingStickerSets[i] != null) {
                final TLRPC.TL_messages_stickerSet s = MediaDataController.getInstance(currentAccount).getStickerSetById(primaryInstallingStickerSets[i].set.id);
                if (s != null && !s.set.archived) {
                    primaryInstallingStickerSets[i] = null;
                    continue;
                }
                if (primaryInstallingStickerSets[i].set.id == setId) {
                    forceInstalled = true;
                    break;
                }
            }
        }
        return forceInstalled;
    }
}
