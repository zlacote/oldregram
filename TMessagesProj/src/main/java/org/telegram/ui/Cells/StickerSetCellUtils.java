package org.telegram.ui.Cells;

import android.graphics.Paint;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Components.ColorSpanUnderline;
import org.telegram.ui.Components.RecyclerListView;

import java.util.List;

final class StickerSetCellUtils {

    private StickerSetCellUtils() {
    }

    static void addFieldDescription(List<ThemeDescription> descriptions, RecyclerListView listView, int flags, Class<?> cellClass, String fieldName, int key) {
        descriptions.add(new ThemeDescription(listView, flags, new Class[]{cellClass}, new String[]{fieldName}, null, null, null, key));
    }

    static void addClassPaintDescription(List<ThemeDescription> descriptions, RecyclerListView listView, Class<?> cellClass, Paint paint, int key) {
        descriptions.add(new ThemeDescription(listView, 0, new Class[]{cellClass}, paint, null, null, key));
    }

    static void addDelegateDescription(List<ThemeDescription> descriptions, ThemeDescription.ThemeDescriptionDelegate delegate, int key) {
        descriptions.add(new ThemeDescription(null, 0, null, null, null, delegate, key));
    }

    static void updateUrlSearchSpan(TextView target, CharSequence url, int searchLength, int highlightColor, int normalColor) {
        if (url == null) {
            return;
        }
        SpannableStringBuilder builder = new SpannableStringBuilder(url);
        try {
            builder.setSpan(new ColorSpanUnderline(highlightColor), 0, searchLength, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            builder.setSpan(new ColorSpanUnderline(normalColor), searchLength, url.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } catch (Exception ignore) {
        }
        target.setText(builder);
    }

    static CharSequence highlightSearchSpan(CharSequence text, int index, int searchLength, int color) {
        SpannableStringBuilder builder = new SpannableStringBuilder(text);
        try {
            builder.setSpan(new ForegroundColorSpan(color), index, index + searchLength, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } catch (Exception ignore) {
        }
        return builder;
    }

    static void adjustDelButtonMargin(View addButton, View delButton) {
        int width = addButton.getMeasuredWidth();
        int width2 = delButton.getMeasuredWidth();
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) delButton.getLayoutParams();
        if (width2 < width) {
            layoutParams.rightMargin = AndroidUtilities.dp(14) + (width - width2) / 2;
        } else {
            layoutParams.rightMargin = AndroidUtilities.dp(14);
        }
    }
}
