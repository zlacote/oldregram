package org.telegram.ui.Components;

import android.content.Context;
import android.view.Gravity;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;

public class ExteraChatEditEmojiFrameLayout extends SizeNotifierFrameLayout {

    private final ActionBar actionBar;
    private final boolean checkPopupShowing;
    private EditTextEmoji editText;
    private boolean ignoreLayout;

    public ExteraChatEditEmojiFrameLayout(Context context, ActionBar actionBar, boolean checkPopupShowing) {
        super(context);
        this.actionBar = actionBar;
        this.checkPopupShowing = checkPopupShowing;
    }

    public void setEditText(EditTextEmoji editText) {
        this.editText = editText;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);

        setMeasuredDimension(widthSize, heightSize);
        heightSize -= getPaddingTop();

        measureChildWithMargins(actionBar, widthMeasureSpec, 0, heightMeasureSpec, 0);

        int keyboardSize = measureKeyboardHeight();
        if (editText != null && keyboardSize > AndroidUtilities.dp(20) && (!checkPopupShowing || !editText.isPopupShowing())) {
            ignoreLayout = true;
            editText.hideEmojiView();
            ignoreLayout = false;
        }

        int childCount = getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = getChildAt(i);
            if (child == null || child.getVisibility() == GONE || child == actionBar) {
                continue;
            }
            if (editText != null && editText.isPopupView(child)) {
                if (AndroidUtilities.isInMultiwindow || AndroidUtilities.isTablet()) {
                    if (AndroidUtilities.isTablet()) {
                        child.measure(MeasureSpec.makeMeasureSpec(widthSize, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(Math.min(AndroidUtilities.dp(AndroidUtilities.isTablet() ? 200 : 320), heightSize - AndroidUtilities.statusBarHeight + getPaddingTop()), MeasureSpec.EXACTLY));
                    } else {
                        child.measure(MeasureSpec.makeMeasureSpec(widthSize, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(heightSize - AndroidUtilities.statusBarHeight + getPaddingTop(), MeasureSpec.EXACTLY));
                    }
                } else {
                    child.measure(MeasureSpec.makeMeasureSpec(widthSize, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(child.getLayoutParams().height, MeasureSpec.EXACTLY));
                }
            } else {
                measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0);
            }
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        final int count = getChildCount();

        int keyboardSize = measureKeyboardHeight();
        int paddingBottom = keyboardSize <= AndroidUtilities.dp(20) && !AndroidUtilities.isInMultiwindow && !AndroidUtilities.isTablet() && editText != null ? editText.getEmojiPadding() : 0;
        setBottomClip(paddingBottom);

        for (int i = 0; i < count; i++) {
            final View child = getChildAt(i);
            if (child.getVisibility() == GONE) {
                continue;
            }
            final LayoutParams lp = (LayoutParams) child.getLayoutParams();

            final int width = child.getMeasuredWidth();
            final int height = child.getMeasuredHeight();

            int childLeft;
            int childTop;

            int gravity = lp.gravity;
            if (gravity == -1) {
                gravity = Gravity.TOP | Gravity.LEFT;
            }

            final int absoluteGravity = gravity & Gravity.HORIZONTAL_GRAVITY_MASK;
            final int verticalGravity = gravity & Gravity.VERTICAL_GRAVITY_MASK;

            switch (absoluteGravity & Gravity.HORIZONTAL_GRAVITY_MASK) {
                case Gravity.CENTER_HORIZONTAL:
                    childLeft = (r - l - width) / 2 + lp.leftMargin - lp.rightMargin;
                    break;
                case Gravity.RIGHT:
                    childLeft = r - width - lp.rightMargin;
                    break;
                case Gravity.LEFT:
                default:
                    childLeft = lp.leftMargin;
            }

            switch (verticalGravity) {
                case Gravity.TOP:
                    childTop = lp.topMargin + getPaddingTop();
                    break;
                case Gravity.CENTER_VERTICAL:
                    childTop = ((b - paddingBottom) - t - height) / 2 + lp.topMargin - lp.bottomMargin;
                    break;
                case Gravity.BOTTOM:
                    childTop = ((b - paddingBottom) - t) - height - lp.bottomMargin;
                    break;
                default:
                    childTop = lp.topMargin;
            }

            if (editText != null && editText.isPopupView(child)) {
                if (AndroidUtilities.isTablet()) {
                    childTop = getMeasuredHeight() - child.getMeasuredHeight();
                } else {
                    childTop = getMeasuredHeight() + keyboardSize - child.getMeasuredHeight();
                }
            }
            child.layout(childLeft, childTop, childLeft + width, childTop + height);
        }

        notifyHeightChanged();
    }

    @Override
    public void requestLayout() {
        if (ignoreLayout) {
            return;
        }
        super.requestLayout();
    }
}
