package org.telegram.ui.Components;

import android.annotation.SuppressLint;
import android.graphics.Outline;
import android.view.View;
import android.view.ViewOutlineProvider;

import com.exteragram.messenger.ExteraConfig;

import org.telegram.messenger.AndroidUtilities;

public class ExteraFabOutlineProvider extends ViewOutlineProvider {

    @SuppressLint("NewApi")
    @Override
    public void getOutline(View view, Outline outline) {
        if (ExteraConfig.squareFab) {
            outline.setRoundRect(0, 0, AndroidUtilities.dp(56), AndroidUtilities.dp(56), AndroidUtilities.dp(16));
        } else {
            outline.setOval(0, 0, AndroidUtilities.dp(56), AndroidUtilities.dp(56));
        }
    }
}
