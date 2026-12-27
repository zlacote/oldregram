package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

public class BottomSheetButtonCell extends FrameLayout {

    protected View background;
    protected TextView textView;
    private TextView secondTextView;
    protected boolean hasBackground;
    private Theme.ResourcesProvider resourcesProvider;
    private AnimationListener animationListener;

    public interface AnimationListener {
        void onAnimationStateChanged(boolean inProgress);
    }

    public BottomSheetButtonCell(Context context) {
        this(context, null, false);
    }

    public BottomSheetButtonCell(Context context, Theme.ResourcesProvider resourcesProvider) {
        this(context, resourcesProvider, true);
    }

    private BottomSheetButtonCell(Context context, Theme.ResourcesProvider resourcesProvider, boolean simpleSelector) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        hasBackground = true;

        background = new View(context);
        if (simpleSelector) {
            background.setBackground(Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(4), getThemedColor(Theme.key_featuredStickers_addButton), getThemedColor(Theme.key_featuredStickers_addButtonPressed)));
        } else {
            background.setBackground(Theme.AdaptiveRipple.filledRectByKey(Theme.key_featuredStickers_addButton, 4));
        }
        addView(background, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, 0, 16, 16, 16, 16));

        textView = createTextView(context);
        textView.setTextColor(getThemedColor(Theme.key_featuredStickers_buttonText));
        textView.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        addView(textView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
    }

    protected BottomSheetButtonCell(Context context, boolean withoutBackground, boolean withTextMargins, boolean disableFocusable, boolean noImportantAccessibility, AnimationListener animationListener) {
        super(context);
        this.animationListener = animationListener;
        hasBackground = !withoutBackground;
        setBackground(null);

        background = new View(context);
        if (hasBackground) {
            background.setBackground(Theme.AdaptiveRipple.filledRectByKey(Theme.key_featuredStickers_addButton, 4));
        }
        addView(background, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, 0, 16, withoutBackground ? 0 : 16, 16, 16));

        for (int a = 0; a < 2; a++) {
            TextView view = createTextView(context);
            if (disableFocusable) {
                view.setFocusable(false);
            }
            if (hasBackground) {
                view.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
                view.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
            } else {
                view.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
            }
            if (noImportantAccessibility) {
                view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            }
            view.setPadding(0, 0, 0, hasBackground ? 0 : AndroidUtilities.dp(13));
            if (withTextMargins) {
                addView(view, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER, 24, 0, 24, 0));
            } else {
                addView(view, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
            }
            if (a == 0) {
                textView = view;
            } else {
                view.setAlpha(0.0f);
                secondTextView = view;
            }
        }
    }

    private TextView createTextView(Context context) {
        TextView view = new TextView(context);
        view.setLines(1);
        view.setSingleLine(true);
        view.setGravity(Gravity.CENTER_HORIZONTAL);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setGravity(Gravity.CENTER);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        return view;
    }

    protected int getThemedColor(int key) {
        return Theme.getColor(key, resourcesProvider);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(hasBackground ? 80 : 50), MeasureSpec.EXACTLY));
    }

    public void setText(CharSequence text) {
        setText(text, false);
    }

    public void setText(CharSequence text, boolean animated) {
        if (!animated || secondTextView == null) {
            textView.setText(text);
            return;
        }
        secondTextView.setText(text);
        if (animationListener != null) {
            animationListener.onAnimationStateChanged(true);
        }
        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.setDuration(180);
        animatorSet.setInterpolator(CubicBezierInterpolator.EASE_OUT);
        animatorSet.playTogether(
                ObjectAnimator.ofFloat(textView, View.ALPHA, 1.0f, 0.0f),
                ObjectAnimator.ofFloat(textView, View.TRANSLATION_Y, 0, -AndroidUtilities.dp(10)),
                ObjectAnimator.ofFloat(secondTextView, View.ALPHA, 0.0f, 1.0f),
                ObjectAnimator.ofFloat(secondTextView, View.TRANSLATION_Y, AndroidUtilities.dp(10), 0)
        );
        animatorSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animationListener != null) {
                    animationListener.onAnimationStateChanged(false);
                }
                TextView temp = textView;
                textView = secondTextView;
                secondTextView = temp;
            }
        });
        animatorSet.start();
    }
}
