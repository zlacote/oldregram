package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;

public class DoubleTapReactionCell extends FrameLayout {

    public final AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable imageDrawable;
    private final int account;

    private int getAccount() {
        return account;
    }

    public DoubleTapReactionCell(Context context, int account, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.account = account;

        setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, resourcesProvider));

        TextView textView = new TextView(context);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        textView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
        textView.setText(LocaleController.getString("DoubleTapSetting", R.string.DoubleTapSetting));
        addView(textView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL | Gravity.FILL_HORIZONTAL, 20, 0, 48, 0));

        imageDrawable = new AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable(this, AndroidUtilities.dp(24));
    }

    public void update(boolean animated) {
        String reactionString = MediaDataController.getInstance(getAccount()).getDoubleTapReaction();
        if (reactionString != null && reactionString.startsWith("animated_")) {
            try {
                long documentId = Long.parseLong(reactionString.substring(9));
                imageDrawable.set(documentId, animated);
                return;
            } catch (Exception ignore) {
            }
        }
        TLRPC.TL_availableReaction reaction = MediaDataController.getInstance(getAccount()).getReactionsMap().get(reactionString);
        if (reaction != null) {
            imageDrawable.set(reaction.static_icon, animated);
        }
    }

    public void updateImageBounds() {
        imageDrawable.setBounds(
                getWidth() - imageDrawable.getIntrinsicWidth() - AndroidUtilities.dp(21),
                (getHeight() - imageDrawable.getIntrinsicHeight()) / 2,
                getWidth() - AndroidUtilities.dp(21),
                (getHeight() + imageDrawable.getIntrinsicHeight()) / 2
        );
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        updateImageBounds();
        imageDrawable.draw(canvas);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(50), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        imageDrawable.detach();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        imageDrawable.attach();
    }
}
