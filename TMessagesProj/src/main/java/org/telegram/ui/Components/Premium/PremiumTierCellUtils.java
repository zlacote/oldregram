package org.telegram.ui.Components.Premium;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CheckBox2;
import org.telegram.ui.Components.LayoutHelper;

final class PremiumTierCellUtils {

    private PremiumTierCellUtils() {
    }

    static CheckBox2 createCheckBox(ViewGroup parent, Context context) {
        CheckBox2 checkBox = new CheckBox2(context, 24);
        checkBox.setDrawBackgroundAsArc(10);
        checkBox.setColor(Theme.key_radioBackground, Theme.key_radioBackground, Theme.key_checkboxCheck);
        parent.addView(checkBox);
        return checkBox;
    }

    static TextView createDiscountView(ViewGroup parent, Context context) {
        TextView discountView = new TextView(context);
        discountView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        discountView.setTextColor(Color.WHITE);
        discountView.setPadding(AndroidUtilities.dp(3), 0, AndroidUtilities.dp(3), 0);
        discountView.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
        parent.addView(discountView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.BOTTOM, 0, 0, 0, 8));
        return discountView;
    }

    static void checkRtlAndLayout(ViewGroup parent, View v) {
        Rect rect = AndroidUtilities.rectTmp2;
        rect.right = rect.left + v.getMeasuredWidth();
        rect.bottom = rect.top + v.getMeasuredHeight();
        if (LocaleController.isRTL) {
            int right = rect.right;
            rect.right = parent.getWidth() - rect.left;
            rect.left = parent.getWidth() - right;
        }
        v.layout(rect.left, rect.top, rect.right, rect.bottom);
    }

    static void drawGradientRect(Canvas canvas, Paint paint, View view, int topOffsetDp, int bottomOffsetDp) {
        drawGradientRect(canvas, paint,
                view.getLeft(), view.getTop() + AndroidUtilities.dp(topOffsetDp),
                view.getRight(), view.getBottom() - AndroidUtilities.dp(bottomOffsetDp));
    }

    static void drawGradientRect(Canvas canvas, Paint paint, float left, float top, float right, float bottom) {
        AndroidUtilities.rectTmp.set(left, top, right, bottom);
        canvas.drawRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.dp(8), AndroidUtilities.dp(8), paint);
    }
}
