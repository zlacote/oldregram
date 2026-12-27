package org.telegram.ui.ActionBar;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.Interpolator;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;

public class SheetSwipeHelper {

    public interface Host {
        boolean isSheetDismissed();

        View getSheetTouchView();

        View getSheetContainerView();

        boolean canDismissWithTouchOutside();

        void onDismissWithTouchOutside();

        boolean onContainerTouchEvent(MotionEvent ev);

        boolean isScrollDisabled();

        boolean canDismissWithSwipe();

        void onScrollUpBegin(float translationY);

        boolean onScrollUp(float translationY);

        void onScrollUpEnd(float translationY);

        void onSwipeDismiss();

        boolean useAccumulatedTranslation();

        int getSwipeBackDurationFactor();

        Interpolator getSwipeBackInterpolator();

        boolean needsSwipeBackInvalidator();

        void onSwipeTranslationChanged();
    }

    private final Host host;
    private final int touchSlop;
    private VelocityTracker velocityTracker;
    private int startedTrackingX;
    private int startedTrackingY;
    private int startedTrackingPointerId = -1;
    private boolean maybeStartTracking;
    private boolean startedTracking;
    private AnimatorSet currentAnimation;
    private float y;

    public SheetSwipeHelper(Host host) {
        this.host = host;
        this.touchSlop = ViewConfiguration.get(host.getSheetTouchView().getContext()).getScaledTouchSlop();
    }

    public boolean processTouchEvent(MotionEvent ev, boolean intercept) {
        if (host.isSheetDismissed()) {
            return false;
        }
        if (host.onContainerTouchEvent(ev)) {
            return true;
        }
        View containerView = host.getSheetContainerView();
        if (host.canDismissWithTouchOutside() && ev != null && (ev.getAction() == MotionEvent.ACTION_DOWN || ev.getAction() == MotionEvent.ACTION_MOVE) && (!startedTracking && !maybeStartTracking && ev.getPointerCount() == 1)) {
            startedTrackingX = (int) ev.getX();
            startedTrackingY = (int) ev.getY();
            if (startedTrackingY < containerView.getTop() || startedTrackingX < containerView.getLeft() || startedTrackingX > containerView.getRight()) {
                host.onDismissWithTouchOutside();
                return true;
            }
            host.onScrollUpBegin(y);
            startedTrackingPointerId = ev.getPointerId(0);
            maybeStartTracking = true;
            cancelCurrentAnimation();
            if (velocityTracker != null) {
                velocityTracker.clear();
            }
        } else if (ev != null && ev.getAction() == MotionEvent.ACTION_MOVE && ev.getPointerId(0) == startedTrackingPointerId) {
            if (velocityTracker == null) {
                velocityTracker = VelocityTracker.obtain();
            }
            float dx = Math.abs((int) (ev.getX() - startedTrackingX));
            float dy = (int) ev.getY() - startedTrackingY;
            boolean canScrollUp = host.onScrollUp(y + dy);
            velocityTracker.addMovement(ev);
            if (!host.isScrollDisabled() && maybeStartTracking && !startedTracking && (dy > 0 && dy / 3.0f > Math.abs(dx) && Math.abs(dy) >= touchSlop)) {
                startedTrackingY = (int) ev.getY();
                maybeStartTracking = false;
                startedTracking = true;
                ((ViewGroup) host.getSheetTouchView()).requestDisallowInterceptTouchEvent(true);
            } else if (startedTracking) {
                if (host.useAccumulatedTranslation()) {
                    y += dy;
                    if (!canScrollUp) {
                        y = Math.max(y, 0);
                    }
                    containerView.setTranslationY(Math.max(y, 0));
                } else {
                    float translationY = containerView.getTranslationY() + dy;
                    if (translationY < 0) {
                        translationY = 0;
                    }
                    containerView.setTranslationY(translationY);
                }
                startedTrackingY = (int) ev.getY();
                host.onSwipeTranslationChanged();
            }
        } else if (ev == null || ev.getPointerId(0) == startedTrackingPointerId && (ev.getAction() == MotionEvent.ACTION_CANCEL || ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_POINTER_UP)) {
            if (velocityTracker == null) {
                velocityTracker = VelocityTracker.obtain();
            }
            velocityTracker.computeCurrentVelocity(1000);
            host.onScrollUpEnd(y);
            float translationY = containerView.getTranslationY();
            if (startedTracking || (host.useAccumulatedTranslation() ? y > 0 : translationY != 0)) {
                checkDismiss(velocityTracker.getXVelocity(), velocityTracker.getYVelocity());
            } else {
                maybeStartTracking = false;
            }
            startedTracking = false;
            if (velocityTracker != null) {
                velocityTracker.recycle();
                velocityTracker = null;
            }
            startedTrackingPointerId = -1;
        }
        return !intercept && maybeStartTracking || startedTracking || !host.canDismissWithSwipe();
    }

    public void checkDismiss(float velX, float velY) {
        View containerView = host.getSheetContainerView();
        float translationY = containerView.getTranslationY();
        boolean backAnimation = translationY < AndroidUtilities.getPixelsInCM(0.8f, false) && (velY < 3500 || Math.abs(velY) < Math.abs(velX)) || velY < 0 && Math.abs(velY) >= 3500;
        if (!backAnimation) {
            host.onSwipeDismiss();
        } else {
            currentAnimation = new AnimatorSet();
            if (host.needsSwipeBackInvalidator()) {
                ValueAnimator invalidateContainer = ValueAnimator.ofFloat(0, 1);
                invalidateContainer.addUpdateListener(a -> host.onSwipeTranslationChanged());
                currentAnimation.playTogether(
                        ObjectAnimator.ofFloat(containerView, View.TRANSLATION_Y, 0),
                        invalidateContainer
                );
            } else {
                currentAnimation.playTogether(ObjectAnimator.ofFloat(containerView, View.TRANSLATION_Y, 0));
            }
            currentAnimation.setDuration((int) (host.getSwipeBackDurationFactor() * (Math.max(0, translationY) / AndroidUtilities.getPixelsInCM(0.8f, false))));
            currentAnimation.setInterpolator(host.getSwipeBackInterpolator());
            currentAnimation.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (currentAnimation != null && currentAnimation.equals(animation)) {
                        currentAnimation = null;
                    }
                    NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.startAllHeavyOperations, 512);
                }
            });
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.stopAllHeavyOperations, 512);
            currentAnimation.start();
        }
    }

    public void cancelCurrentAnimation() {
        if (currentAnimation != null) {
            currentAnimation.cancel();
            currentAnimation = null;
        }
    }

    public void handleRequestDisallowInterceptTouchEvent() {
        if (maybeStartTracking && !startedTracking) {
            processTouchEvent(null, false);
        }
    }
}
