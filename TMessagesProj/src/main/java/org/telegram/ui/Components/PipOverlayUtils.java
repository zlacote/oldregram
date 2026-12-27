package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.core.math.MathUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

public class PipOverlayUtils {
    public final static float SIDE_PADDING_DP = 16;

    public static int getSuggestedWidth(float ratio) {
        if (ratio >= 1) {
            return (int) (Math.min(AndroidUtilities.displaySize.x, AndroidUtilities.displaySize.y) * 0.35f);
        }
        return (int) (Math.min(AndroidUtilities.displaySize.x, AndroidUtilities.displaySize.y) * 0.6f);
    }

    public static int getSuggestedHeight(float ratio) {
        return (int) (getSuggestedWidth(ratio) * ratio);
    }

    public static float getXPositionForCenter(float centerX, float pipWidth) {
        return centerX >= AndroidUtilities.displaySize.x / 2f
                ? AndroidUtilities.displaySize.x - pipWidth - AndroidUtilities.dp(SIDE_PADDING_DP)
                : AndroidUtilities.dp(SIDE_PADDING_DP);
    }

    public static float clampY(float y, float pipHeight) {
        return MathUtils.clamp(y, AndroidUtilities.dp(SIDE_PADDING_DP), AndroidUtilities.displaySize.y - pipHeight - AndroidUtilities.dp(SIDE_PADDING_DP));
    }

    public static WindowManager.LayoutParams createWindowLayoutParams(boolean allowOverlay, int fallbackType, int flags) {
        WindowManager.LayoutParams windowLayoutParams = new WindowManager.LayoutParams();
        windowLayoutParams.gravity = Gravity.TOP | Gravity.LEFT;
        windowLayoutParams.format = PixelFormat.TRANSLUCENT;

        if (allowOverlay) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                windowLayoutParams.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            } else {
                windowLayoutParams.type = WindowManager.LayoutParams.TYPE_SYSTEM_ALERT;
            }
        } else {
            windowLayoutParams.type = fallbackType;
        }

        windowLayoutParams.flags = flags;
        return windowLayoutParams;
    }

    public static void configureRoundedContentFrame(FrameLayout contentFrameLayout, final float roundedCornersDp) {
        contentFrameLayout.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight(), AndroidUtilities.dp(roundedCornersDp));
            }
        });
        contentFrameLayout.setClipToOutline(true);
        contentFrameLayout.setBackgroundColor(Theme.getColor(Theme.key_voipgroup_actionBar));
    }

    public static void addPipControlButtons(FrameLayout controlsView, Context context, View.OnClickListener closeListener, View.OnClickListener expandListener, boolean multiply) {
        int margin = 4;
        int buttonSize = 38;

        ImageView closeButton = createControlButton(context, R.drawable.pip_video_close, multiply, closeListener);
        controlsView.addView(closeButton, LayoutHelper.createFrame(buttonSize, buttonSize, Gravity.RIGHT, 0, margin, margin, 0));

        ImageView expandButton = createControlButton(context, R.drawable.pip_video_expand, multiply, expandListener);
        controlsView.addView(expandButton, LayoutHelper.createFrame(buttonSize, buttonSize, Gravity.RIGHT, 0, margin, buttonSize + margin + 6, 0));
    }

    private static ImageView createControlButton(Context context, int resId, boolean multiply, View.OnClickListener listener) {
        ImageView button = new ImageView(context);
        button.setImageResource(resId);
        int color = Theme.getColor(Theme.key_voipgroup_actionBarItems);
        if (multiply) {
            button.setColorFilter(color, PorterDuff.Mode.MULTIPLY);
        } else {
            button.setColorFilter(color);
        }
        button.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector)));
        int padding = AndroidUtilities.dp(8);
        button.setPadding(padding, padding, padding, padding);
        button.setOnClickListener(listener);
        return button;
    }
}
