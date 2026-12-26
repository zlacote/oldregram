package org.telegram.ui.Cells;

import android.content.Context;
import android.text.TextUtils;
import android.view.accessibility.AccessibilityNodeInfo;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RadioButton;

public class TextRadioCell extends TextCheckCellBase {

    private RadioButton radioButton;

    public TextRadioCell(Context context) {
        this(context, 21);
    }

    public TextRadioCell(Context context, int padding) {
        this(context, padding, false);
    }

    public TextRadioCell(Context context, int padding, boolean dialog) {
        super(context, padding, dialog);
        radioButton = new RadioButton(context);
        radioButton.setSize(AndroidUtilities.dp(20));
        radioButton.setColor(Theme.getColor(Theme.key_radioBackground), Theme.getColor(Theme.key_radioBackgroundChecked));
        initCheckView(radioButton);
    }

    @Override
    protected void setCheckChecked(boolean checked, boolean animated) {
        radioButton.setChecked(checked, animated);
    }

    @Override
    protected boolean isCheckChecked() {
        return radioButton.isChecked();
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setCheckable(true);
        info.setChecked(radioButton.isChecked());
        info.setContentDescription(radioButton.isChecked() ? LocaleController.getString("NotificationsOn", R.string.NotificationsOn) : LocaleController.getString("NotificationsOff", R.string.NotificationsOff));
        StringBuilder sb = new StringBuilder();
        sb.append(textView.getText());
        if (!TextUtils.isEmpty(valueTextView.getText())) {
            sb.append("\n");
            sb.append(valueTextView.getText());
        }
        info.setContentDescription(sb);
        info.setClassName("android.widget.RadioButton");
    }
}
