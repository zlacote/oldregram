package org.telegram.ui.Components;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;

public abstract class BaseEmojiInputView extends FrameLayout implements NotificationCenter.NotificationCenterDelegate,
        SizeNotifierFrameLayout.SizeNotifierFrameLayoutDelegate,
        SizeNotifierFrameLayoutPhoto.SizeNotifierFrameLayoutPhotoDelegate {

    protected EditTextCaption editText;
    protected ImageView emojiButton;
    protected ReplaceableIconDrawable emojiIconDrawable;
    protected EmojiView emojiView;
    protected FrameLayout sizeNotifierLayout;

    protected final Theme.ResourcesProvider resourcesProvider;

    protected int keyboardHeight;
    protected int keyboardHeightLand;
    protected boolean keyboardVisible;
    protected int emojiPadding;
    protected int lastSizeChangeValue1;
    protected boolean lastSizeChangeValue2;
    protected boolean innerTextChange;

    protected BaseEmojiInputView(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
    }

    protected int getThemedColor(int key) {
        return Theme.getColor(key, resourcesProvider);
    }

    protected void attachSizeNotifierDelegate() {
        if (sizeNotifierLayout instanceof SizeNotifierFrameLayout) {
            ((SizeNotifierFrameLayout) sizeNotifierLayout).setDelegate(this);
        } else if (sizeNotifierLayout instanceof SizeNotifierFrameLayoutPhoto) {
            ((SizeNotifierFrameLayoutPhoto) sizeNotifierLayout).setDelegate(this);
        }
    }

    protected void detachSizeNotifierDelegate() {
        if (sizeNotifierLayout instanceof SizeNotifierFrameLayout) {
            ((SizeNotifierFrameLayout) sizeNotifierLayout).setDelegate(null);
        } else if (sizeNotifierLayout instanceof SizeNotifierFrameLayoutPhoto) {
            ((SizeNotifierFrameLayoutPhoto) sizeNotifierLayout).setDelegate(null);
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.emojiLoaded) {
            if (emojiView != null) {
                emojiView.invalidateViews();
            }
            onEmojiLoaded();
        }
    }

    protected void onEmojiLoaded() {

    }

    public void onDestroy() {
        onDestroyBeforeCleanup();
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.emojiLoaded);
        if (emojiView != null) {
            onDestroyEmojiView(emojiView);
        }
        if (sizeNotifierLayout != null) {
            detachSizeNotifierDelegate();
        }
    }

    protected void onDestroyBeforeCleanup() {

    }

    protected void onDestroyEmojiView(EmojiView view) {

    }

    public void updateColors() {
        updateOwnColors();
        if (emojiView != null) {
            emojiView.updateColors();
        }
    }

    protected abstract void updateOwnColors();

    protected void onWindowSizeChanged() {
        int size = sizeNotifierLayout.getHeight();
        if (!keyboardVisible) {
            size -= emojiPadding;
        }
        dispatchWindowSizeChanged(size);
    }

    protected abstract void dispatchWindowSizeChanged(int size);

    public abstract boolean isPopupShowing();

    public boolean isPopupView(View view) {
        return view == emojiView;
    }

    public int getEmojiPadding() {
        return emojiPadding;
    }

    @Override
    public void onSizeChanged(int height, boolean isWidthGreater) {
        if (height > AndroidUtilities.dp(50) && keyboardVisible && !AndroidUtilities.isInMultiwindow && canTrackKeyboardHeight()) {
            if (isWidthGreater) {
                keyboardHeightLand = height;
                MessagesController.getGlobalEmojiSettings().edit().putInt("kbd_height_land3", keyboardHeightLand).apply();
            } else {
                keyboardHeight = height;
                MessagesController.getGlobalEmojiSettings().edit().putInt("kbd_height", keyboardHeight).apply();
            }
        }

        if (isPopupShowing()) {
            int newHeight = isWidthGreater ? keyboardHeightLand : keyboardHeight;

            FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) emojiView.getLayoutParams();
            if (layoutParams.width != AndroidUtilities.displaySize.x || layoutParams.height != newHeight) {
                layoutParams.width = AndroidUtilities.displaySize.x;
                layoutParams.height = newHeight;
                emojiView.setLayoutParams(layoutParams);
                if (sizeNotifierLayout != null) {
                    emojiPadding = layoutParams.height;
                    sizeNotifierLayout.requestLayout();
                    onWindowSizeChanged();
                }
            }
        }

        if (lastSizeChangeValue1 == height && lastSizeChangeValue2 == isWidthGreater) {
            onWindowSizeChanged();
            return;
        }
        lastSizeChangeValue1 = height;
        lastSizeChangeValue2 = isWidthGreater;

        boolean oldValue = keyboardVisible;
        keyboardVisible = computeKeyboardVisible(height);
        if (keyboardVisible && isPopupShowing()) {
            hidePopupForKeyboard();
        }
        if (emojiPadding != 0 && !keyboardVisible && keyboardVisible != oldValue && !isPopupShowing()) {
            emojiPadding = 0;
            sizeNotifierLayout.requestLayout();
        }
        onKeyboardVisibilityUpdated();
        onWindowSizeChanged();
    }

    protected abstract boolean canTrackKeyboardHeight();

    protected boolean computeKeyboardVisible(int height) {
        return height > 0;
    }

    protected abstract void hidePopupForKeyboard();

    protected void onKeyboardVisibilityUpdated() {

    }

    protected void createEmojiView() {
        if (emojiView != null && emojiView.currentAccount != UserConfig.selectedAccount) {
            sizeNotifierLayout.removeView(emojiView);
            emojiView = null;
        }
        if (emojiView != null) {
            return;
        }
        emojiView = createEmojiViewInstance();
        emojiView.setDelegate(new EmojiView.EmojiViewDelegate() {
            @Override
            public boolean onBackspace() {
                if (editText.length() == 0) {
                    return false;
                }
                editText.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
                return true;
            }

            @Override
            public void onAnimatedEmojiUnlockClick() {
                onAnimatedEmojiUnlockClickInternal();
            }

            @Override
            public void onEmojiSelected(String symbol) {
                insertEmoji(symbol);
            }

            @Override
            public void onCustomEmojiSelected(long documentId, TLRPC.Document document, String emoticon, boolean isRecent) {
                insertCustomEmoji(documentId, document, emoticon, isRecent);
            }

            @Override
            public void onClearEmojiRecent() {
                onClearEmojiRecentInternal();
            }
        });
        sizeNotifierLayout.addView(emojiView);
    }

    protected abstract EmojiView createEmojiViewInstance();

    protected abstract void onAnimatedEmojiUnlockClickInternal();

    protected void onClearEmojiRecentInternal() {

    }

    protected void insertEmoji(String symbol) {
        int i = editText.getSelectionEnd();
        if (i < 0) {
            i = 0;
        }
        try {
            innerTextChange = true;
            CharSequence localCharSequence = Emoji.replaceEmoji(symbol, editText.getPaint().getFontMetricsInt(), AndroidUtilities.dp(20), false);
            editText.setText(editText.getText().insert(i, localCharSequence));
            int j = i + localCharSequence.length();
            editText.setSelection(j, j);
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            innerTextChange = false;
        }
    }

    protected void insertCustomEmoji(long documentId, TLRPC.Document document, String emoticon, boolean isRecent) {
        int i = editText.getSelectionEnd();
        if (i < 0) {
            i = 0;
        }
        try {
            innerTextChange = true;
            SpannableString spannable = new SpannableString(emoticon);
            AnimatedEmojiSpan span;
            if (document != null) {
                span = new AnimatedEmojiSpan(document, editText.getPaint().getFontMetricsInt());
            } else {
                span = new AnimatedEmojiSpan(documentId, editText.getPaint().getFontMetricsInt());
            }
            if (markEmojiKeyboardSpan(isRecent)) {
                span.fromEmojiKeyboard = true;
            }
            spannable.setSpan(span, 0, spannable.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            editText.setText(editText.getText().insert(i, spannable));
            int j = i + spannable.length();
            editText.setSelection(j, j);
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            innerTextChange = false;
        }
    }

    protected boolean markEmojiKeyboardSpan(boolean isRecent) {
        return false;
    }

    protected boolean useTabletKeyboardSizes() {
        return false;
    }

    protected int ensureEmojiKeyboardHeight() {
        if (keyboardHeight <= 0) {
            if (useTabletKeyboardSizes()) {
                keyboardHeight = AndroidUtilities.dp(150);
            } else {
                keyboardHeight = MessagesController.getGlobalEmojiSettings().getInt("kbd_height", AndroidUtilities.dp(200));
            }
        }
        if (keyboardHeightLand <= 0) {
            if (useTabletKeyboardSizes()) {
                keyboardHeightLand = AndroidUtilities.dp(150);
            } else {
                keyboardHeightLand = MessagesController.getGlobalEmojiSettings().getInt("kbd_height_land3", AndroidUtilities.dp(200));
            }
        }
        return AndroidUtilities.displaySize.x > AndroidUtilities.displaySize.y ? keyboardHeightLand : keyboardHeight;
    }

    protected int getEmojiButtonIcon() {
        return R.drawable.input_smile;
    }

    protected void setEmojiIcon(boolean keyboard) {
        emojiIconDrawable.setIcon(keyboard ? R.drawable.input_keyboard : getEmojiButtonIcon(), true);
    }

    protected void applyEmojiOpenPadding(int currentHeight) {
        if (sizeNotifierLayout != null) {
            emojiPadding = currentHeight;
            sizeNotifierLayout.requestLayout();
            setEmojiIcon(true);
            onWindowSizeChanged();
        }
    }
}
