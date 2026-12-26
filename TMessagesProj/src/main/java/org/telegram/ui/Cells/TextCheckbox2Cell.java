package org.telegram.ui.Cells;

import android.content.Context;
import android.text.TextUtils;
import android.view.accessibility.AccessibilityNodeInfo;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CheckBox2;

public class TextCheckbox2Cell extends TextCheckCellBase {

    public CheckBox2 checkbox;

    public TextCheckbox2Cell(Context context) {
        this(context, 21);
    }

    public TextCheckbox2Cell(Context context, int padding) {
        this(context, padding, false);
    }

    public TextCheckbox2Cell(Context context, int padding, boolean dialog) {
        super(context, padding, dialog);
        checkbox = new CheckBox2(context, 21);
        checkbox.setDrawUnchecked(true);
        checkbox.setDrawBackgroundAsArc(10);
        checkbox.setDuration(100);
        checkbox.setColor(Theme.key_radioBackgroundChecked, Theme.key_checkboxDisabled, Theme.key_checkboxCheck);
        initCheckView(checkbox);
    }

    @Override
    protected void setCheckChecked(boolean checked, boolean animated) {
        checkbox.setChecked(checked, animated);
    }

    @Override
    protected boolean isCheckChecked() {
        return checkbox.isChecked();
    }

    public void setTextAndValue(String text, String value, boolean multiline, boolean divider) {
        textView.setText(text);
        valueTextView.setText(value);
        needDivider = divider;
        valueTextView.setVisibility(VISIBLE);
        isMultiline = multiline;
        if (multiline) {
            valueTextView.setLines(0);
            valueTextView.setMaxLines(0);
            valueTextView.setSingleLine(false);
            valueTextView.setEllipsize(null);
            valueTextView.setPadding(0, 0, 0, AndroidUtilities.dp(11));
        } else {
            valueTextView.setLines(1);
            valueTextView.setMaxLines(1);
            valueTextView.setSingleLine(true);
            valueTextView.setEllipsize(TextUtils.TruncateAt.END);
            valueTextView.setPadding(0, 0, 0, 0);
        }
        LayoutParams layoutParams = (LayoutParams) textView.getLayoutParams();
        layoutParams.height = LayoutParams.WRAP_CONTENT;
        layoutParams.topMargin = AndroidUtilities.dp(10);
        textView.setLayoutParams(layoutParams);
        setWillNotDraw(!divider);
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.checkbox");
        info.setCheckable(true);
        info.setChecked(checkbox.isChecked());
        StringBuilder sb = new StringBuilder();
        sb.append(textView.getText());
        if (valueTextView != null) {
            sb.append("\n");
            sb.append(valueTextView.getText());
        }
        info.setText(sb);
    }
}
