package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.Premium.PremiumButtonView;

/**
 * Shared "Add/Added/Unlock" button used for emoji packs in EmojiView and
 * SelectAnimatedEmojiDialog.
 */
public class EmojiPackButton extends FrameLayout {

    public int position;

    private final FrameLayout addButtonView;
    private final AnimatedTextView addButtonTextView;
    private final PremiumButtonView premiumButtonView;

    private final int paddingHorizontal;
    private final int paddingVertical;
    private String lastTitle;
    private ValueAnimator installFadeAway;
    private float lockT;
    private Boolean lockShow;
    private ValueAnimator lockAnimator;

    public EmojiPackButton(Context context, Theme.ResourcesProvider resourcesProvider, int paddingHorizontal, int paddingVertical) {
        super(context);
        this.paddingHorizontal = paddingHorizontal;
        this.paddingVertical = paddingVertical;

        addButtonTextView = new AnimatedTextView(getContext());
        addButtonTextView.setAnimationProperties(.3f, 0, 250, CubicBezierInterpolator.EASE_OUT_QUINT);
        addButtonTextView.setTextSize(AndroidUtilities.dp(14));
        addButtonTextView.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        addButtonTextView.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText, resourcesProvider));
        addButtonTextView.setGravity(Gravity.CENTER);

        addButtonView = new FrameLayout(getContext());
        addButtonView.setBackground(Theme.AdaptiveRipple.filledRect(Theme.getColor(Theme.key_featuredStickers_addButton, resourcesProvider), 8));
        addButtonView.addView(addButtonTextView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
        addView(addButtonView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        premiumButtonView = new PremiumButtonView(getContext(), false);
        premiumButtonView.setIcon(R.raw.unlock_icon);
        addView(premiumButtonView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
    }

    public void set(String title, boolean unlock, boolean installed, OnClickListener onClickListener) {
        lastTitle = title;
        if (unlock) {
            addButtonView.setVisibility(View.GONE);
            premiumButtonView.setVisibility(View.VISIBLE);
            premiumButtonView.setButton(LocaleController.formatString("UnlockPremiumEmojiPack", R.string.UnlockPremiumEmojiPack, title), onClickListener);
        } else {
            premiumButtonView.setVisibility(View.GONE);
            addButtonView.setVisibility(View.VISIBLE);
            addButtonView.setOnClickListener(onClickListener);
        }

        updateInstall(installed, false);
        updateLock(unlock, false);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setPadding(AndroidUtilities.dp(paddingHorizontal), AndroidUtilities.dp(paddingVertical), AndroidUtilities.dp(paddingHorizontal), AndroidUtilities.dp(paddingVertical));
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(44) + getPaddingTop() + getPaddingBottom(), MeasureSpec.EXACTLY));
    }

    public void updateInstall(boolean installed, boolean animated) {
        CharSequence text = installed ?
                LocaleController.getString("Added", R.string.Added) :
                LocaleController.formatString("AddStickersCount", R.string.AddStickersCount, lastTitle);
        addButtonTextView.setText(text, animated);
        if (installFadeAway != null) {
            installFadeAway.cancel();
            installFadeAway = null;
        }
        addButtonView.setEnabled(!installed);
        if (animated) {
            installFadeAway = ValueAnimator.ofFloat(addButtonView.getAlpha(), installed ? .6f : 1f);
            addButtonView.setAlpha(addButtonView.getAlpha());
            installFadeAway.addUpdateListener(anm -> {
                if (addButtonView != null) {
                    addButtonView.setAlpha((float) anm.getAnimatedValue());
                }
            });
            installFadeAway.setDuration(450);
            installFadeAway.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
            installFadeAway.start();
        } else {
            addButtonView.setAlpha(installed ? .6f : 1f);
        }
    }

    public void updateLock(boolean show, boolean animated) {
        if (lockAnimator != null) {
            lockAnimator.cancel();
            lockAnimator = null;
        }

        if (lockShow != null && lockShow == show) {
            return;
        }
        lockShow = show;

        if (animated) {
            premiumButtonView.setVisibility(View.VISIBLE);
            lockAnimator = ValueAnimator.ofFloat(lockT, show ? 1f : 0f);
            lockAnimator.addUpdateListener(anm -> {
                lockT = (float) anm.getAnimatedValue();
                if (addButtonView != null) {
                    addButtonView.setAlpha(1f - lockT);
                }
                if (premiumButtonView != null) {
                    premiumButtonView.setAlpha(lockT);
                }
            });
            lockAnimator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (!show) {
                        premiumButtonView.setVisibility(View.GONE);
                    }
                }
            });
            lockAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
            lockAnimator.setDuration(350);
            lockAnimator.start();
        } else {
            lockT = lockShow ? 1 : 0;
            addButtonView.setAlpha(1f - lockT);
            premiumButtonView.setAlpha(lockT);
            premiumButtonView.setScaleX(lockT);
            premiumButtonView.setScaleY(lockT);
            premiumButtonView.setVisibility(lockShow ? View.VISIBLE : View.GONE);
        }
    }
}
