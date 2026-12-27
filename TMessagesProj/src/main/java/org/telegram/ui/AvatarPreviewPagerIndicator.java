package org.telegram.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.text.TextPaint;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.ProfileGalleryView;

import java.util.Arrays;

public class AvatarPreviewPagerIndicator extends BaseAvatarPagerIndicator {

    private final RectF indicatorRect = new RectF();

    Path path = new Path();
    RectF rectF = new RectF();

    TextPaint textPaint;
    private float progressToCounter;

    public AvatarPreviewPagerIndicator(Context context) {
        super(context, 0, 1);

        textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTypeface(Typeface.SANS_SERIF);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(AndroidUtilities.dpf2(15f));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        path.reset();
        rectF.set(0, 0, getMeasuredHeight(), getMeasuredWidth());
        path.addRoundRect(rectF, new float[]{AndroidUtilities.dp(13), AndroidUtilities.dp(13), AndroidUtilities.dp(13), AndroidUtilities.dp(13), 0, 0, 0, 0}, Path.Direction.CCW);
    }

    @Override
    protected void drawCounter(Canvas canvas, int count, long dt) {
        if (count > 20 || progressToCounter != 0) {
            final float textWidth = textPaint.measureText(getCurrentTitle());
            indicatorRect.right = getMeasuredWidth() - AndroidUtilities.dp(8f);
            indicatorRect.left = indicatorRect.right - (textWidth + AndroidUtilities.dpf2(16f));
            indicatorRect.top = AndroidUtilities.dp(8f);
            indicatorRect.bottom = indicatorRect.top + AndroidUtilities.dp(26);

            final float radius = AndroidUtilities.dpf2(12);
            canvas.save();
            boolean showCounter = count > 20;
            if (showCounter && progressToCounter != 1f) {
                progressToCounter += dt / 150f;
            } else if (!showCounter && progressToCounter != 0f) {
                progressToCounter -= dt / 150f;
            }
            if (progressToCounter >= 1f) {
                progressToCounter = 1f;
            } else if (progressToCounter <= 0) {
                progressToCounter = 0f;
            } else {
                invalidate();
            }
            canvas.scale(progressToCounter, progressToCounter, indicatorRect.centerX(), indicatorRect.centerY());
            canvas.drawRoundRect(indicatorRect, radius, radius, backgroundPaint);
            canvas.drawText(getCurrentTitle(), indicatorRect.centerX(), indicatorRect.top + AndroidUtilities.dpf2(18.5f), textPaint);
            canvas.restore();
        }
    }

    int lastCurrentItem = -1;
    String title;

    private String getCurrentTitle() {
        if (lastCurrentItem != profileGalleryView.getCurrentItem()) {
            title = profileGalleryView.getAdapter().getPageTitle(profileGalleryView.getCurrentItem()).toString();
            lastCurrentItem = profileGalleryView.getCurrentItem();
        }
        return title;
    }
}
