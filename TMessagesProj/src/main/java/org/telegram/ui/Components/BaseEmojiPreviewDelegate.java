package org.telegram.ui.Components;

import android.content.Context;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ContentPreviewViewer;

public abstract class BaseEmojiPreviewDelegate implements ContentPreviewViewer.ContentPreviewViewerDelegate {

    protected abstract Context getPreviewContext();

    protected abstract int getPreviewAccount();

    protected abstract Theme.ResourcesProvider getPreviewResourcesProvider();

    protected abstract BaseFragment getPreviewFragment();

    protected abstract void showEmojiStatusChanged(TLRPC.Document document, Runnable undoAction);

    protected BulletinFactory getCopyBulletinFactory() {
        return null;
    }

    protected void customizeRemoveStatusLayout(Bulletin.SimpleLayout layout) {
    }

    protected boolean canSendEmojiFromChat(BaseFragment fragment) {
        return fragment instanceof ChatActivity && ((ChatActivity) fragment).canSendMessage() && (UserConfig.getInstance(UserConfig.selectedAccount).isPremium() || ((ChatActivity) fragment).getCurrentUser() != null && UserObject.isUserSelf(((ChatActivity) fragment).getCurrentUser()));
    }

    protected Bulletin.SimpleLayout createRemoveStatusLayout(Runnable undoAction) {
        final Bulletin.SimpleLayout layout = new Bulletin.SimpleLayout(getPreviewContext(), getPreviewResourcesProvider());
        layout.textView.setText(LocaleController.getString("RemoveStatusInfo", R.string.RemoveStatusInfo));
        layout.imageView.setImageResource(R.drawable.msg_settings_premium);
        customizeRemoveStatusLayout(layout);
        Bulletin.UndoButton undoButton = new Bulletin.UndoButton(getPreviewContext(), true, getPreviewResourcesProvider());
        undoButton.setUndoAction(undoAction);
        layout.setButton(undoButton);
        return layout;
    }

    protected Bulletin createEmojiStatusBulletin(BulletinFactory factory, TLRPC.Document document, Runnable undoAction) {
        return factory.createEmojiBulletin(document, LocaleController.getString("SetAsEmojiStatusInfo", R.string.SetAsEmojiStatusInfo), LocaleController.getString("Undo", R.string.Undo), undoAction);
    }

    @Override
    public boolean needSend(int contentType) {
        return canSendEmojiFromChat(getPreviewFragment());
    }

    @Override
    public boolean needCopy() {
        return UserConfig.getInstance(UserConfig.selectedAccount).isPremium();
    }

    @Override
    public void copyEmoji(TLRPC.Document document) {
        Spannable spannable = SpannableStringBuilder.valueOf(MessageObject.findAnimatedEmojiEmoticon(document));
        spannable.setSpan(new AnimatedEmojiSpan(document, null), 0, spannable.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (AndroidUtilities.addToClipboard(spannable)) {
            BulletinFactory factory = getCopyBulletinFactory();
            if (factory != null) {
                factory.createCopyBulletin(LocaleController.getString("EmojiCopied", R.string.EmojiCopied)).show();
            }
        }
    }

    @Override
    public Boolean canSetAsStatus(TLRPC.Document document) {
        if (!UserConfig.getInstance(UserConfig.selectedAccount).isPremium()) {
            return null;
        }
        TLRPC.User user = UserConfig.getInstance(UserConfig.selectedAccount).getCurrentUser();
        if (user == null) {
            return null;
        }
        Long emojiStatusId = UserObject.getEmojiStatusDocumentId(user);
        return document != null && (emojiStatusId == null || emojiStatusId != document.id);
    }

    @Override
    public void setAsEmojiStatus(TLRPC.Document document, Integer until) {
        TLRPC.EmojiStatus status;
        if (document == null) {
            status = new TLRPC.TL_emojiStatusEmpty();
        } else if (until != null) {
            status = new TLRPC.TL_emojiStatusUntil();
            ((TLRPC.TL_emojiStatusUntil) status).document_id = document.id;
            ((TLRPC.TL_emojiStatusUntil) status).until = until;
        } else {
            status = new TLRPC.TL_emojiStatus();
            ((TLRPC.TL_emojiStatus) status).document_id = document.id;
        }
        TLRPC.User user = UserConfig.getInstance(UserConfig.selectedAccount).getCurrentUser();
        final TLRPC.EmojiStatus previousEmojiStatus = user == null ? new TLRPC.TL_emojiStatusEmpty() : user.emoji_status;
        MessagesController.getInstance(getPreviewAccount()).updateEmojiStatus(status);

        Runnable undoAction = () -> MessagesController.getInstance(getPreviewAccount()).updateEmojiStatus(previousEmojiStatus);
        showEmojiStatusChanged(document, undoAction);
    }

    @Override
    public boolean canSchedule() {
        return false;
    }

    @Override
    public boolean isInScheduleMode() {
        BaseFragment fragment = getPreviewFragment();
        return fragment instanceof ChatActivity && ((ChatActivity) fragment).isInScheduleMode();
    }

    @Override
    public void openSet(TLRPC.InputStickerSet set, boolean clearsInputField) {
    }

    @Override
    public long getDialogId() {
        return 0;
    }
}
