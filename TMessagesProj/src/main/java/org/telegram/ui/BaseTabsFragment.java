package org.telegram.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.LinearLayoutManager;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.ScrollSlidingTextTabStrip;
import org.telegram.ui.Components.TabsAnimationHelper;

public abstract class BaseTabsFragment extends BaseFragment implements ScrollSlidingTextTabStrip.ScrollSlidingTabStripDelegate {

    protected static class ViewPage extends FrameLayout {
        protected BaseFragment parentFragment;
        protected FrameLayout fragmentView;
        protected ActionBar actionBar;
        protected RecyclerListView listView;
        protected RecyclerListView listView2;
        protected int selectedType;

        public ViewPage(Context context) {
            super(context);
        }
    }

    protected Paint backgroundPaint = new Paint();
    protected ScrollSlidingTextTabStrip scrollSlidingTextTabStrip;
    protected ViewPage[] viewPages = new ViewPage[2];
    protected AnimatorSet tabsAnimation;
    protected boolean tabsAnimationInProgress;
    protected boolean animatingForward;
    protected boolean backAnimation;
    protected int maximumVelocity;
    protected static final Interpolator interpolator = t -> {
        --t;
        return t * t * t * t * t + 1.0F;
    };

    protected boolean swipeBackEnabled = true;

    private int startedTrackingPointerId;
    private boolean startedTracking;
    private boolean maybeStartTracking;
    private int startedTrackingX;
    private int startedTrackingY;
    private VelocityTracker velocityTracker;

    protected void initSwipeVelocity(Context context) {
        maximumVelocity = ViewConfiguration.get(context).getScaledMaximumFlingVelocity();
    }

    protected ViewPage createViewPage(Context context) {
        return new ViewPage(context) {
            @Override
            public void setTranslationX(float translationX) {
                super.setTranslationX(translationX);
                if (tabsAnimationInProgress) {
                    if (viewPages[0] == this) {
                        float scrollProgress = Math.abs(viewPages[0].getTranslationX()) / (float) viewPages[0].getMeasuredWidth();
                        scrollSlidingTextTabStrip.selectTabWithId(viewPages[1].selectedType, scrollProgress);
                    }
                }
            }
        };
    }

    @Override
    public void onPageSelected(int id, boolean forward) {
        if (viewPages[0].selectedType == id) {
            return;
        }
        swipeBackEnabled = id == scrollSlidingTextTabStrip.getFirstTabId();
        viewPages[1].selectedType = id;
        viewPages[1].setVisibility(View.VISIBLE);
        switchToCurrentSelectedMode(true);
        animatingForward = forward;
        onTabPageSelected(id);
    }

    protected void onTabPageSelected(int id) {

    }

    @Override
    public void onPageScrolled(float progress) {
        if (progress == 1 && viewPages[1].getVisibility() != View.VISIBLE) {
            return;
        }
        if (animatingForward) {
            viewPages[0].setTranslationX(-progress * viewPages[0].getMeasuredWidth());
            viewPages[1].setTranslationX(viewPages[0].getMeasuredWidth() - progress * viewPages[0].getMeasuredWidth());
        } else {
            viewPages[0].setTranslationX(progress * viewPages[0].getMeasuredWidth());
            viewPages[1].setTranslationX(progress * viewPages[0].getMeasuredWidth() - viewPages[0].getMeasuredWidth());
        }
        if (progress == 1) {
            ViewPage tempPage = viewPages[0];
            viewPages[0] = viewPages[1];
            viewPages[1] = tempPage;
            viewPages[1].setVisibility(View.GONE);
        }
    }

    private boolean prepareForMoving(MotionEvent ev, boolean forward, View layout) {
        int id = scrollSlidingTextTabStrip.getNextPageId(forward);
        if (id < 0) {
            return false;
        }
        layout.getParent().requestDisallowInterceptTouchEvent(true);
        maybeStartTracking = false;
        startedTracking = true;
        startedTrackingX = (int) ev.getX();
        actionBar.setEnabled(false);
        scrollSlidingTextTabStrip.setEnabled(false);
        viewPages[1].selectedType = id;
        viewPages[1].setVisibility(View.VISIBLE);
        animatingForward = forward;
        switchToCurrentSelectedMode(true);
        if (forward) {
            viewPages[1].setTranslationX(viewPages[0].getMeasuredWidth());
        } else {
            viewPages[1].setTranslationX(-viewPages[0].getMeasuredWidth());
        }
        return true;
    }

    protected boolean checkTabsAnimationInProgress() {
        int state = TabsAnimationHelper.checkTabsAnimationInProgress(viewPages, tabsAnimationInProgress, backAnimation, animatingForward);
        if (state == TabsAnimationHelper.STATE_CANCELLED) {
            if (tabsAnimation != null) {
                tabsAnimation.cancel();
                tabsAnimation = null;
            }
            tabsAnimationInProgress = false;
        }
        return state == TabsAnimationHelper.STATE_IN_PROGRESS;
    }

