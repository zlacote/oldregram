package org.telegram.ui.Components;

import android.graphics.Canvas;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.SharedConfig;

import java.util.ArrayList;

public abstract class BaseDrawingInBackgroundLine<T> extends DrawingInBackgroundThreadDrawable {

    public int position;
    public int startOffset;
    public ArrayList<T> imageViewEmojis;
    protected final ArrayList<T> drawInBackgroundViews = new ArrayList<>();

    protected abstract AnimatedEmojiDrawable getBackgroundDrawable(T view);

    protected abstract ImageReceiver.BackgroundThreadDrawHolder[] getBackgroundHolders(T view);

    protected abstract void setBackgroundBounds(T view);

    protected void configureBackgroundDrawable(T view, AnimatedEmojiDrawable drawable) {
    }

    protected void setPreparedDrawable(T view, AnimatedEmojiDrawable drawable) {
    }

    protected boolean applyOverrideAlpha() {
        return true;
    }

    protected abstract void drawViewInBackground(Canvas canvas, T view);

    protected abstract boolean shouldDrawInUiForView(T view);

    protected abstract void invalidateAfterFrame();

    protected boolean shouldDrawInUiByDefault(int count) {
        return count <= 4 || SharedConfig.getDevicePerformanceClass() == SharedConfig.PERFORMANCE_CLASS_LOW || !LiteMode.isEnabled(LiteMode.FLAG_ANIMATED_EMOJI_KEYBOARD);
    }

    @Override
    public void draw(Canvas canvas, long time, int w, int h, float alpha) {
        if (imageViewEmojis == null) {
            return;
        }
        boolean drawInUi = shouldDrawInUiByDefault(imageViewEmojis.size());
        if (!drawInUi) {
            for (int i = 0; i < imageViewEmojis.size(); i++) {
                if (shouldDrawInUiForView(imageViewEmojis.get(i))) {
                    drawInUi = true;
                    break;
                }
            }
        }
        if (drawInUi) {
            prepareDraw(System.currentTimeMillis());
            drawInUiThread(canvas, alpha);
            reset();
        } else {
            super.draw(canvas, time, w, h, alpha);
        }
    }

    @Override
    public void prepareDraw(long time) {
        drawInBackgroundViews.clear();
        if (imageViewEmojis == null) {
            return;
        }
        for (int i = 0; i < imageViewEmojis.size(); i++) {
            T view = imageViewEmojis.get(i);
            AnimatedEmojiDrawable drawable = getBackgroundDrawable(view);
            if (drawable == null) {
                continue;
            }
            ImageReceiver imageReceiver = drawable.getImageReceiver();
            if (imageReceiver == null) {
                continue;
            }

            drawable.update(time);
            ImageReceiver.BackgroundThreadDrawHolder[] holders = getBackgroundHolders(view);
            holders[threadIndex] = imageReceiver.setDrawInBackgroundThread(holders[threadIndex], threadIndex);
            holders[threadIndex].time = time;
            if (applyOverrideAlpha()) {
                holders[threadIndex].overrideAlpha = 1f;
            }
            drawable.setAlpha(255);
            setBackgroundBounds(view);
            holders[threadIndex].setBounds(AndroidUtilities.rectTmp2);
            configureBackgroundDrawable(view, drawable);
            setPreparedDrawable(view, drawable);
            drawInBackgroundViews.add(view);
        }
    }

    @Override
    public void drawInBackground(Canvas canvas) {
        for (int i = 0; i < drawInBackgroundViews.size(); i++) {
            drawViewInBackground(canvas, drawInBackgroundViews.get(i));
        }
    }

    @Override
    public void onFrameReady() {
        super.onFrameReady();
        for (int i = 0; i < drawInBackgroundViews.size(); i++) {
            T view = drawInBackgroundViews.get(i);
            ImageReceiver.BackgroundThreadDrawHolder[] holders = getBackgroundHolders(view);
            if (holders != null && holders[threadIndex] != null) {
                holders[threadIndex].release();
            }
        }
        invalidateAfterFrame();
    }
}
