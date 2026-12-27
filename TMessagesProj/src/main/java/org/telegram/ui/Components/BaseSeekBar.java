package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

/**
 * Shared state, touch handling and timestamp/hover animation logic for
 * {@link SeekBar} and {@link VideoPlayerSeekBar}.
 */
public abstract class BaseSeekBar {

    protected static Paint paint;
    protected static int thumbWidth;

    protected int thumbX = 0;
    protected int draggingThumbX = 0;
    protected int thumbDX = 0;
    protected boolean pressed = false;
    protected int width;
    protected int height;
    protected int backgroundColor;
    protected int cacheColor;
    protected int circleColor;
    protected int progressColor;
    protected int backgroundSelectedColor;
    protected RectF rect = new RectF();
    protected boolean selected;
    protected float currentRadius;
    protected long lastUpdateTime;
    protected View parentView;

    protected BaseSeekBar(View parent) {
        if (paint == null) {
            paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        }
        parentView = parent;
        thumbWidth = AndroidUtilities.dp(24);
        currentRadius = AndroidUtilities.dp(6);
    }

    protected void onSeekBarDrag(float progress) {
    }

    protected void onSeekBarContinuousDrag(float progress) {
    }

    protected boolean canStartTouch() {
        return true;
    }

    protected void onThumbPositionReset() {
    }

    protected void onThumbReleased() {
    }

    public boolean onTouch(int action, float x, float y) {
        if (action == MotionEvent.ACTION_DOWN) {
            if (!canStartTouch()) {
                return false;
            }
            int additionWidth = (height - thumbWidth) / 2;
            if (x >= -additionWidth && x <= width + additionWidth && y >= 0 && y <= height) {
                if (!(thumbX - additionWidth <= x && x <= thumbX + thumbWidth + additionWidth)) {
                    thumbX = clampThumbX((int) x - thumbWidth / 2);
                    onThumbPositionReset();
                }
                pressed = true;
                draggingThumbX = thumbX;
                thumbDX = (int) (x - thumbX);
                return true;
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (pressed) {
                thumbX = draggingThumbX;
                onThumbReleased();
                if (action == MotionEvent.ACTION_UP) {
                    onSeekBarDrag((float) thumbX / (float) (width - thumbWidth));
                }
                pressed = false;
                return true;
            }
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (pressed) {
                draggingThumbX = clampThumbX((int) (x - thumbDX));
                onSeekBarContinuousDrag((float) draggingThumbX / (float) (width - thumbWidth));
                return true;
            }
        }
        return false;
    }

    protected int clampThumbX(int value) {
        if (value < 0) {
            return 0;
        } else if (value > width - thumbWidth) {
            return width - thumbWidth;
        }
        return value;
    }

    public void setColors(int background, int cache, int progress, int circle, int selected) {
        backgroundColor = background;
        cacheColor = cache;
        circleColor = circle;
        progressColor = progress;
        backgroundSelectedColor = selected;
    }

    public float getProgress() {
        return (float) thumbX / (float) (width - thumbWidth);
    }

    public int getThumbX() {
        return (pressed ? draggingThumbX : thumbX) + thumbWidth / 2;
    }

    public boolean isDragging() {
        return pressed;
    }

    public void setSelected(boolean value) {
        selected = value;
    }

    public int getWidth() {
        return width - thumbWidth;
    }

    protected void invalidateParent() {
        if (parentView != null) {
            parentView.invalidate();
        }
    }

    protected void updateCurrentRadius() {
        int newRad = AndroidUtilities.dp(pressed ? 8 : 6);
        if (currentRadius != newRad) {
            long newUpdateTime = SystemClock.elapsedRealtime();
            long dt = newUpdateTime - lastUpdateTime;
            lastUpdateTime = newUpdateTime;
            if (dt > 18) {
                dt = 16;
            }
            if (currentRadius < newRad) {
                currentRadius += AndroidUtilities.dp(1) * (dt / 60.0f);
                if (currentRadius > newRad) {
                    currentRadius = newRad;
                }
            } else {
                currentRadius -= AndroidUtilities.dp(1) * (dt / 60.0f);
                if (currentRadius < newRad) {
                    currentRadius = newRad;
                }
            }
            invalidateParent();
        }
    }

    protected void onTimestampUpdate(URLSpanNoUnderline link) {
    }

    protected void performTimestampHaptic() {
        if (parentView != null) {
            try {
                parentView.performHapticFeedback(HapticFeedbackConstants.TEXT_HANDLE_MOVE, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
            } catch (Exception ignore) {
            }
        }
    }

    protected float getTimestampBarLeft() {
        return thumbWidth / 2f;
    }

    protected float getTimestampBarRight() {
        return width - thumbWidth / 2f;
    }

    protected float getTimestampBarRadius() {
        return thumbWidth / 2f;
    }

    protected float getTimestampProgress() {
        return (pressed ? draggingThumbX : thumbX) / (float) (width - thumbWidth);
    }

    protected float getTimestampLabelWidth() {
        return 0;
    }

    protected boolean usesTimestampLabels() {
        return false;
    }

    protected final SeekbarTimestamps seekbarTimestamps = new SeekbarTimestamps(new SeekbarTimestamps.Host() {
        @Override
        public float barLeft() {
            return getTimestampBarLeft();
        }

        @Override
        public float barRight() {
            return getTimestampBarRight();
        }

        @Override
        public float radius() {
            return getTimestampBarRadius();
        }

        @Override
        public float progress() {
            return getTimestampProgress();
        }

        @Override
        public float labelWidth() {
            return getTimestampLabelWidth();
        }

        @Override
        public boolean usesLabels() {
            return usesTimestampLabels();
        }

        @Override
        public void invalidate() {
            invalidateParent();
        }

        @Override
        public void onTimestampChanged(int index, Object link, boolean pressed) {
            if (pressed) {
                performTimestampHaptic();
            }
            if (link != null) {
                onTimestampUpdate((URLSpanNoUnderline) link);
            }
        }
    });

    public void clearTimestamps() {
        seekbarTimestamps.clear();
    }

    protected void updateTimestampAnimation() {
        seekbarTimestamps.updateCurrent(pressed);
    }

    protected void drawProgressBar(Canvas canvas, RectF rect, Paint paint, float radius) {
        if (!seekbarTimestamps.drawProgressBar(canvas, rect, paint)) {
            canvas.drawRoundRect(rect, radius, radius, paint);
        }
    }
}
