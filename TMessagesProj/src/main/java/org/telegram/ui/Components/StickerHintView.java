package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.widget.LinearLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DocumentObject;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;

public class StickerHintView extends LinearLayout implements NotificationCenter.NotificationCenterDelegate {

    private final BackupImageView stickerView;
    private final int documentIndex;
    private final boolean useSvgThumb;
    private final LoadingStickerDrawable placeholder;

    private final int currentAccount = UserConfig.selectedAccount;

    private static final String stickerSetName = AndroidUtilities.STICKERS_PLACEHOLDER_PACK_NAME;

    public StickerHintView(Context context, int documentIndex, boolean useSvgThumb, String placeholderSvg) {
        super(context);
        this.documentIndex = documentIndex;
        this.useSvgThumb = useSvgThumb;

        setPadding(0, AndroidUtilities.dp(12), 0, AndroidUtilities.dp(12));
        setOrientation(LinearLayout.VERTICAL);

        stickerView = new BackupImageView(context);
        if (placeholderSvg != null) {
            placeholder = new LoadingStickerDrawable(stickerView, placeholderSvg, AndroidUtilities.dp(104), AndroidUtilities.dp(104));
            stickerView.setImageDrawable(placeholder);
        } else {
            placeholder = null;
        }
        addView(stickerView, LayoutHelper.createLinear(104, 104, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 2, 0, 0));
    }

    private void setSticker() {
        TLRPC.TL_messages_stickerSet set = MediaDataController.getInstance(currentAccount).getStickerSetByName(stickerSetName);
        if (set == null) {
            set = MediaDataController.getInstance(currentAccount).getStickerSetByEmojiOrName(stickerSetName);
        }
        if (set != null && set.documents.size() > documentIndex) {
            TLRPC.Document document = set.documents.get(documentIndex);
            ImageLocation imageLocation = ImageLocation.getForDocument(document);
            Drawable thumb = useSvgThumb ? DocumentObject.getSvgThumb(document, Theme.key_windowBackgroundGray, 1.0f) : placeholder;
            stickerView.setImage(imageLocation, "104_104", "tgs", thumb, set);
        } else {
            MediaDataController.getInstance(currentAccount).loadStickersByEmojiOrName(stickerSetName, false, set == null);
            if (placeholder != null) {
                stickerView.setImageDrawable(placeholder);
            }
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        setSticker();
        NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.diceStickersDidLoad);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.diceStickersDidLoad);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.diceStickersDidLoad) {
            String name = (String) args[0];
            if (stickerSetName.equals(name)) {
                setSticker();
            }
        }
    }
}
