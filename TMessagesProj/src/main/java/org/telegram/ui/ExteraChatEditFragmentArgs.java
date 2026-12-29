package org.telegram.ui;

import android.os.Bundle;

import org.telegram.ui.Components.EditTextEmoji;
import org.telegram.ui.Components.ImageUpdater;

final class ExteraChatEditFragmentArgs {

    private ExteraChatEditFragmentArgs() {
    }

    static void saveSelfArgs(Bundle args, ImageUpdater imageUpdater, EditTextEmoji editText) {
        if (imageUpdater != null && imageUpdater.currentPicturePath != null) {
            args.putString("path", imageUpdater.currentPicturePath);
        }
        if (editText != null) {
            String text = editText.getText().toString();
            if (text.length() != 0) {
                args.putString("nameTextView", text);
            }
        }
    }

    static void restoreImagePath(Bundle args, ImageUpdater imageUpdater) {
        if (imageUpdater != null) {
            imageUpdater.currentPicturePath = args.getString("path");
        }
    }
}
