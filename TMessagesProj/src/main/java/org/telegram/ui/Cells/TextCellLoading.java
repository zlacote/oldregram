package org.telegram.ui.Cells;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;

class TextCellLoading {
    private Paint paint;
    private boolean drawLoading;
    private int loadingSize;
    private boolean measureDelay;
    private boolean incrementLoadingProgress;
    private float loadingProgress;
    private float drawLoadingProgress;
    private int changeProgressStartDelay;

    public void setDrawLoading(boolean drawLoading, int size, boolean animated) {
        this.drawLoading = drawLoading;
        this.loadingSize = size;

        if (!animated) {
            drawLoadingProgress = drawLoading ? 1f : 0f;
        } else {
            measureDelay = true;
        }
    }

    public void onLayout(View view) {
        if (measureDelay && view.getParent() != null) {
            changeProgressStartDelay = (int) ((view.getTop() / (float) ((View) view.getParent()).getMeasuredHeight()) * 150f);
        }
    }

    public float getDrawLoadingProgress() {
        return drawLoadingProgress;
    }

    public void draw(Canvas canvas, View view, int rightPadding, Theme.ResourcesProvider resourcesProvider) {
        if (drawLoading || drawLoadingProgress != 0) {
            if (paint == null) {
                paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                paint.setColor(Theme.getColor(Theme.key_dialogSearchBackground, resourcesProvider));
            }
            if (incrementLoadingProgress) {
                loadingProgress += 16 / 1000f;
                if (loadingProgress > 1f) {
                    loadingProgress = 1f;
                    incrementLoadingProgress = false;
                }
            } else {
                loadingProgress -= 16 / 1000f;
                if (loadingProgress < 0) {
                    loadingProgress = 0;
                    incrementLoadingProgress = true;
                }
            }

            if (changeProgressStartDelay > 0) {
                changeProgressStartDelay -= 15;
            } else if (drawLoading && drawLoadingProgress != 1f) {
                drawLoadingProgress += 16 / 150f;
                if (drawLoadingProgress > 1f) {
                    drawLoadingProgress = 1f;
                }
            } else if (!drawLoading && drawLoadingProgress != 0) {
                drawLoadingProgress -= 16 / 150f;
                if (drawLoadingProgress < 0) {
                    drawLoadingProgress = 0;
                }
            }

            float alpha = (0.6f + 0.4f * loadingProgress) * drawLoadingProgress;
            paint.setAlpha((int) (255 * alpha));
            int cy = view.getMeasuredHeight() >> 1;
            AndroidUtilities.rectTmp.set(
                view.getMeasuredWidth() - AndroidUtilities.dp(rightPadding) - AndroidUtilities.dp(loadingSize),
                cy - AndroidUtilities.dp(3),
                view.getMeasuredWidth() - AndroidUtilities.dp(rightPadding),
                cy + AndroidUtilities.dp(3)
            );
            if (LocaleController.isRTL) {
                AndroidUtilities.rectTmp.left = view.getMeasuredWidth() - AndroidUtilities.rectTmp.left;
                AndroidUtilities.rectTmp.right = view.getMeasuredWidth() - AndroidUtilities.rectTmp.right;
            }
            canvas.drawRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.dp(3), AndroidUtilities.dp(3), paint);
            view.invalidate();
        }
    }
}
