/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.BitmapDrawable;
import android.os.Handler;
import android.os.Looper;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DispatchQueue;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.utils.BitmapsCache;

import java.util.ArrayList;

public abstract class BaseAnimatedDrawable extends BitmapDrawable implements Animatable, BitmapsCache.Cacheable {

    public boolean skipFrameUpdate;

    protected volatile Bitmap renderingBitmap;
    protected volatile Bitmap nextRenderingBitmap;
    protected volatile Bitmap backgroundBitmap;

    protected volatile boolean isRunning;
    protected volatile boolean isRecycled;
    public volatile long nativePtr;

    protected boolean destroyWhenDone;
    protected boolean decodeSingleFrame;
    protected boolean singleFrameDecoded;
    protected Runnable loadFrameTask;

    protected float scaleX = 1.0f;
    protected float scaleY = 1.0f;
    protected boolean applyTransformation;
    protected final RectF dstRect = new RectF();
    protected RectF[] dstRectBackground = new RectF[DrawingInBackgroundThreadDrawable.THREAD_COUNT];
    protected Paint[] backgroundPaint = new Paint[DrawingInBackgroundThreadDrawable.THREAD_COUNT];

    protected static final Handler uiHandler = new Handler(Looper.getMainLooper());

    protected BitmapsCache bitmapsCache;
    protected boolean generatingCache;
    protected Runnable cacheGenerateTask;
    protected long cacheGenerateNativePtr;

    public static DispatchQueue lottieCacheGenerateQueue;

    public static void createCacheGenQueue() {
        lottieCacheGenerateQueue = new DispatchQueue("cache generator queue");
    }

    public abstract boolean canLoadFrames();

    protected abstract boolean scheduleNextGetFrame();

    public abstract void updateCurrentFrame(long time, boolean updateInBackground);

    protected abstract void drawInternal(Canvas canvas, Paint overridePaint, boolean drawInBackground, long time, int threadIndex);

    public abstract void recycle();

    @Override
    public abstract void prepareForGenerateCache();

    @Override
    public abstract void releaseForGenerateCache();

    @Override
    public abstract int getNextFrame(Bitmap bitmap);

    @Override
    public abstract Bitmap getFirstFrame(Bitmap bitmap);

    @Override
    protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        applyTransformation = true;
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSPARENT;
    }

    @Override
    public void stop() {
        isRunning = false;
    }

    @Override
    public boolean isRunning() {
        return isRunning;
    }

    @Override
    public void draw(Canvas canvas) {
        drawInternal(canvas, null, false, 0, 0);
    }

    public void drawInBackground(Canvas canvas, float x, float y, float w, float h, int alpha, ColorFilter colorFilter, int threadIndex) {
        if (dstRectBackground[threadIndex] == null) {
            dstRectBackground[threadIndex] = new RectF();
            backgroundPaint[threadIndex] = createBackgroundPaint();
            backgroundPaint[threadIndex].setFilterBitmap(true);
        }
        backgroundPaint[threadIndex].setAlpha(alpha);
        backgroundPaint[threadIndex].setColorFilter(colorFilter);
        dstRectBackground[threadIndex].set(x, y, x + w, y + h);
        drawInternal(canvas, null, true, 0, threadIndex);
    }

    protected Paint createBackgroundPaint() {
        return new Paint();
    }

    public void setAllowDecodeSingleFrame(boolean value) {
        decodeSingleFrame = value;
        if (decodeSingleFrame) {
            scheduleNextGetFrame();
        }
    }

    public Bitmap getRenderingBitmap() {
        return renderingBitmap;
    }

    public Bitmap getNextRenderingBitmap() {
        return nextRenderingBitmap;
    }

    public Bitmap getBackgroundBitmap() {
        return backgroundBitmap;
    }

    public Bitmap getAnimatedBitmap() {
        if (renderingBitmap != null) {
            return renderingBitmap;
        } else if (nextRenderingBitmap != null) {
            return nextRenderingBitmap;
        }
        return null;
    }

    protected void drawBitmapToBounds(Canvas canvas, Bitmap bitmap) {
        AndroidUtilities.rectTmp2.set(0, 0, bitmap.getWidth(), bitmap.getHeight());
        canvas.drawBitmap(bitmap, AndroidUtilities.rectTmp2, getBounds(), getPaint());
    }

    protected ArrayList<Bitmap> detachBitmapsForRecycle() {
        ArrayList<Bitmap> bitmapToRecycle = new ArrayList<>();
        bitmapToRecycle.add(renderingBitmap);
        bitmapToRecycle.add(backgroundBitmap);
        bitmapToRecycle.add(nextRenderingBitmap);
        renderingBitmap = null;
        nextRenderingBitmap = null;
        backgroundBitmap = null;
        return bitmapToRecycle;
    }

    private void startCacheGenerationTask(boolean logErrors, final Runnable onBackgroundFinished) {
        if (lottieCacheGenerateQueue == null) {
            createCacheGenQueue();
        }
        BitmapsCache.incrementTaskCounter();
        cacheGenerateTask = () -> {
            try {
                BitmapsCache cache = bitmapsCache;
                if (cache != null) {
                    cache.createCache();
                }
            } catch (Throwable e) {
                if (logErrors) {
                    FileLog.e(e);
                }
            }
            onBackgroundFinished.run();
        };
        lottieCacheGenerateQueue.postRunnable(cacheGenerateTask);
    }

    protected void postCacheGeneration(boolean logErrors, final Runnable onFinished) {
        startCacheGenerationTask(logErrors, () -> uiHandler.post(() -> {
            if (cacheGenerateTask != null) {
                BitmapsCache.decrementTaskCounter();
                cacheGenerateTask = null;
            }
            generatingCache = false;
            onFinished.run();
        }));
    }

    protected void postCacheCheck(final Runnable onReady) {
        startCacheGenerationTask(true, () -> AndroidUtilities.runOnUIThread(() -> {
            onReady.run();
            if (cacheGenerateTask != null) {
                cacheGenerateTask = null;
                BitmapsCache.decrementTaskCounter();
            }
        }));
    }

    protected void cancelCacheGeneration() {
        if (cacheGenerateTask != null) {
            lottieCacheGenerateQueue.cancelRunnable(cacheGenerateTask);
            BitmapsCache.decrementTaskCounter();
            cacheGenerateTask = null;
        }
    }

    @Override
    protected void finalize() throws Throwable {
        try {
            recycle();
        } finally {
            super.finalize();
        }
    }
}
