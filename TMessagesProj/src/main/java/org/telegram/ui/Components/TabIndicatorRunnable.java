package org.telegram.ui.Components;

import android.os.SystemClock;

import org.telegram.messenger.AndroidUtilities;

/**
 * Shared driver for tab indicator animations used by FilterTabsView,
 * ScrollSlidingTextTabStrip and ViewPagerFixed.
 */
public class TabIndicatorRunnable implements Runnable {

    public interface BoolProvider {
        boolean get();
    }

    public interface FloatConsumer {
        void accept(float value);
    }

    private final BoolProvider isAnimating;
    private final FloatConsumer progressSetter;
    private final Runnable onFinished;
    private final CubicBezierInterpolator interpolator = CubicBezierInterpolator.EASE_OUT_QUINT;

    private float animationTime;

    public TabIndicatorRunnable(BoolProvider isAnimating, FloatConsumer progressSetter, Runnable onFinished) {
        this.isAnimating = isAnimating;
        this.progressSetter = progressSetter;
        this.onFinished = onFinished;
    }

    public void start(int delay) {
        animationTime = 0;
        AndroidUtilities.runOnUIThread(this, delay);
    }

    public void cancel() {
        AndroidUtilities.cancelRunOnUIThread(this);
    }

    @Override
    public void run() {
        if (!isAnimating.get()) {
            return;
        }
        long dt = SystemClock.elapsedRealtime();
        if (dt > 17) {
            dt = 17;
        }
        animationTime += dt / 200.0f;
        progressSetter.accept(interpolator.getInterpolation(animationTime));
        if (animationTime > 1.0f) {
            animationTime = 1.0f;
        }
        if (animationTime < 1.0f) {
            AndroidUtilities.runOnUIThread(this);
        } else {
            onFinished.run();
        }
    }
}