    protected boolean interceptTouchEvent(MotionEvent ev, View layout) {
        return checkTabsAnimationInProgress() || scrollSlidingTextTabStrip.isAnimatingIndicator() || handleTouchEvent(ev, layout);
    }

    protected boolean handleTouchEvent(MotionEvent ev, View layout) {
        if (!parentLayout.checkTransitionAnimation() && !checkTabsAnimationInProgress()) {
            if (ev != null) {
                if (velocityTracker == null) {
                    velocityTracker = VelocityTracker.obtain();
                }
                velocityTracker.addMovement(ev);
            }
            if (ev != null && ev.getAction() == MotionEvent.ACTION_DOWN && !startedTracking && !maybeStartTracking) {
                startedTrackingPointerId = ev.getPointerId(0);
                maybeStartTracking = true;
                startedTrackingX = (int) ev.getX();
                startedTrackingY = (int) ev.getY();
                velocityTracker.clear();
            } else if (ev != null && ev.getAction() == MotionEvent.ACTION_MOVE && ev.getPointerId(0) == startedTrackingPointerId) {
                int dx = (int) (ev.getX() - startedTrackingX);
                int dy = Math.abs((int) ev.getY() - startedTrackingY);
                if (startedTracking && (animatingForward && dx > 0 || !animatingForward && dx < 0)) {
                    if (!prepareForMoving(ev, dx < 0, layout)) {
                        maybeStartTracking = true;
                        startedTracking = false;
                        viewPages[0].setTranslationX(0);
                        viewPages[1].setTranslationX(animatingForward ? viewPages[0].getMeasuredWidth() : -viewPages[0].getMeasuredWidth());
                        scrollSlidingTextTabStrip.selectTabWithId(viewPages[1].selectedType, 0);
                    }
                }
                if (maybeStartTracking && !startedTracking) {
                    float touchSlop = AndroidUtilities.getPixelsInCM(0.3f, true);
                    if (Math.abs(dx) >= touchSlop && Math.abs(dx) > dy) {
                        prepareForMoving(ev, dx < 0, layout);
                    }
                } else if (startedTracking) {
                    viewPages[0].setTranslationX(dx);
                    if (animatingForward) {
                        viewPages[1].setTranslationX(viewPages[0].getMeasuredWidth() + dx);
                    } else {
                        viewPages[1].setTranslationX(dx - viewPages[0].getMeasuredWidth());
                    }
                    float scrollProgress = Math.abs(dx) / (float) viewPages[0].getMeasuredWidth();
                    scrollSlidingTextTabStrip.selectTabWithId(viewPages[1].selectedType, scrollProgress);
                }
            } else if (ev == null || ev.getPointerId(0) == startedTrackingPointerId && (ev.getAction() == MotionEvent.ACTION_CANCEL || ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_POINTER_UP)) {
                velocityTracker.computeCurrentVelocity(1000, maximumVelocity);
                float velX;
                float velY;
                if (ev != null && ev.getAction() != MotionEvent.ACTION_CANCEL) {
                    velX = velocityTracker.getXVelocity();
                    velY = velocityTracker.getYVelocity();
                    if (!startedTracking) {
                        if (Math.abs(velX) >= 3000 && Math.abs(velX) > Math.abs(velY)) {
                            prepareForMoving(ev, velX < 0, layout);
                        }
                    }
                } else {
                    velX = 0;
                    velY = 0;
                }
                if (startedTracking) {
                    float x = viewPages[0].getX();
                    tabsAnimation = new AnimatorSet();
                    backAnimation = Math.abs(x) < viewPages[0].getMeasuredWidth() / 3.0f && (Math.abs(velX) < 3500 || Math.abs(velX) < Math.abs(velY));
                    float dx;
                    if (backAnimation) {
                        dx = Math.abs(x);
                        if (animatingForward) {
                            tabsAnimation.playTogether(
                                    ObjectAnimator.ofFloat(viewPages[0], View.TRANSLATION_X, 0),
                                    ObjectAnimator.ofFloat(viewPages[1], View.TRANSLATION_X, viewPages[1].getMeasuredWidth())
                            );
                        } else {
                            tabsAnimation.playTogether(
                                    ObjectAnimator.ofFloat(viewPages[0], View.TRANSLATION_X, 0),
                                    ObjectAnimator.ofFloat(viewPages[1], View.TRANSLATION_X, -viewPages[1].getMeasuredWidth())
                            );
                        }
                    } else {
                        dx = viewPages[0].getMeasuredWidth() - Math.abs(x);
                        if (animatingForward) {
                            tabsAnimation.playTogether(
                                    ObjectAnimator.ofFloat(viewPages[0], View.TRANSLATION_X, -viewPages[0].getMeasuredWidth()),
                                    ObjectAnimator.ofFloat(viewPages[1], View.TRANSLATION_X, 0)
                            );
                        } else {
                            tabsAnimation.playTogether(
                                    ObjectAnimator.ofFloat(viewPages[0], View.TRANSLATION_X, viewPages[0].getMeasuredWidth()),
                                    ObjectAnimator.ofFloat(viewPages[1], View.TRANSLATION_X, 0)
                            );
                        }
                    }
                    tabsAnimation.setInterpolator(interpolator);

                    int width = layout.getMeasuredWidth();
                    int halfWidth = width / 2;
                    float distanceRatio = Math.min(1.0f, 1.0f * dx / (float) width);
                    float distance = (float) halfWidth + (float) halfWidth * AndroidUtilities.distanceInfluenceForSnapDuration(distanceRatio);
                    velX = Math.abs(velX);
                    int duration;
                    if (velX > 0) {
                        duration = 4 * Math.round(1000.0f * Math.abs(distance / velX));
                    } else {
                        float pageDelta = dx / layout.getMeasuredWidth();
                        duration = (int) ((pageDelta + 1.0f) * 100.0f);
                    }
                    duration = Math.max(150, Math.min(duration, 600));

                    tabsAnimation.setDuration(duration);
                    tabsAnimation.addListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animator) {
                            tabsAnimation = null;
                            if (backAnimation) {
                                viewPages[1].setVisibility(View.GONE);
                            } else {
                                ViewPage tempPage = viewPages[0];
                                viewPages[0] = viewPages[1];
                                viewPages[1] = tempPage;
                                viewPages[1].setVisibility(View.GONE);
                                swipeBackEnabled = viewPages[0].selectedType == scrollSlidingTextTabStrip.getFirstTabId();
                                scrollSlidingTextTabStrip.selectTabWithId(viewPages[0].selectedType, 1.0f);
                            }
                            tabsAnimationInProgress = false;
                            maybeStartTracking = false;
                            startedTracking = false;
                            actionBar.setEnabled(true);
                            scrollSlidingTextTabStrip.setEnabled(true);
                        }
                    });
                    tabsAnimation.start();
                    tabsAnimationInProgress = true;
                    startedTracking = false;
                } else {
                    maybeStartTracking = false;
                    actionBar.setEnabled(true);
                    scrollSlidingTextTabStrip.setEnabled(true);
                }
                if (velocityTracker != null) {
                    velocityTracker.recycle();
                    velocityTracker = null;
                }
            }
            return startedTracking;
        }
        return false;
    }

    protected void updateTabs(String firstTitle, String secondTitle) {
        if (scrollSlidingTextTabStrip == null) {
            return;
        }
        scrollSlidingTextTabStrip.addTextTab(0, firstTitle);
        scrollSlidingTextTabStrip.addTextTab(1, secondTitle);
        scrollSlidingTextTabStrip.setVisibility(View.VISIBLE);
        actionBar.setExtraHeight(AndroidUtilities.dp(44));
        int id = scrollSlidingTextTabStrip.getCurrentTabId();
        if (id >= 0) {
            viewPages[0].selectedType = id;
        }
        scrollSlidingTextTabStrip.finishAddingTabs();
    }

    protected void switchToCurrentSelectedMode(boolean animated) {
        for (int a = 0; a < viewPages.length; a++) {
            viewPages[a].listView.stopScroll();
            if (viewPages[a].listView2 != null) {
                viewPages[a].listView2.stopScroll();
            }
        }
        int a = animated ? 1 : 0;
        for (int i = 0; i < 2; i++) {
            RecyclerListView listView = i == 0 ? viewPages[a].listView : viewPages[a].listView2;
            if (listView == null) {
                continue;
            }
            listView.setPinnedHeaderShadowDrawable(null);
            if (actionBar.getTranslationY() != 0) {
                LinearLayoutManager layoutManager = (LinearLayoutManager) listView.getLayoutManager();
                layoutManager.scrollToPositionWithOffset(0, (int) actionBar.getTranslationY());
            }
        }
    }

    protected void setScrollY(float value) {
        actionBar.setTranslationY(value);
        for (int a = 0; a < viewPages.length; a++) {
            viewPages[a].listView.setPinnedSectionOffsetY((int) value);
            if (viewPages[a].listView2 != null) {
                viewPages[a].listView2.setPinnedSectionOffsetY((int) value);
            }
        }
        fragmentView.invalidate();
    }

    @Override
    public boolean isSwipeBackEnabled(MotionEvent event) {
        return swipeBackEnabled;
    }
}
