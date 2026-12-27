package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;

import androidx.core.math.MathUtils;

import org.telegram.messenger.Utilities;

/**
 * Shared spoiler reveal animation used by chat and attachment media cells.
 */
public final class SpoilerRevealHelper {

    private SpoilerRevealHelper() {
    }

    public static float maxRadius(float width, float height) {
        return (float) Math.sqrt(Math.pow(width, 2) + Math.pow(height, 2));
    }

    public static void start(float maxRadius, Utilities.Callback<Float> onProgress, Runnable onEnd) {
        ValueAnimator animator = ValueAnimator.ofFloat(0, 1).setDuration((long) MathUtils.clamp(maxRadius * 0.3f, 250, 550));
        animator.setInterpolator(CubicBezierInterpolator.EASE_BOTH);
        animator.addUpdateListener(animation -> onProgress.run((float) animation.getAnimatedValue()));
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                onEnd.run();
            }
        });
        animator.start();
    }
}
