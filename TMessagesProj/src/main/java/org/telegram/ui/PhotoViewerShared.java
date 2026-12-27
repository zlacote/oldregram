package org.telegram.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.app.Activity;
import android.os.Build;
import android.view.MotionEvent;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.Interpolator;

import org.telegram.messenger.FileLog;

final class PhotoViewerShared {

    static final class AnimationState {
        int inProgress;
        long startTime;
        Runnable endRunnable;

        boolean checkAnimation() {
            if (inProgress != 0) {
                if (Math.abs(startTime - System.currentTimeMillis()) >= 500) {
                    if (endRunnable != null) {
                        endRunnable.run();
                        endRunnable = null;
                    }
                    inProgress = 0;
                }
            }
            return inProgress != 0;
        }
    }

    static final class PinchState {
        float startDistance;
        float startScale = 1;
        float centerX;
        float centerY;
        float startX;
        float startY;

        void reset() {
            startDistance = 0;
            startScale = 1;
            centerX = 0;
            centerY = 0;
            startX = 0;
            startY = 0;
        }

        void start(MotionEvent ev, float scale, float translationX, float translationY) {
            startDistance = pointerDistance(ev);
            startScale = scale;
            centerX = (ev.getX(0) + ev.getX(1)) / 2.0f;
            centerY = (ev.getY(0) + ev.getY(1)) / 2.0f;
            startX = translationX;
            startY = translationY;
        }

        float scaleFor(MotionEvent ev) {
            return pointerDistance(ev) / startDistance * startScale;
        }

        float translationX(float newScale, int viewWidth) {
            return zoomTargetX(centerX, viewWidth, startX, newScale / startScale);
        }

        float translationY(float newScale, int viewHeight) {
            return zoomTargetY(centerY, viewHeight, startY, newScale / startScale);
        }

        float targetX(float targetScale, int viewWidth) {
            return zoomTargetX(centerX, viewWidth, startX, targetScale / startScale);
        }

        float targetY(float targetScale, int viewHeight) {
            return zoomTargetY(centerY, viewHeight, startY, targetScale / startScale);
        }

        void adjustForPaintMove(float newCenterX, float newCenterY, float moveDx, float moveDy, float scale, float translationX, float translationY, int viewWidth, int viewHeight) {
            float dx = centerX - viewWidth / 2;
            float dy = centerY - viewHeight / 2;
            startX = dx - (dx - translationX) / (scale / startScale) - moveDx;
            startY = dy - (dy - translationY) / (scale / startScale) - moveDy;
            centerX = newCenterX;
            centerY = newCenterY;
        }
    }

    static float pointerDistance(MotionEvent ev) {
        return (float) Math.hypot(ev.getX(1) - ev.getX(0), ev.getY(1) - ev.getY(0));
    }

    static float zoomTargetX(float x, int viewWidth, float translationX, float ratio) {
        float dx = x - viewWidth / 2;
        return dx - (dx - translationX) * ratio;
    }

    static float zoomTargetY(float y, int viewHeight, float translationY, float ratio) {
        float dy = y - viewHeight / 2;
        return dy - (dy - translationY) * ratio;
    }

    static float clampTranslation(float value, float min, float max) {
        if (value < min) {
            return min;
        } else if (value > max) {
            return max;
        }
        return value;
    }

    static int getMaxOffset(float size, float scale, int viewSize) {
        return (int) (size * scale - viewSize) / 2;
    }

    static void computeClip(PhotoViewer.PlaceProviderObject object, float left, float top, float height, float[] out) {
        float clipHorizontal = Math.abs(left - object.imageReceiver.getImageX());
        int clipVertical = (int) Math.abs(top - object.imageReceiver.getImageY());
        int[] coords = new int[2];
        object.parentView.getLocationInWindow(coords);
        float clipTop = coords[1] - (object.viewY + top) + object.clipTopAddition;
        clipTop = Math.max(0, Math.max(clipTop, clipVertical));
        float clipBottom = object.viewY + top + height - (coords[1] + object.parentView.getHeight()) + object.clipBottomAddition;
        clipBottom = Math.max(0, Math.max(clipBottom, clipVertical));
        out[0] = clipHorizontal;
        out[1] = clipVertical;
        out[2] = clipTop;
        out[3] = clipBottom;
    }

    static AnimatorSet createAnimationSet(Animator animator, Interpolator interpolator, int duration, final Runnable onEnd) {
        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.playTogether(animator);
        animatorSet.setInterpolator(interpolator);
        animatorSet.setDuration(duration);
        animatorSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                onEnd.run();
            }
        });
        return animatorSet;
    }

    static boolean setKeepScreenOn(Activity activity, boolean keepScreenOn) {
        if (activity == null) {
            return false;
        }
        try {
            if (keepScreenOn) {
                activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } else {
                activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    static WindowInsets consumeInsets(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 30) {
            return WindowInsets.CONSUMED;
        }
        return insets.consumeSystemWindowInsets();
    }

    static float resolveVideoAspectRatio(int[] widthHeight, int unappliedRotationDegrees, float pixelWidthHeightRatio) {
        if (unappliedRotationDegrees == 90 || unappliedRotationDegrees == 270) {
            int temp = widthHeight[0];
            widthHeight[0] = widthHeight[1];
            widthHeight[1] = temp;
        }
        int height = widthHeight[1];
        return height == 0 ? 1 : (widthHeight[0] * pixelWidthHeightRatio) / height;
    }
}
