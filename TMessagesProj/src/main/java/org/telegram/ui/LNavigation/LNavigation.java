package org.telegram.ui.LNavigation;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import androidx.core.math.MathUtils;
import androidx.core.view.GestureDetectorCompat;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.viewpager.widget.ViewPager;

import com.exteragram.messenger.ExteraConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BaseNavigationLayout;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SeekBarView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LNavigation extends BaseNavigationLayout {
    private final static float SPRING_STIFFNESS = 1000f;
    private final static float SPRING_DAMPING_RATIO = 1f;
    private final static float SPRING_STIFFNESS_PREVIEW = 650f;
    private final static float SPRING_STIFFNESS_PREVIEW_OUT = 800f;
    private final static float SPRING_STIFFNESS_PREVIEW_EXPAND = 750f;
    private final static float SPRING_MULTIPLIER = 1000f;

    /**
     * Temp rect to calculate if it's ignored view
     */
    private Rect ignoreRect = new Rect();

    /**
     * Temp path for clipping
     */
    private Path path = new Path();

    /**
     * Darker paint
     */
    private Paint dimmPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /**
     * Current fragment stack
     */
    private List<BaseFragment> fragmentStack = new ArrayList<>();

    /**
     * Unmodifiable fragment stack for {@link LNavigation#getFragmentStack()}
     */
    private List<BaseFragment> unmodifiableFragmentStack = Collections.unmodifiableList(fragmentStack);

    /**
     * Currently running spring animation
     */
    private SpringAnimation currentSpringAnimation;

    /**
     * Overlay layout for containers like shared ActionBar
     */
    private FrameLayout overlayLayout;

    /**
     * Current swipe progress
     */
    private float swipeProgress;

    /**
     * Start scroll offset
     */
    private float startScroll;

    /**
     * Gesture detector for scroll
     */
    private GestureDetectorCompat gestureDetector;

    /**
     * If there's currently scroll in progress
     */
    private boolean isSwipeInProgress;

    /**
     * If swipe back should be disallowed
     */
    private boolean isSwipeDisallowed;

    /**
     * If set, should be canceled if trying to open another fragment
     */
    private Runnable delayedPresentAnimation;

    /**
     * Custom animation in progress
     */
    private AnimatorSet customAnimation;

    /**
     * Preview fragment's menu
     */
    private ActionBarPopupWindow.ActionBarPopupWindowLayout previewMenu;

    /**
     * A blurred snapshot of background fragment
     */
    private Bitmap blurredBackFragmentForPreview;

    /**
     * Snapshot of a small preview fragment
     */
    private Bitmap previewFragmentSnapshot;

    /**
     * Bounds of small preview fragment
     */
    private Rect previewFragmentRect = new Rect();

    /**
     * Preview expand progress
     */
    private float previewExpandProgress;

    /**
     * Paint for blurred snapshot
     */
    private Paint blurPaint = new Paint(Paint.DITHER_FLAG | Paint.ANTI_ALIAS_FLAG);

    /**
     * View that captured current touch input
     */
    private View touchCapturedView;

    /**
     * Callback after preview fragment is opened
     */
    private Runnable previewOpenCallback;

    /**
     * Flag that indicates that user can press button of the preview menu
     */
    private boolean allowToPressByHover;

    /**
     * Flag if menu hover should be allowed (Only first time opening preview)
     */
    private boolean isFirstHoverAllowed;

    private ValueAnimator themeAnimator;
    int animationIndex = -1;

    public LNavigation(@NonNull Context context) {
        this(context, null);
    }

    public LNavigation(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        pulledDialogs = new ArrayList<>();

        overlayLayout = new FrameLayout(context);
        addView(overlayLayout);

        dimmPaint.setColor(0x7a000000);
        setWillNotDraw(false);

        int touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        gestureDetector = new GestureDetectorCompat(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
                if (highlightActionButtons && !allowToPressByHover && isFirstHoverAllowed && isInPreviewMode() && (Math.abs(distanceX) >= touchSlop || Math.abs(distanceY) >= touchSlop) && !isSwipeInProgress && previewMenu != null) {
                    allowToPressByHover = true;
                }

                if (allowToPressByHover && previewMenu != null && (previewMenu.getSwipeBack() == null || previewMenu.getSwipeBack().isForegroundOpen())) {
                    for (int i = 0; i < previewMenu.getItemsCount(); ++i) {
                        ActionBarMenuSubItem button = (ActionBarMenuSubItem) previewMenu.getItemAt(i);
                        if (button != null) {
                            Drawable ripple = button.getBackground();
                            button.getGlobalVisibleRect(AndroidUtilities.rectTmp2);
                            boolean shouldBeEnabled = AndroidUtilities.rectTmp2.contains((int) e2.getX(), (int) e2.getY()), enabled = ripple.getState().length == 2;
                            if (shouldBeEnabled != enabled) {
                                ripple.setState(shouldBeEnabled ? new int[]{android.R.attr.state_pressed, android.R.attr.state_enabled} : new int[]{});
                                if (shouldBeEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                                    try {
                                        button.performHapticFeedback(HapticFeedbackConstants.TEXT_HANDLE_MOVE, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
                                    } catch (Exception ignore) {}
                                }
                            }
                        }
                    }
                }

                if (!isSwipeInProgress && !isSwipeDisallowed) {
                    if (Math.abs(distanceX) >= Math.abs(distanceY) * 1.5f && distanceX <= -touchSlop && !isIgnoredView(getForegroundView(), e2, ignoreRect) &&
                            getLastFragment() != null && getLastFragment().canBeginSlide() && getLastFragment().isSwipeBackEnabled(e2) && fragmentStack.size() >= 2 && !inActionMode &&
                            !isInPreviewMode()) {
                        isSwipeInProgress = true;

                        startScroll = swipeProgress - MathUtils.clamp((e2.getX() - e1.getX()) / getWidth(), 0, 1);

                        if (getParentActivity().getCurrentFocus() != null) {
                            AndroidUtilities.hideKeyboard(getParentActivity().getCurrentFocus());
                        }

                        if (getBackgroundView() != null) {
                            getBackgroundView().setVisibility(VISIBLE);
                        }
                        getLastFragment().prepareFragmentToSlide(true, true);
                        getLastFragment().onBeginSlide();
                        BaseFragment bgFragment = getBackgroundFragment();
                        if (bgFragment != null) {
                            bgFragment.setPaused(false);
                            bgFragment.prepareFragmentToSlide(false, true);
                            bgFragment.onBeginSlide();
                        }

                        MotionEvent e = MotionEvent.obtain(0, 0, MotionEvent.ACTION_CANCEL, 0, 0, 0);
                        for (int i = 0; i < getChildCount(); i++) {
                            getChildAt(i).dispatchTouchEvent(e);
                        }
                        e.recycle();

                        invalidateActionBars();
                    } else {
                        isSwipeDisallowed = true;
                    }
                }

                if (isSwipeInProgress) {
                    swipeProgress = MathUtils.clamp(startScroll + (e2.getX() - e1.getX()) / getWidth(), 0, 1);
                    invalidateTranslation();
                }
                return isSwipeInProgress;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (isSwipeInProgress) {
                    if (velocityX >= 800) {
                        closeLastFragment(true, false, velocityX / 15f);
                        clearTouchFlags();
                        return true;
                    }
                }
                return false;
            }
        });
        gestureDetector.setIsLongpressEnabled(false);

    }

    @Override
    public void addView(View child, int index, ViewGroup.LayoutParams params) {
        if (getChildCount() >= 3) {
            throw new IllegalStateException("LNavigation must have no more than 3 child views!");
        }

        super.addView(child, index, params);
    }

    @Override
    public void requestDisallowInterceptTouchEvent(boolean disallowIntercept) {
        super.requestDisallowInterceptTouchEvent(disallowIntercept);

        if (disallowIntercept && isSwipeInProgress) {
            isSwipeInProgress = false;
            onReleaseTouch();
        }
        isSwipeDisallowed = disallowIntercept;
    }

    private void animateReset() {
        BaseFragment fragment = getLastFragment();
        BaseFragment bgFragment = getBackgroundFragment();
        if (fragment == null) {
            return;
        }

        fragment.onTransitionAnimationStart(true, true);

        FloatValueHolder valueHolder = new FloatValueHolder(swipeProgress * SPRING_MULTIPLIER);
        currentSpringAnimation = new SpringAnimation(valueHolder)
                .setSpring(new SpringForce(0f)
                        .setStiffness(SPRING_STIFFNESS)
                        .setDampingRatio(SPRING_DAMPING_RATIO));
        currentSpringAnimation.addUpdateListener((animation, value, velocity) -> {
            swipeProgress = value / SPRING_MULTIPLIER;
            invalidateTranslation();
            fragment.onTransitionAnimationProgress(true, 1f - swipeProgress);
        });
        Runnable onEnd = ()->{
            fragment.onTransitionAnimationEnd(true, true);
            fragment.prepareFragmentToSlide(true, false);

            swipeProgress = 0f;
            invalidateTranslation();
            if (getBackgroundView() != null) {
                getBackgroundView().setVisibility(GONE);
            }

            fragment.onBecomeFullyVisible();
            if (bgFragment != null) {
                bgFragment.setPaused(true);
                bgFragment.onBecomeFullyHidden();
                bgFragment.prepareFragmentToSlide(false, false);
            }

            currentSpringAnimation = null;
            invalidateActionBars();
        };
        currentSpringAnimation.addEndListener((animation, canceled, value, velocity) -> {
            if (animation == currentSpringAnimation) {
                onEnd.run();
            }
        });
        if (swipeProgress != 0f) {
            currentSpringAnimation.start();
        } else {
            onEnd.run();
        }
    }

    private void invalidateActionBars() {
        if (getLastFragment() != null && getLastFragment().getActionBar() != null) {
            getLastFragment().getActionBar().invalidate();
        }
        if (getBackgroundFragment() != null && getBackgroundFragment().getActionBar() != null) {
            getBackgroundFragment().getActionBar().invalidate();
        }
    }

    private boolean processTouchEvent(MotionEvent ev) {
        int act = ev.getActionMasked();
        if (isTransitionAnimationInProgress()) {
            return true;
        }

        if (!gestureDetector.onTouchEvent(ev)) {
            switch (act) {
                case MotionEvent.ACTION_DOWN:
                    break;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_UP:
                    if (isFirstHoverAllowed && !allowToPressByHover) {
                        clearTouchFlags();
                    } else if (allowToPressByHover && previewMenu != null) {
                        for (int i = 0; i < previewMenu.getItemsCount(); ++i) {
                            ActionBarMenuSubItem button = (ActionBarMenuSubItem) previewMenu.getItemAt(i);
                            if (button != null) {
                                button.getGlobalVisibleRect(AndroidUtilities.rectTmp2);
                                boolean shouldBeEnabled = AndroidUtilities.rectTmp2.contains((int) ev.getX(), (int) ev.getY());
                                if (shouldBeEnabled) {
                                    button.performClick();
                                }
                            }
                        }

                        clearTouchFlags();
                    } else if (isSwipeInProgress) {
                        clearTouchFlags();
                        onReleaseTouch();
                    } else if (isSwipeDisallowed) {
                        clearTouchFlags();
                    }
                    return false;
            }
        }
        return isSwipeInProgress;
    }

    private void onReleaseTouch() {
        if (swipeProgress < 0.5f) {
            animateReset();
        } else {
            closeLastFragment(true, false);
        }
    }

    private void clearTouchFlags() {
        isSwipeDisallowed = false;
        isSwipeInProgress = false;
        allowToPressByHover = false;
        isFirstHoverAllowed = false;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        processTouchEvent(event);

        return true;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (processTouchEvent(ev) && touchCapturedView == null) {
            return true;
        }

        if (getChildCount() < 1) {
            return false;
        }

        if (getForegroundView() != null) {
            View capturedView = touchCapturedView;
            View fg = getForegroundView();
            ev.offsetLocation(-getPaddingLeft(), -getPaddingTop());
            boolean overlay = overlayLayout.dispatchTouchEvent(ev) || capturedView == overlayLayout;
            if (overlay) {
                if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                    touchCapturedView = overlayLayout;

                    MotionEvent e = MotionEvent.obtain(0, 0, MotionEvent.ACTION_CANCEL, 0, 0, 0);
                    for (int i = 0; i < getChildCount() - 1; i++) {
                        getChildAt(i).dispatchTouchEvent(e);
                    }
                    e.recycle();
                }
            }
            if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) {
                touchCapturedView = null;
            }
            if (overlay) {
                return true;
            }
            if (capturedView != null) {
                return capturedView.dispatchTouchEvent(ev) || ev.getActionMasked() == MotionEvent.ACTION_DOWN;
            }

            boolean foreground = fg.dispatchTouchEvent(ev);
            if (foreground) {
                if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                    touchCapturedView = fg;
                }
            }
            return foreground || ev.getActionMasked() == MotionEvent.ACTION_DOWN;
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean hasIntegratedBlurInPreview() {
        return true;
    }

    @Override
    public boolean presentFragment(NavigationParams params) {
        BaseFragment fragment = params.fragment;
        if (!params.isFromDelay && (fragment == null || checkTransitionAnimation() || delegate != null && params.checkPresentFromDelegate &&
                !delegate.needPresentFragment(this, params) || !fragment.onFragmentCreate() || delayedPresentAnimation != null)) {
            return false;
        }

        if (!fragmentStack.isEmpty() && getChildCount() < 2) {
            rebuildFragments(REBUILD_FLAG_REBUILD_LAST);
        }

        if (getParentActivity().getCurrentFocus() != null) {
            AndroidUtilities.hideKeyboard(getParentActivity().getCurrentFocus());
        }

        if (!params.isFromDelay) {
            fragment.setInPreviewMode(params.preview);
            if (previewMenu != null) {
                if (previewMenu.getParent() != null) {
                    ((ViewGroup) previewMenu.getParent()).removeView(previewMenu);
                }
            }
            previewMenu = params.menuView;
            fragment.setInMenuMode(previewMenu != null);
            fragment.setParentLayout(this);
        }
        boolean animate = params.preview || MessagesController.getGlobalMainSettings().getBoolean("view_animations", true) &&
                !params.noAnimation && (useAlphaAnimations || fragmentStack.size() >= 1);

        BaseFragment prevFragment = params.isFromDelay ? getBackgroundFragment() : getLastFragment();
        Runnable onFragmentOpened = ()->{
            if (params.removeLast && prevFragment != null) {
                removeFragmentFromStack(prevFragment);
            }
            invalidateActionBars();
        };
        if (animate) {
            if (!params.isFromDelay) {
                if (params.preview) {
                    View bgView = getForegroundView();
                    if (bgView != null) {
                        float scaleFactor = 8;
                        int w = (int) (bgView.getMeasuredWidth() / scaleFactor);
                        int h = (int) (bgView.getMeasuredHeight() / scaleFactor);
                        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                        Canvas canvas = new Canvas(bitmap);
                        canvas.scale(1.0f / scaleFactor, 1.0f / scaleFactor);
                        canvas.drawColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                        bgView.draw(canvas);
                        Utilities.stackBlurBitmap(bitmap, Math.max(8, Math.max(w, h) / 150));
                        blurredBackFragmentForPreview = bitmap;
                    }

                    if (getParent() != null) {
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    isFirstHoverAllowed = true;
                }

                FragmentHolderView holderView = onCreateHolderView(fragment);
                if (params.preview) {
                    MarginLayoutParams layoutParams = (MarginLayoutParams) holderView.getLayoutParams();
                    layoutParams.leftMargin = layoutParams.topMargin = layoutParams.rightMargin = layoutParams.bottomMargin = AndroidUtilities.dp(8);

                    if (previewMenu != null) {
                        previewMenu.measure(MeasureSpec.makeMeasureSpec(getWidth(), MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec((int) (getHeight() * 0.5f), MeasureSpec.AT_MOST));
                        layoutParams = (MarginLayoutParams) fragment.getFragmentView().getLayoutParams();
                        layoutParams.bottomMargin += AndroidUtilities.dp(8) + previewMenu.getMeasuredHeight();

                        if (LocaleController.isRTL) {
                            previewMenu.setTranslationX(getWidth() - previewMenu.getMeasuredWidth() - AndroidUtilities.dp(8));
                        } else {
                            previewMenu.setTranslationX(-AndroidUtilities.dp(8));
                        }
                        previewMenu.setTranslationY(getHeight() - AndroidUtilities.dp(24) - previewMenu.getMeasuredHeight());
                        holderView.addView(previewMenu, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT), 0, 0, 0, 8));
                    } else {
                        layoutParams.topMargin += AndroidUtilities.dp(52);
                    }

                    holderView.setOnClickListener(v -> finishPreviewFragment());
                }
                addView(holderView, getChildCount() - 1);
                fragmentStack.add(fragment);
                notifyFragmentStackChanged();
                fragment.setPaused(false);

                swipeProgress = 1f;
                invalidateTranslation();
            }

            if (fragment.needDelayOpenAnimation() && !params.delayDone) {
                AndroidUtilities.runOnUIThread(delayedPresentAnimation = ()->{
                    delayedPresentAnimation = null;

                    params.isFromDelay = true;
                    params.delayDone = true;
                    presentFragment(params);
                }, 200);
                return true;
            }

            fragment.onTransitionAnimationStart(true, false);
            if (prevFragment != null) {
                prevFragment.onTransitionAnimationStart(false, false);
            }

            customAnimation = fragment.onCustomTransitionAnimation(true, ()-> {
                customAnimation = null;
                fragment.onTransitionAnimationEnd(true, false);
                if (prevFragment != null) {
                    prevFragment.onTransitionAnimationEnd(false, false);
                }

                swipeProgress = 0f;
                invalidateTranslation();
                if (getBackgroundView() != null) {
                    getBackgroundView().setVisibility(GONE);
                }

                fragment.onBecomeFullyVisible();
                if (prevFragment != null) {
                    prevFragment.onBecomeFullyHidden();
                }
                onFragmentOpened.run();

            });
            if (customAnimation != null) {
                getForegroundView().setTranslationX(0);
                return true;
            }

            invalidateActionBars();
            FloatValueHolder valueHolder = new FloatValueHolder(SPRING_MULTIPLIER);
            currentSpringAnimation = new SpringAnimation(valueHolder)
                    .setSpring(new SpringForce(0f)
                            .setStiffness(params.preview ? SPRING_STIFFNESS_PREVIEW : SPRING_STIFFNESS)
                            .setDampingRatio(params.preview ? 0.6f : SPRING_DAMPING_RATIO));
            currentSpringAnimation.addUpdateListener((animation, value, velocity) -> {
                swipeProgress = value / SPRING_MULTIPLIER;
                invalidateTranslation();
                fragment.onTransitionAnimationProgress(true, 1f - swipeProgress);
            });
            currentSpringAnimation.addEndListener((animation, canceled, value, velocity) -> {
                if (animation == currentSpringAnimation) {
                    fragment.onTransitionAnimationEnd(true, false);
                    if (prevFragment != null) {
                        prevFragment.onTransitionAnimationEnd(false, false);
                    }

                    swipeProgress = 0f;
                    invalidateTranslation();
                    if (!params.preview && getBackgroundView() != null) {
                        getBackgroundView().setVisibility(GONE);
                    }

                    fragment.onBecomeFullyVisible();
                    if (prevFragment != null) {
                        prevFragment.onBecomeFullyHidden();
                        prevFragment.setPaused(true);
                    }
                    onFragmentOpened.run();

                    currentSpringAnimation = null;

                    if (params.preview && previewOpenCallback != null) {
                        previewOpenCallback.run();
                    }
                    previewOpenCallback = null;
                }
            });
            currentSpringAnimation.start();
        } else if (!params.preview) {
            if (fragment.needDelayOpenAnimation() && !params.delayDone && params.needDelayWithoutAnimation) {
                AndroidUtilities.runOnUIThread(delayedPresentAnimation = ()->{
                    delayedPresentAnimation = null;

                    params.isFromDelay = true;
                    params.delayDone = true;
                    presentFragment(params);
                }, 200);
                return true;
            }
            addFragmentToStack(fragment, -1, true);
            onFragmentOpened.run();
        }

        return true;
    }

    /**
     * Invalidates current fragment and action bar translation
     */
    private void invalidateTranslation() {
        if (useAlphaAnimations && fragmentStack.size() == 1) {
            backgroundView.setAlpha(1f - swipeProgress);
            setAlpha(1f - swipeProgress);
            return;
        }

        FragmentHolderView bgView = getBackgroundView();
        FragmentHolderView fgView = getForegroundView();

        boolean preview = isInPreviewMode();

        float widthNoPaddings = getWidth() - getPaddingLeft() - getPaddingRight();
        float heightNoPadding = getHeight() - getPaddingTop() - getPaddingBottom();
        if (preview) {
            if (bgView != null) {
                bgView.setTranslationX(0);
                bgView.invalidate();
            }
            if (fgView != null) {
                fgView.setPivotX(widthNoPaddings / 2f);
                fgView.setPivotY(heightNoPadding / 2f);

                fgView.setTranslationX(0);
                fgView.setTranslationY(0);

                float scale = 0.5f + (1f - swipeProgress) * 0.5f;
                fgView.setScaleX(scale);
                fgView.setScaleY(scale);
                fgView.setAlpha(1f - Math.max(swipeProgress, 0f));

                fgView.invalidate();
            }
        } else {
            if (bgView != null) {
                bgView.setTranslationX(-(1f - swipeProgress) * 0.35f * widthNoPaddings);
            }
            if (fgView != null) {
                fgView.setTranslationX(swipeProgress * widthNoPaddings);
            }
        }
        invalidate();

        try {
            if (bgView != null && fgView != null) {
                swipeProgress = MathUtils.clamp(swipeProgress, 0f, 1f);
                int navColor = ColorUtils.blendARGB(fgView.fragment.getNavigationBarColor(), bgView.fragment.getNavigationBarColor(), swipeProgress);
                getParentActivity().getWindow().setNavigationBarColor(navColor);
                AndroidUtilities.setLightNavigationBar(getParentActivity().getWindow(), AndroidUtilities.computePerceivedBrightness(navColor) > 0.721f);
            }
        } catch (Exception ignore) {}

        if (getLastFragment() != null) {
            getLastFragment().onSlideProgressFront(false, swipeProgress);
        }
        if (getBackgroundFragment() != null) {
            getBackgroundFragment().onSlideProgress(false, swipeProgress);
        }
    }

    private FragmentHolderView getForegroundView() {
        if (getChildCount() >= 2) {
            return (FragmentHolderView) getChildAt(getChildCount() >= 3 ? 1 : 0);
        }
        return null;
    }

    private FragmentHolderView getBackgroundView() {
        if (getChildCount() >= 3) {
            return (FragmentHolderView) getChildAt(0);
        }
        return null;
    }

    @Override
    public boolean checkTransitionAnimation() {
        return isTransitionAnimationInProgress();
    }

    @Override
    public boolean addFragmentToStack(BaseFragment fragment, int position) {
        return addFragmentToStack(fragment, position, false);
    }

    public boolean addFragmentToStack(BaseFragment fragment, int position, boolean fromPresent) {
        if (!fromPresent && (delegate != null && !delegate.needAddFragmentToStack(fragment, this) || !fragment.onFragmentCreate())) {
            return false;
        }
        if (!fragmentStack.isEmpty() && getChildCount() < 2) {
            rebuildFragments(REBUILD_FLAG_REBUILD_LAST);
        }
        fragment.setParentLayout(this);
        if (position < 0 || position >= fragmentStack.size()) {
            BaseFragment lastFragment = getLastFragment();
            if (lastFragment != null) {
                lastFragment.setPaused(true);
                lastFragment.onTransitionAnimationStart(false, true);
                lastFragment.onTransitionAnimationEnd(false, true);
                lastFragment.onBecomeFullyHidden();
            }

            fragmentStack.add(fragment);
            notifyFragmentStackChanged();

            FragmentHolderView holderView = onCreateHolderView(fragment);
            addView(holderView, getChildCount() - 1);

            if (position != INavigationLayout.FORCE_NOT_ATTACH_VIEW) {
                fragment.setPaused(false);
                fragment.onTransitionAnimationStart(true, false);
                fragment.onTransitionAnimationEnd(true, false);
                fragment.onBecomeFullyVisible();
            }

            if (getBackgroundView() != null) {
                getBackgroundView().setVisibility(GONE);
            }
            getForegroundView().setVisibility(VISIBLE);
        } else {
            fragmentStack.add(position, fragment);
            notifyFragmentStackChanged();

            if (position == fragmentStack.size() - 2) {
                FragmentHolderView holderView = onCreateHolderView(fragment);
                addView(holderView, getChildCount() - 2);
                getBackgroundView().setVisibility(GONE);
                getForegroundView().setVisibility(VISIBLE);
            }
        }
        invalidateTranslation();
        return true;
    }

    private FragmentHolderView onCreateHolderView(BaseFragment fragment) {
        FragmentHolderView holderView;
        if (getChildCount() >= 3) {
            holderView = getBackgroundView();
        } else {
            holderView = new FragmentHolderView(getContext());
        }
        holderView.setFragment(fragment);
        if (holderView.getParent() != null) {
            holderView.setVisibility(VISIBLE);
            removeView(holderView);
        }
        holderView.setOnClickListener(null);
        resetViewProperties(holderView);
        resetViewProperties(fragment.getFragmentView());
        if (fragment.getActionBar() != null) {
            fragment.getActionBar().setTitleOverlayText(titleOverlayText, titleOverlayTextId, overlayAction);
        }
        return holderView;
    }

    private void resetViewProperties(View v) {
        if (v == null) {
            return;
        }

        v.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        v.setAlpha(1f);
        v.setPivotX(0);
        v.setPivotY(0);
        v.setScaleX(1);
        v.setScaleY(1);
        v.setTranslationX(0);
        v.setTranslationY(0);
    }

    /**
     * Called to notify ImageLoader and listeners about fragments stack changed
     */
    private void notifyFragmentStackChanged() {
        if (onFragmentStackChangedListener != null) {
            onFragmentStackChangedListener.run();
        }
        if (useAlphaAnimations) {
            if (fragmentStack.isEmpty()) {
                setVisibility(GONE);
                backgroundView.setVisibility(GONE);
            } else {
                setVisibility(VISIBLE);
                backgroundView.setVisibility(VISIBLE);
            }
            if (drawerLayoutContainer != null) {
                drawerLayoutContainer.setAllowOpenDrawer(fragmentStack.isEmpty(), false);
            }
        }
        ImageLoader.getInstance().onFragmentStackChanged();
    }

    @Override
    public void removeFragmentFromStack(BaseFragment fragment, boolean immediate) {
        int i = fragmentStack.indexOf(fragment);
        if (i == -1) {
            return;
        }

        int wasSize = fragmentStack.size();

        fragment.setRemovingFromStack(true);
        fragment.onFragmentDestroy();
        fragment.setParentLayout(null);
        fragmentStack.remove(i);
        notifyFragmentStackChanged();

        if (i == wasSize - 1) {
            BaseFragment newLastFragment = getLastFragment();
            if (newLastFragment != null) {
                newLastFragment.setPaused(false);
                newLastFragment.onBecomeFullyVisible();
            }

            FragmentHolderView holderView = getForegroundView();
            if (holderView != null) {
                removeView(holderView);
                resetViewProperties(holderView);
            }

            if (getForegroundView() != null) {
                getForegroundView().setVisibility(VISIBLE);
            }

            if (fragmentStack.size() >= 2) {
                BaseFragment bgFragment = getBackgroundFragment();
                bgFragment.setParentLayout(this);
                if (holderView != null) {
                    holderView.setFragment(bgFragment);
                } else {
                    holderView = onCreateHolderView(bgFragment);
                }
                bgFragment.onBecomeFullyHidden();
                holderView.setVisibility(GONE);
                addView(holderView, getChildCount() - 2);
            }
        } else if (i == wasSize - 2) {
            FragmentHolderView holderView = getBackgroundView();
            if (holderView != null) {
                removeView(holderView);
                resetViewProperties(holderView);
            }

            if (fragmentStack.size() >= 2) {
                BaseFragment bgFragment = getBackgroundFragment();
                bgFragment.setParentLayout(this);
                if (holderView != null) {
                    holderView.setFragment(bgFragment);
                } else {
                    holderView = onCreateHolderView(bgFragment);
                }
                bgFragment.onBecomeFullyHidden();
                holderView.setVisibility(GONE);
                addView(holderView, getChildCount() - 2);
            }
        }

        invalidateTranslation();
    }

    @Override
    public List<BaseFragment> getFragmentStack() {
        return unmodifiableFragmentStack;
    }

    @Override
    public void setFragmentStack(List<BaseFragment> fragmentStack) {
        this.fragmentStack = fragmentStack;
        unmodifiableFragmentStack = Collections.unmodifiableList(fragmentStack);
    }

    @Override
    public void showLastFragment() {
        rebuildFragments(REBUILD_FLAG_REBUILD_LAST);
    }

    @Override
    public void rebuildFragments(int flags) {
        if (currentSpringAnimation != null && currentSpringAnimation.isRunning()) {
            currentSpringAnimation.addEndListener((animation, canceled, value, velocity) -> AndroidUtilities.runOnUIThread(()-> rebuildFragments(flags)));
            return;
        } else if (customAnimation != null && customAnimation.isRunning()) {
            customAnimation.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    AndroidUtilities.runOnUIThread(()-> rebuildFragments(flags));
                }
            });
            return;
        }
        if (fragmentStack.isEmpty()) {
            while (getChildCount() > 1) {
                removeViewAt(0);
            }
            return;
        }

        boolean rebuildLast = (flags & REBUILD_FLAG_REBUILD_LAST) != 0;
        boolean rebuildBeforeLast = (flags & REBUILD_FLAG_REBUILD_ONLY_LAST) == 0 || rebuildLast && (getBackgroundView() != null && getBackgroundView().fragment != getBackgroundFragment() || getForegroundView() != null && getForegroundView().fragment == getLastFragment());

        if (rebuildBeforeLast) {
            if (getChildCount() >= 3) {
                View child = getChildAt(0);
                if (child instanceof FragmentHolderView) {
                    ((FragmentHolderView) child).fragment.setPaused(true);
                }
                removeViewAt(0);
            }
        }
        if (rebuildLast) {
            if (getChildCount() >= 2) {
                View child = getChildAt(0);
                if (child instanceof FragmentHolderView) {
                    ((FragmentHolderView) child).fragment.setPaused(true);
                }
                removeViewAt(0);
            }
        }
        for (int i = rebuildBeforeLast ? 0 : fragmentStack.size() - 1; i < fragmentStack.size() - (rebuildLast ? 0 : 1); i++) {
            BaseFragment fragment = fragmentStack.get(i);
            fragment.clearViews();
            fragment.setParentLayout(this);
            FragmentHolderView holderView = new FragmentHolderView(getContext());
            holderView.setFragment(fragment);

            if (i >= fragmentStack.size() - 2) {
                addView(holderView, getChildCount() - 1);
            }
        }
        if (delegate != null) {
            delegate.onRebuildAllFragments(this, rebuildLast);
        }
        if (getLastFragment() != null) {
            getLastFragment().setPaused(false);
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (useAlphaAnimations) {
            canvas.save();
            path.rewind();
            AndroidUtilities.rectTmp.set(getPaddingLeft(), getPaddingTop(), getWidth() - getPaddingRight(), getHeight() - getPaddingBottom());
            path.addRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.dp(12), AndroidUtilities.dp(12), Path.Direction.CW);
            canvas.clipPath(path);
        }
        super.draw(canvas);

        if (!isInPreviewMode() && !(useAlphaAnimations && fragmentStack.size() <= 1) && (isSwipeInProgress() || isTransitionAnimationInProgress()) && swipeProgress != 0) {
            int top = getPaddingTop();
            int widthNoPaddings = getWidth() - getPaddingLeft() - getPaddingRight();
            dimmPaint.setAlpha((int) (0x7a * (1f - swipeProgress)));
            canvas.drawRect(getPaddingLeft(), top, widthNoPaddings * swipeProgress + getPaddingLeft(), getHeight() - getPaddingBottom(), dimmPaint);
        }
        if (useAlphaAnimations) {
            canvas.restore();
        }

        if (previewFragmentSnapshot != null) {
            canvas.save();
            path.rewind();
            AndroidUtilities.rectTmp.set(previewFragmentRect.left * (1f - previewExpandProgress), previewFragmentRect.top * (1f - previewExpandProgress), AndroidUtilities.lerp(previewFragmentRect.right, getWidth(), previewExpandProgress), AndroidUtilities.lerp(previewFragmentRect.bottom, getHeight(), previewExpandProgress));
            path.addRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.dp(8), AndroidUtilities.dp(8), Path.Direction.CW);
            canvas.clipPath(path);

            canvas.translate(previewFragmentRect.left * (1f - previewExpandProgress), previewFragmentRect.top * (1f - previewExpandProgress));
            canvas.scale(AndroidUtilities.lerp(1f, (float) getWidth() / previewFragmentRect.width(), previewExpandProgress), AndroidUtilities.lerp(1f, (float) getHeight() / previewFragmentRect.height(), previewExpandProgress));
            blurPaint.setAlpha((int) (0xFF * (1f - Math.min(1f, previewExpandProgress))));
            canvas.drawBitmap(previewFragmentSnapshot, 0, 0, blurPaint);
            canvas.restore();
        }

    }

    @Override
    public void resumeDelayedFragmentAnimation() {
        if (delayedPresentAnimation != null) {
            AndroidUtilities.cancelRunOnUIThread(delayedPresentAnimation);
            delayedPresentAnimation.run();
        }
    }

    @Override
    public void closeLastFragment(boolean animated, boolean forceNoAnimation) {
        closeLastFragment(animated, forceNoAnimation, 0);
    }

    public void closeLastFragment(boolean animated, boolean forceNoAnimation, float velocityX) {
        BaseFragment fragment = getLastFragment();
        if (fragment != null && fragment.closeLastFragment()) {
            return;
        }
        if (fragmentStack.isEmpty() || checkTransitionAnimation() || delegate != null && !delegate.needCloseLastFragment(this)) {
            return;
        }

        boolean animate = animated && !forceNoAnimation && MessagesController.getGlobalMainSettings().getBoolean("view_animations", true) && (useAlphaAnimations || fragmentStack.size() >= 2);
        if (animate) {
            AndroidUtilities.hideKeyboard(this);

            BaseFragment lastFragment = getLastFragment();

            BaseFragment newLastFragment = getBackgroundFragment();

            if (getBackgroundView() != null) {
                getBackgroundView().setVisibility(VISIBLE);
            }

            lastFragment.onTransitionAnimationStart(false, true);
            if (newLastFragment != null) {
                newLastFragment.setPaused(false);
            }

            if (swipeProgress == 0) {
                customAnimation = lastFragment.onCustomTransitionAnimation(false, () -> {
                    onCloseAnimationEnd(lastFragment, newLastFragment);

                    customAnimation = null;
                });
                if (customAnimation != null) {
                    getForegroundView().setTranslationX(0);
                    if (getBackgroundView() != null) {
                        getBackgroundView().setTranslationX(0);
                    }
                    return;
                }
            }

            FloatValueHolder valueHolder = new FloatValueHolder(swipeProgress * SPRING_MULTIPLIER);
            currentSpringAnimation = new SpringAnimation(valueHolder)
                    .setSpring(new SpringForce(SPRING_MULTIPLIER)
                            .setStiffness(isInPreviewMode() ? SPRING_STIFFNESS_PREVIEW_OUT : SPRING_STIFFNESS)
                            .setDampingRatio(SPRING_DAMPING_RATIO));
            if (velocityX != 0) {
                currentSpringAnimation.setStartVelocity(velocityX);
            }
            currentSpringAnimation.addUpdateListener((animation, value, velocity) -> {
                swipeProgress = value / SPRING_MULTIPLIER;
                invalidateTranslation();
                lastFragment.onTransitionAnimationProgress(false, swipeProgress);

                if (newLastFragment != null) {
                    lastFragment.onTransitionAnimationProgress(true, swipeProgress);
                }
            });
            currentSpringAnimation.addEndListener((animation, canceled, value, velocity) -> {
                if (animation == currentSpringAnimation) {
                    onCloseAnimationEnd(lastFragment, newLastFragment);

                    currentSpringAnimation = null;
                }
            });
            currentSpringAnimation.start();
        } else {
            swipeProgress = 0f;
            removeFragmentFromStack(getLastFragment());
        }
        getLastFragment().onFragmentClosed();
    }

    private void onCloseAnimationEnd(BaseFragment lastFragment, BaseFragment newLastFragment) {
        lastFragment.setPaused(true);
        lastFragment.setRemovingFromStack(true);
        lastFragment.onTransitionAnimationEnd(false, true);
        lastFragment.prepareFragmentToSlide(true, false);
        lastFragment.onBecomeFullyHidden();
        lastFragment.onFragmentDestroy();
        lastFragment.setParentLayout(null);
        fragmentStack.remove(lastFragment);
        notifyFragmentStackChanged();

        FragmentHolderView holderView = getForegroundView();
        if (holderView != null) {
            holderView.setFragment(null);
            removeView(holderView);
            resetViewProperties(holderView);
        }

        if (newLastFragment != null) {
            newLastFragment.prepareFragmentToSlide(false, false);
            newLastFragment.onTransitionAnimationEnd(true, true);
            newLastFragment.onBecomeFullyVisible();
        }

        if (fragmentStack.size() >= 2) {
            BaseFragment prevFragment = getBackgroundFragment();
            prevFragment.setParentLayout(this);

            if (holderView == null) {
                holderView = onCreateHolderView(prevFragment);
            } else {
                holderView.setFragment(prevFragment);
            }
            holderView.setVisibility(GONE);
            addView(holderView, getChildCount() - 2);
        }
        swipeProgress = 0f;
        invalidateTranslation();

        previewMenu = null;
        if (blurredBackFragmentForPreview != null) {
            blurredBackFragmentForPreview.recycle();
            blurredBackFragmentForPreview = null;
        }
        previewOpenCallback = null;
        invalidateActionBars();
    }

    @Override
    protected ActionBar getCurrentActionBar() {
        return getLastFragment() != null ? getLastFragment().getActionBar() : null;
    }

    @Override
    protected void cancelPendingThemeAnimation() {
        if (themeAnimator != null) {
            themeAnimator.cancel();
            themeAnimator = null;
        }
    }

    @Override
    protected boolean isThemePreviewActive() {
        return isInPreviewMode() || isPreviewOpenAnimationInProgress();
    }

    @Override
    protected boolean shouldClearAnimationProgressListenerOnEnd() {
        return false;
    }

    @Override
    protected void prepareFragmentsForThemeAnimation(int count) {
        boolean needRebuild = false;
        for (int i = 0; i < count; i++) {
            BaseFragment fragment = fragmentStack.get(i);
            fragment.clearViews();
            fragment.setParentLayout(this);

            if (i == fragmentStack.size() - 1) {
                if (getForegroundView() != null) {
                    getForegroundView().setFragment(fragment);
                } else {
                    needRebuild = true;
                }
            } else if (i == fragmentStack.size() - 2) {
                if (getBackgroundView() != null) {
                    getBackgroundView().setFragment(fragment);
                } else {
                    needRebuild = true;
                }
            }
        }
        if (needRebuild) {
            rebuildFragments(REBUILD_FLAG_REBUILD_LAST);
        }
    }

    @Override
    protected void startThemeAnimationAnimator(ThemeAnimationSettings settings) {
        int currentAccount = UserConfig.selectedAccount;
        animationIndex = NotificationCenter.getInstance(currentAccount).setAnimationInProgress(animationIndex, null);
        themeAnimator = ValueAnimator.ofFloat(0, 1).setDuration(settings.duration);
        themeAnimator.addUpdateListener(animation -> applyThemeAnimationValue((float) animation.getAnimatedValue()));
        themeAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                NotificationCenter.getInstance(currentAccount).onAnimationFinish(animationIndex);
                if (animation.equals(themeAnimator)) {
                    clearThemeAnimationState(false);
                    Theme.setAnimatingColor(false);
                    themeAnimator = null;
                    runAfterThemeAnimation(settings);
                }
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                if (animation.equals(themeAnimator)) {
                    clearThemeAnimationState(false);
                    Theme.setAnimatingColor(false);
                    themeAnimator = null;
                    runAfterThemeAnimation(settings);
                }
            }
        });
        themeAnimator.start();
    }

    @Override
    public boolean isTransitionAnimationInProgress() {
        return currentSpringAnimation != null || customAnimation != null;
    }

    @Override
    public boolean isInPassivePreviewMode() {
        return (isInPreviewMode() && previewMenu == null) || isTransitionAnimationInProgress();
    }

    @Override
    public boolean isInPreviewMode() {
        return getLastFragment() != null && getLastFragment().isInPreviewMode() || blurredBackFragmentForPreview != null;
    }

    @Override
    public boolean isPreviewOpenAnimationInProgress() {
        return isInPreviewMode() && isTransitionAnimationInProgress();
    }

    @Override
    protected boolean canMovePreviewFragment() {
        return isInPreviewMode() && previewMenu == null && !isTransitionAnimationInProgress() && getForegroundView() != null;
    }

    @Override
    protected View getPreviewTranslationView() {
        return getForegroundView();
    }

    @Override
    public void expandPreviewFragment() {
        if (!isInPreviewMode() || isTransitionAnimationInProgress() || fragmentStack.isEmpty()) {
            return;
        }

        try {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
        } catch (Exception ignored) {}

        BaseFragment fragment = getLastFragment();
        View bgView = getBackgroundView();
        View fgView = getForegroundView();
        View fragmentView = fragment.getFragmentView();
        previewFragmentRect.set(fragmentView.getLeft(), fragmentView.getTop(), fragmentView.getRight(), fragmentView.getBottom());
        previewFragmentSnapshot = AndroidUtilities.snapshotView(fgView);

        resetViewProperties(fgView);
        resetViewProperties(fragment.getFragmentView());
        fragment.setInPreviewMode(false);
        swipeProgress = 0f;
        invalidateTranslation();

        float fromMenuY;
        if (previewMenu != null) {
            fromMenuY = previewMenu.getTranslationY();
        } else {
            fromMenuY = 0;
        }

        FloatValueHolder valueHolder = new FloatValueHolder(0);
        currentSpringAnimation = new SpringAnimation(valueHolder)
                .setSpring(new SpringForce(SPRING_MULTIPLIER)
                        .setStiffness(SPRING_STIFFNESS_PREVIEW_EXPAND)
                        .setDampingRatio(0.6f));
        currentSpringAnimation.addUpdateListener((animation, value, velocity) -> {
            previewExpandProgress = value / SPRING_MULTIPLIER;
            bgView.invalidate();

            fgView.setPivotX(previewFragmentRect.centerX());
            fgView.setPivotY(previewFragmentRect.centerY());
            fgView.setScaleX(AndroidUtilities.lerp(previewFragmentRect.width() / (float) fgView.getWidth(), 1f, previewExpandProgress));
            fgView.setScaleY(AndroidUtilities.lerp(previewFragmentRect.height() / (float) fgView.getHeight(), 1f, previewExpandProgress));
            fgView.invalidate();

            if (previewMenu != null) {
                previewMenu.setTranslationY(AndroidUtilities.lerp(fromMenuY, getHeight(), previewExpandProgress));
            }

            invalidate();
        });
        currentSpringAnimation.addEndListener((animation, canceled, value, velocity) -> {
            if (animation == currentSpringAnimation) {
                currentSpringAnimation = null;
                fragment.onPreviewOpenAnimationEnd();

                previewFragmentSnapshot.recycle();
                previewFragmentSnapshot = null;

                if (blurredBackFragmentForPreview != null) {
                    blurredBackFragmentForPreview.recycle();
                    blurredBackFragmentForPreview = null;
                }

                if (previewMenu != null && previewMenu.getParent() != null) {
                    ((ViewGroup) previewMenu.getParent()).removeView(previewMenu);
                }
                previewMenu = null;
                previewOpenCallback = null;
                previewExpandProgress = 0;

                if (getBackgroundView() != null) {
                    getBackgroundView().setVisibility(GONE);
                }
            }
        });
        currentSpringAnimation.start();
    }

    @Override
    public void finishPreviewFragment() {
        if (isInPreviewMode()) {
            Runnable callback = () -> {
                if (delayedPresentAnimation != null) {
                    AndroidUtilities.cancelRunOnUIThread(delayedPresentAnimation);
                    delayedPresentAnimation = null;
                }

                closeLastFragment();
            };
            if (!isTransitionAnimationInProgress()) {
                callback.run();
            } else {
                previewOpenCallback = callback;
            }
        }
    }

    @Override
    public void setFragmentPanTranslationOffset(int offset) {
        FragmentHolderView holderView = getForegroundView();
        if (holderView != null) {
            holderView.setFragmentPanTranslationOffset(offset);
        }
    }

    @Override
    public FrameLayout getOverlayContainerView() {
        return overlayLayout;
    }

    @Override
    public float getCurrentPreviewFragmentAlpha() {
        return isInPreviewMode() ? getForegroundView().getAlpha() : 0f;
    }

    @Override
    protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        int index = indexOfChild(child);
        if (drawerLayoutContainer != null && drawerLayoutContainer.isDrawCurrentPreviewFragmentAbove() && isInPreviewMode() && index == 1) {
            drawerLayoutContainer.invalidate();
            return false;
        }

        boolean clipBackground = getChildCount() >= 3 && index == 0 && customAnimation == null && !isInPreviewMode();
        if (clipBackground) {
            canvas.save();
            AndroidUtilities.rectTmp.set(getPaddingLeft(), getPaddingTop(), getPaddingLeft() + (getWidth() - getPaddingLeft() - getPaddingRight()) * swipeProgress, getHeight() - getPaddingBottom());
            canvas.clipRect(AndroidUtilities.rectTmp);
        }
        if (index == 1 && isInPreviewMode()) {
            drawPreviewDrawables(canvas, (ViewGroup) child);
        }
        boolean draw = super.drawChild(canvas, child, drawingTime);
        if (index == 0 && isInPreviewMode() && blurredBackFragmentForPreview != null) {
            canvas.save();

            if (previewFragmentSnapshot != null) {
                blurPaint.setAlpha((int) (0xFF * (1f - Math.min(previewExpandProgress, 1f))));
            } else {
                blurPaint.setAlpha((int) (0xFF * (1f - Math.max(swipeProgress, 0f))));
            }

            canvas.scale(child.getWidth() / (float)blurredBackFragmentForPreview.getWidth(), child.getHeight() / (float)blurredBackFragmentForPreview.getHeight());
            canvas.drawBitmap(blurredBackFragmentForPreview, 0, 0, blurPaint);
            canvas.restore();
        }
        if (clipBackground) {
            canvas.restore();
        }
        return draw;
    }

    @Override
    public void drawCurrentPreviewFragment(Canvas canvas, Drawable foregroundDrawable) {
        if (isInPreviewMode()) {
            FragmentHolderView v = getForegroundView();
            drawPreviewDrawables(canvas, v);
            drawPreviewFragmentView(canvas, v, foregroundDrawable, () -> {
                MarginLayoutParams params = (MarginLayoutParams) v.getLayoutParams();
                canvas.translate(params.leftMargin, params.topMargin);
                path.rewind();
                AndroidUtilities.rectTmp.set(0, previewExpandProgress != 0 ? 0 : AndroidUtilities.statusBarHeight, v.getWidth(), v.getHeight());
                path.addRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.dp(8), AndroidUtilities.dp(8), Path.Direction.CW);
                canvas.clipPath(path);
            });
        }
    }

    private void drawPreviewDrawables(Canvas canvas, ViewGroup containerView) {
        View view = containerView.getChildAt(0);
        if (view != null) {
            MarginLayoutParams params = (MarginLayoutParams) containerView.getLayoutParams();

            float alpha = 1f - Math.max(swipeProgress, 0);
            if (previewFragmentSnapshot != null) {
                alpha = 1f - Math.min(previewExpandProgress, 1f);
            }
            canvas.drawColor(Color.argb((int)(0x2e * alpha), 0, 0, 0));
            if (previewMenu == null) {
                drawMoveUpDrawable(canvas, containerView, params.topMargin, (int) (alpha * 0xFF));
            }
        }
    }

    @Override
    public boolean isSwipeInProgress() {
        return isSwipeInProgress;
    }

    @Override
    public void onPause() {
        BaseFragment fragment = getLastFragment();
        if (fragment != null) {
            fragment.setPaused(true);
        }
    }

    @Override
    public void onResume() {
        BaseFragment fragment = getLastFragment();
        if (fragment != null) {
            fragment.setPaused(false);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);

        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        checkPreviewOrientation(width, height);
    }

    private final class FragmentHolderView extends FrameLayout {
        private BaseFragment fragment;
        private int fragmentPanTranslationOffset;
        private Paint backgroundPaint = new Paint();
        private int backgroundColor;

        public FragmentHolderView(@NonNull Context context) {
            super(context);
            setWillNotDraw(false);
        }

        public void invalidateBackgroundColor() {
            if (fragment == null || fragment.hasOwnBackground()) {
                setBackground(null);
            } else {
                setBackgroundColor(fragment.getThemedColor(Theme.key_windowBackgroundWhite));
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int height = MeasureSpec.getSize(heightMeasureSpec);

            int actionBarHeight = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child instanceof ActionBar) {
                    child.measure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                    actionBarHeight = child.getMeasuredHeight();
                }
            }
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (!(child instanceof ActionBar)) {
                    if (child.getFitsSystemWindows()) {
                        measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0);
                    } else {
                        measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, actionBarHeight);
                    }
                }
            }
            setMeasuredDimension(width, height);
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            int actionBarHeight = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child instanceof ActionBar) {
                    child.layout(0, 0, child.getMeasuredWidth(), child.getMeasuredHeight());
                    actionBarHeight = child.getMeasuredHeight();
                }
            }
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (!(child instanceof ActionBar)) {
                    FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) child.getLayoutParams();
                    if (child.getFitsSystemWindows()) {
                        child.layout(layoutParams.leftMargin, layoutParams.topMargin, layoutParams.leftMargin + child.getMeasuredWidth(), layoutParams.topMargin + child.getMeasuredHeight());
                    } else {
                        child.layout(layoutParams.leftMargin, layoutParams.topMargin + actionBarHeight, layoutParams.leftMargin + child.getMeasuredWidth(), layoutParams.topMargin + actionBarHeight + child.getMeasuredHeight());
                    }
                }
            }
        }

        public void setFragmentPanTranslationOffset(int fragmentPanTranslationOffset) {
            this.fragmentPanTranslationOffset = fragmentPanTranslationOffset;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (fragmentPanTranslationOffset != 0) {
                int color = Theme.getColor(Theme.key_windowBackgroundWhite);
                if (backgroundColor != color) {
                    backgroundPaint.setColor(backgroundColor = Theme.getColor(Theme.key_windowBackgroundWhite));
                }
                canvas.drawRect(0, getMeasuredHeight() - fragmentPanTranslationOffset - 3, getMeasuredWidth(), getMeasuredHeight(), backgroundPaint);
            }
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            super.dispatchDraw(canvas);
            fragment.drawOverlay(canvas, this);
        }

        @Override
        protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
            if (child instanceof ActionBar) {
                return super.drawChild(canvas, child, drawingTime);
            } else {
                int actionBarHeight = 0;
                int childCount = getChildCount();
                for (int i = 0; i < childCount; i++) {
                    View view = getChildAt(i);
                    if (view == child) {
                        continue;
                    }
                    if (view instanceof ActionBar && view.getVisibility() == VISIBLE) {
                        if (((ActionBar) view).getCastShadows()) {
                            actionBarHeight = (int) (view.getMeasuredHeight() * view.getScaleY());
                        }
                        break;
                    }
                }

                boolean clipRoundForeground = indexOfChild(child) == 0 && fragment.isInPreviewMode();
                if (clipRoundForeground) {
                    canvas.save();
                    path.rewind();
                    AndroidUtilities.rectTmp.set(child.getLeft(), child.getTop() + AndroidUtilities.statusBarHeight, child.getRight(), child.getBottom());
                    path.addRoundRect(AndroidUtilities.rectTmp, AndroidUtilities.dp(8), AndroidUtilities.dp(8), Path.Direction.CW);
                    canvas.clipPath(path);
                }
                boolean result = super.drawChild(canvas, child, drawingTime);
                if (clipRoundForeground) {
                    canvas.restore();
                }
                if (actionBarHeight != 0 && !ExteraConfig.disableDividers)
                    canvas.drawLine(0, actionBarHeight + 1, getMeasuredWidth(), actionBarHeight + 1, Theme.dividerPaint);
                return result;
            }
        }

        public void setFragment(BaseFragment fragment) {
            this.fragment = fragment;
            fragmentPanTranslationOffset = 0;
            invalidate();

            removeAllViews();

            if (fragment == null || getContext() == null) {
                invalidateBackgroundColor();
                return;
            }

            View v = fragment.getFragmentView();
            if (v == null) {
                v = fragment.createView(getContext());
                fragment.setFragmentView(v);
            }
            if (v != null && v.getParent() instanceof ViewGroup) {
                ((ViewGroup) v.getParent()).removeView(v);
            }
            if (!fragment.hasOwnBackground() && v.getBackground() == null) {
                v.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            }
            addView(v);

            if (removeActionBarExtraHeight) {
                fragment.getActionBar().setOccupyStatusBar(false);
            }
            if (fragment.getActionBar() != null && fragment.getActionBar().shouldAddToContainer()) {
                ViewGroup parent = (ViewGroup) fragment.getActionBar().getParent();
                if (parent != null) {
                    parent.removeView(fragment.getActionBar());
                }
                addView(fragment.getActionBar());
            }

            invalidateBackgroundColor();
        }
    }

    private boolean isIgnoredView(ViewGroup root, MotionEvent e, Rect rect) {
        if (root == null) return false;
        for (int i = 0; i < root.getChildCount(); i++) {
            View ch = root.getChildAt(i);
            if (isIgnoredView0(ch, e, rect)) {
                return true;
            }

            if (ch instanceof ViewGroup) {
                if (isIgnoredView((ViewGroup) ch, e, rect)) {
                    return true;
                }
            }
        }
        return isIgnoredView0(root, e, rect);
    }

    private boolean isIgnoredView0(View v, MotionEvent e, Rect rect) {
        v.getGlobalVisibleRect(rect);
        if (v.getVisibility() != View.VISIBLE || !rect.contains((int)e.getX(), (int)e.getY())) {
            return false;
        }

        if (v instanceof ViewPager) {
            ViewPager vp = (ViewPager) v;
            return vp.getCurrentItem() != 0;
        }

        return v.canScrollHorizontally(-1) || v instanceof SeekBarView;
    }
}
