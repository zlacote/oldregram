package org.telegram.ui.ActionBar;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

public final class SheetLayoutHelper {

    private SheetLayoutHelper() {
    }

    public static void layoutChildByGravity(View child, int left, int top, int right, int bottom, int extraLeftOffset) {
        final FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) child.getLayoutParams();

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
                childLeft = (right - left - width) / 2 + lp.leftMargin - lp.rightMargin;
                break;
            case Gravity.RIGHT:
                childLeft = right - width - lp.rightMargin;
                break;
            case Gravity.LEFT:
            default:
                childLeft = lp.leftMargin;
        }

        switch (verticalGravity) {
            case Gravity.CENTER_VERTICAL:
                childTop = (bottom - top - height) / 2 + lp.topMargin - lp.bottomMargin;
                break;
            case Gravity.BOTTOM:
                childTop = (bottom - top) - height - lp.bottomMargin;
                break;
            default:
                childTop = lp.topMargin;
        }
        childLeft += extraLeftOffset;
        child.layout(childLeft, childTop, childLeft + width, childTop + height);
    }
}
