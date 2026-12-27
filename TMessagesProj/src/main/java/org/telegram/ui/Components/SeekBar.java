/*
 * This is the source code of Telegram for Android v. 1.3.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;


public class SeekBar extends BaseSeekBar {

    public interface SeekBarDelegate {
        void onSeekBarDrag(float progress);
        default void onSeekBarContinuousDrag(float progress) {

        }

        default void onSeekBarPressed() {}
        default void onSeekBarReleased() {}
    }

    private float thumbProgress;
    private SeekBarDelegate delegate;
    private int lineHeight = AndroidUtilities.dp(2);
    private float bufferedProgress;
    private float alpha = 1f;

    public SeekBar(View parent) {
        super(parent);
    }

    public void setDelegate(SeekBarDelegate seekBarDelegate) {
        delegate = seekBarDelegate;
    }

    @Override
    protected void onSeekBarDrag(float progress) {
        if (delegate != null) {
            delegate.onSeekBarDrag(progress);
        }
    }

    @Override
    protected void onSeekBarContinuousDrag(float progress) {
        if (delegate != null) {
            delegate.onSeekBarContinuousDrag(progress);
        }
    }

    public void setAlpha(float alpha) {
        this.alpha = alpha;
    }

    public void setProgress(float progress) {
        thumbProgress = progress;
        thumbX = clampThumbX((int) Math.ceil((width - thumbWidth) * thumbProgress));
    }

    public void setBufferedProgress(float value) {
        bufferedProgress = value;
    }

    public void setSize(int w, int h) {
        if (width == w && height == h) {
            return;
        }
        width = w;
        height = h;
        setProgress(thumbProgress);
    }

    public void setLineHeight(int value) {
        lineHeight = value;
    }

    public void draw(Canvas canvas) {
        if (alpha <= 0) {
            return;
        }
        if (alpha < 1) {
            canvas.saveLayerAlpha(0, 0, width, height, (int) (255 * alpha), Canvas.ALL_SAVE_FLAG);
        }
        rect.set(thumbWidth / 2, height / 2 - lineHeight / 2, width - thumbWidth / 2, height / 2 + lineHeight / 2);
        paint.setColor(selected ? backgroundSelectedColor : backgroundColor);
        drawProgressBar(canvas, rect, paint, thumbWidth / 2f);
        if (bufferedProgress > 0) {
            paint.setColor(selected ? backgroundSelectedColor : cacheColor);
            rect.set(thumbWidth / 2, height / 2 - lineHeight / 2, thumbWidth / 2 + bufferedProgress * (width - thumbWidth), height / 2 + lineHeight / 2);
            drawProgressBar(canvas, rect, paint, thumbWidth / 2f);
        }
        rect.set(thumbWidth / 2, height / 2 - lineHeight / 2, thumbWidth / 2 + (pressed ? draggingThumbX : thumbX), height / 2 + lineHeight / 2);
        paint.setColor(progressColor);
        drawProgressBar(canvas, rect, paint, thumbWidth / 2f);
        paint.setColor(circleColor);

        updateCurrentRadius();

        canvas.drawCircle((pressed ? draggingThumbX : thumbX) + thumbWidth / 2, height / 2, currentRadius, paint);

        if (alpha < 1) {
            canvas.restore();
        }

        updateTimestampAnimation();
    }

    public void updateTimestamps(MessageObject messageObject, Long videoDuration) {
        seekbarTimestamps.update(messageObject, videoDuration, "audio?");
    }
}
