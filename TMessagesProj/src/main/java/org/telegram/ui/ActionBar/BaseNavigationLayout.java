/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.ActionBar;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.BackButtonMenu;
import org.telegram.ui.Components.FloatingDebug.FloatingDebugController;
import org.telegram.ui.Components.FloatingDebug.FloatingDebugProvider;
import org.telegram.ui.Components.GroupCallPip;

import com.exteragram.messenger.ExteraConfig;

import java.util.ArrayList;
import java.util.List;

public abstract class BaseNavigationLayout extends FrameLayout implements INavigationLayout, FloatingDebugProvider {

    protected INavigationLayoutDelegate delegate;
    protected DrawerLayoutContainer drawerLayoutContainer;
    protected Runnable onFragmentStackChangedListener;
    protected boolean removeActionBarExtraHeight;
    protected boolean useAlphaAnimations;
    protected View backgroundView;
    protected List<BackButtonMenu.PulledDialog> pulledDialogs;
    public boolean highlightActionButtons = false;
    protected boolean inActionMode;
    private boolean inBubbleMode;
    private boolean wasPortrait;

    protected String titleOverlayText;
    protected int titleOverlayTextId;
    protected Runnable overlayAction;

    protected final StartColorsProvider startColorsProvider = new StartColorsProvider();
    public Theme.MessageDrawable messageDrawableOutStart;
    public Theme.MessageDrawable messageDrawableOutMediaStart;
    public ThemeAnimationSettings.onAnimationProgress animationProgressListener;
    protected final ArrayList<ArrayList<ThemeDescription>> themeAnimatorDescriptions = new ArrayList<>();
    protected final ArrayList<int[]> animateStartColors = new ArrayList<>();
    protected final ArrayList<int[]> animateEndColors = new ArrayList<>();
    protected final ArrayList<ThemeDescription.ThemeDescriptionDelegate> themeAnimatorDelegate = new ArrayList<>();
    protected ArrayList<ThemeDescription> presentingFragmentDescriptions;
    protected float themeAnimationValue;

    protected BaseNavigationLayout(Context context) {
        super(context);
    }

    protected BaseNavigationLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    protected abstract ActionBar getCurrentActionBar();

    @Override
    public void setDelegate(INavigationLayoutDelegate delegate) {
        this.delegate = delegate;
    }

    @Override
    public void setHighlightActionButtons(boolean highlightActionButtons) {
        this.highlightActionButtons = highlightActionButtons;
    }

    @Override
    public void setInBubbleMode(boolean value) {
        inBubbleMode = value;
    }

    @Override
    public boolean isInBubbleMode() {
        return inBubbleMode;
    }

    @Override
    public void setUseAlphaAnimations(boolean value) {
        useAlphaAnimations = value;
    }

    @Override
    public void setBackgroundView(View view) {
        backgroundView = view;
    }

    @Override
    public void setDrawerLayoutContainer(DrawerLayoutContainer layout) {
        drawerLayoutContainer = layout;
    }

    @Override
    public DrawerLayoutContainer getDrawerLayoutContainer() {
        return drawerLayoutContainer;
    }

    @Override
    public void setRemoveActionBarExtraHeight(boolean value) {
        removeActionBarExtraHeight = value;
    }

    @Override
    public void setFragmentStackChangedListener(Runnable onFragmentStackChanged) {
        this.onFragmentStackChangedListener = onFragmentStackChanged;
    }

    @Override
    public List<BackButtonMenu.PulledDialog> getPulledDialogs() {
        return pulledDialogs;
    }

    @Override
    public void setPulledDialogs(List<BackButtonMenu.PulledDialog> pulledDialogs) {
        this.pulledDialogs = pulledDialogs;
    }

    @Override
    public Theme.MessageDrawable getMessageDrawableOutStart() {
        return messageDrawableOutStart;
    }

    @Override
    public Theme.MessageDrawable getMessageDrawableOutMediaStart() {
        return messageDrawableOutMediaStart;
    }

    @Override
    public void setTitleOverlayText(String title, int titleId, Runnable action) {
        titleOverlayText = title;
        titleOverlayTextId = titleId;
        overlayAction = action;
        for (BaseFragment fragment : getFragmentStack()) {
            if (fragment.getActionBar() != null) {
                fragment.getActionBar().setTitleOverlayText(title, titleId, action);
            }
        }
    }

    @Override
    public void drawHeaderShadow(Canvas canvas, int alpha, int y) {
        int a = Theme.dividerPaint.getAlpha();
        if (alpha > a) alpha = a;
        Theme.dividerPaint.setAlpha(alpha);
        if (!ExteraConfig.disableDividers)
            canvas.drawLine(0, y, getMeasuredWidth(), y, Theme.dividerPaint);
        Theme.dividerPaint.setAlpha(a);
    }

    protected final void checkPreviewOrientation(int width, int height) {
        boolean isPortrait = height > width;
        if (wasPortrait != isPortrait && isInPreviewMode()) {
            finishPreviewFragment();
        }
        wasPortrait = isPortrait;
    }

    protected final void drawMoveUpDrawable(Canvas canvas, ViewGroup containerView, int baseY, int alpha) {
        int width = AndroidUtilities.dp(32), height = width / 2;
        int x = (getMeasuredWidth() - width) / 2;
        int y = (int) (baseY + containerView.getTranslationY() - AndroidUtilities.dp(12));
        if (alpha >= 0) {
            Theme.moveUpDrawable.setAlpha(alpha);
        }
        Theme.moveUpDrawable.setBounds(x, y, x + width, y + height);
        Theme.moveUpDrawable.draw(canvas);
    }

    protected final void drawPreviewFragmentView(Canvas canvas, ViewGroup v, Drawable foregroundDrawable, Runnable beforeDraw) {
        if (v.getAlpha() < 1f) {
            canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(), (int) (v.getAlpha() * 255), Canvas.ALL_SAVE_FLAG);
        } else {
            canvas.save();
        }
        canvas.concat(v.getMatrix());
        if (beforeDraw != null) {
            beforeDraw.run();
        }
        v.draw(canvas);
        if (foregroundDrawable != null) {
            final View child = v.getChildAt(0);
            if (child != null) {
                final MarginLayoutParams lp = (MarginLayoutParams) child.getLayoutParams();
                final Rect rect = new Rect();
                child.getLocalVisibleRect(rect);
                rect.offset(lp.leftMargin, lp.topMargin);
                rect.top += AndroidUtilities.statusBarHeight - 1;
                foregroundDrawable.setAlpha((int) (v.getAlpha() * 255));
                foregroundDrawable.setBounds(rect);
                foregroundDrawable.draw(canvas);
            }
        }
        canvas.restore();
    }

    @Override
    public void movePreviewFragment(float dy) {
        if (!canMovePreviewFragment()) {
            return;
        }
        View target = getPreviewTranslationView();
        if (target == null) {
            return;
        }
        float currentTranslation = target.getTranslationY();
        float nextTranslation = -dy;
        if (nextTranslation > 0) {
            nextTranslation = 0;
        } else if (nextTranslation < -AndroidUtilities.dp(60)) {
            nextTranslation = 0;
            expandPreviewFragment();
        }
        if (currentTranslation != nextTranslation) {
            target.setTranslationY(nextTranslation);
            invalidate();
        }
    }

    protected boolean canMovePreviewFragment() {
        return false;
    }

    protected View getPreviewTranslationView() {
        return null;
    }

    @Override
    public void onUserLeaveHint() {
        BaseFragment lastFragment = getLastFragment();
        if (lastFragment != null) {
            lastFragment.onUserLeaveHint();
        }
    }

    @Override
    public void onLowMemory() {
        for (BaseFragment fragment : getFragmentStack()) {
            fragment.onLowMemory();
        }
    }

    protected boolean isBackPressBlocked() {
        return false;
    }

    @Override
    public void onBackPressed() {
        if (isSwipeInProgress() || isBackPressBlocked() || checkTransitionAnimation() || getFragmentStack().isEmpty()) {
            return;
        }
        if (GroupCallPip.onBackPressed()) {
            return;
        }
        ActionBar actionBar = getCurrentActionBar();
        if (actionBar != null && !actionBar.isActionModeShowed() && actionBar.isSearchFieldVisible()) {
            actionBar.closeSearchField();
            return;
        }
        BaseFragment lastFragment = getLastFragment();
        if (lastFragment.onBackPressed()) {
            if (!getFragmentStack().isEmpty()) {
                closeLastFragment(true);
            }
        }
    }

    @Override
    public boolean extendActionMode(Menu menu) {
        BaseFragment lastFragment = getLastFragment();
        return lastFragment != null && lastFragment.extendActionMode(menu);
    }

    @Override
    public void onActionModeStarted(Object mode) {
        ActionBar actionBar = getCurrentActionBar();
        if (actionBar != null) {
            actionBar.setVisibility(GONE);
        }
        inActionMode = true;
    }

    @Override
    public void onActionModeFinished(Object mode) {
        ActionBar actionBar = getCurrentActionBar();
        if (actionBar != null) {
            actionBar.setVisibility(VISIBLE);
        }
        inActionMode = false;
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU && !checkTransitionAnimation() && !isSwipeInProgress() && getCurrentActionBar() != null) {
            getCurrentActionBar().onMenuButtonPressed();
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    public void startActivityForResult(Intent intent, int requestCode) {
        Activity parentActivity = getParentActivity();
        if (parentActivity == null) {
            return;
        }
        beforeStartActivityForResult();
        if (intent != null) {
            parentActivity.startActivityForResult(intent, requestCode);
        }
    }

    protected void beforeStartActivityForResult() {
    }

    @Override
    public List<FloatingDebugController.DebugItem> onGetDebugItems() {
        List<FloatingDebugController.DebugItem> items = new ArrayList<>();
        BaseFragment fragment = getLastFragment();
        if (fragment != null) {
            if (fragment instanceof FloatingDebugProvider) {
                items.addAll(((FloatingDebugProvider) fragment).onGetDebugItems());
            }
            observeDebugItemsFromView(items, fragment.getFragmentView());
        }
        addNavigationDebugItems(items);
        return items;
    }

    protected void addNavigationDebugItems(List<FloatingDebugController.DebugItem> items) {
    }

    private void observeDebugItemsFromView(List<FloatingDebugController.DebugItem> items, View v) {
        if (v instanceof FloatingDebugProvider) {
            items.addAll(((FloatingDebugProvider) v).onGetDebugItems());
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                observeDebugItemsFromView(items, vg.getChildAt(i));
            }
        }
    }

    protected final void addStartDescriptions(ArrayList<ThemeDescription> descriptions) {
        if (descriptions == null) {
            return;
        }
        themeAnimatorDescriptions.add(descriptions);
        int[] startColors = new int[descriptions.size()];
        animateStartColors.add(startColors);
        for (int a = 0, N = descriptions.size(); a < N; a++) {
            ThemeDescription description = descriptions.get(a);
            startColors[a] = description.getSetColor();
            ThemeDescription.ThemeDescriptionDelegate delegate = description.setDelegateDisabled();
            if (delegate != null && !themeAnimatorDelegate.contains(delegate)) {
                themeAnimatorDelegate.add(delegate);
            }
        }
    }

    protected final void addEndDescriptions(ArrayList<ThemeDescription> descriptions) {
        if (descriptions == null) {
            return;
        }
        int[] endColors = new int[descriptions.size()];
        animateEndColors.add(endColors);
        for (int a = 0, N = descriptions.size(); a < N; a++) {
            endColors[a] = descriptions.get(a).getSetColor();
        }
    }

    @Override
    public float getThemeAnimationValue() {
        return themeAnimationValue;
    }

    protected final void applyThemeAnimationValue(float value) {
        themeAnimationValue = value;
        for (int j = 0, N = themeAnimatorDescriptions.size(); j < N; j++) {
            ArrayList<ThemeDescription> descriptions = themeAnimatorDescriptions.get(j);
            int[] startColors = animateStartColors.get(j);
            int[] endColors = animateEndColors.get(j);
            int rE, gE, bE, aE, rS, gS, bS, aS, a, r, g, b;
            for (int i = 0, N2 = descriptions.size(); i < N2; i++) {
                rE = Color.red(endColors[i]);
                gE = Color.green(endColors[i]);
                bE = Color.blue(endColors[i]);
                aE = Color.alpha(endColors[i]);

                rS = Color.red(startColors[i]);
                gS = Color.green(startColors[i]);
                bS = Color.blue(startColors[i]);
                aS = Color.alpha(startColors[i]);

                a = Math.min(255, (int) (aS + (aE - aS) * value));
                r = Math.min(255, (int) (rS + (rE - rS) * value));
                g = Math.min(255, (int) (gS + (gE - gS) * value));
                b = Math.min(255, (int) (bS + (bE - bS) * value));
                int color = Color.argb(a, r, g, b);
                ThemeDescription description = descriptions.get(i);
                description.setAnimatedColor(color);
                description.setColor(color, false, false);
            }
        }
        for (int j = 0, N = themeAnimatorDelegate.size(); j < N; j++) {
            ThemeDescription.ThemeDescriptionDelegate delegate = themeAnimatorDelegate.get(j);
            if (delegate != null) {
                delegate.didSetColor();
                delegate.onAnimationProgress(value);
            }
        }
        if (presentingFragmentDescriptions != null) {
            for (int i = 0, N = presentingFragmentDescriptions.size(); i < N; i++) {
                ThemeDescription description = presentingFragmentDescriptions.get(i);
                int key = description.getCurrentKey();
                description.setColor(Theme.getColor(key), false, false);
            }
        }
        if (animationProgressListener != null) {
            animationProgressListener.setProgress(value);
        }
        if (delegate != null) {
            delegate.onThemeProgress(value);
        }
    }

    protected final void clearThemeAnimationState(boolean clearAnimationProgressListener) {
        themeAnimatorDescriptions.clear();
        animateStartColors.clear();
        animateEndColors.clear();
        themeAnimatorDelegate.clear();
        presentingFragmentDescriptions = null;
        if (clearAnimationProgressListener) {
            animationProgressListener = null;
        }
    }

    protected final void runAfterThemeAnimation(ThemeAnimationSettings settings) {
        if (settings.afterAnimationRunnable != null) {
            settings.afterAnimationRunnable.run();
        }
    }

    protected boolean tryDeferThemeAnimation(ThemeAnimationSettings settings, Runnable onDone) {
        return false;
    }

    protected void cancelPendingThemeAnimation() {
    }

    protected abstract boolean isThemePreviewActive();

    protected abstract void prepareFragmentsForThemeAnimation(int count);

    protected boolean shouldClearAnimationProgressListenerOnEnd() {
        return true;
    }

    protected abstract void startThemeAnimationAnimator(ThemeAnimationSettings settings);

    @Override
    public void animateThemedValues(ThemeAnimationSettings settings, Runnable onDone) {
        if (tryDeferThemeAnimation(settings, onDone)) {
            return;
        }
        cancelPendingThemeAnimation();
        final int fragmentCount = settings.onlyTopFragment ? 1 : getFragmentStack().size();
        Runnable next = () -> {
            boolean startAnimation = false;
            for (int i = 0; i < fragmentCount; i++) {
                BaseFragment fragment;
                if (i == 0) {
                    fragment = getLastFragment();
                } else {
                    if (!isThemePreviewActive() || getFragmentStack().size() <= 1) {
                        continue;
                    }
                    fragment = getFragmentStack().get(getFragmentStack().size() - 2);
                }
                if (fragment != null) {
                    startAnimation = true;
                    if (settings.resourcesProvider != null) {
                        if (messageDrawableOutStart == null) {
                            messageDrawableOutStart = new Theme.MessageDrawable(Theme.MessageDrawable.TYPE_TEXT, true, false, startColorsProvider);
                            messageDrawableOutStart.isCrossfadeBackground = true;
                            messageDrawableOutMediaStart = new Theme.MessageDrawable(Theme.MessageDrawable.TYPE_MEDIA, true, false, startColorsProvider);
                            messageDrawableOutMediaStart.isCrossfadeBackground = true;
                        }
                        startColorsProvider.saveColors(settings.resourcesProvider);
                    }
                    ArrayList<ThemeDescription> descriptions = fragment.getThemeDescriptions();
                    addStartDescriptions(descriptions);
                    if (fragment.getVisibleDialog() instanceof BottomSheet) {
                        BottomSheet sheet = (BottomSheet) fragment.getVisibleDialog();
                        addStartDescriptions(sheet.getThemeDescriptions());
                    } else if (fragment.getVisibleDialog() instanceof AlertDialog) {
                        AlertDialog dialog = (AlertDialog) fragment.getVisibleDialog();
                        addStartDescriptions(dialog.getThemeDescriptions());
                    }
                    if (i == 0) {
                        if (settings.afterStartDescriptionsAddedRunnable != null) {
                            settings.afterStartDescriptionsAddedRunnable.run();
                        }
                    }
                    addEndDescriptions(descriptions);
                    if (fragment.getVisibleDialog() instanceof BottomSheet) {
                        addEndDescriptions(((BottomSheet) fragment.getVisibleDialog()).getThemeDescriptions());
                    } else if (fragment.getVisibleDialog() instanceof AlertDialog) {
                        addEndDescriptions(((AlertDialog) fragment.getVisibleDialog()).getThemeDescriptions());
                    }
                }
            }
            if (startAnimation) {
                if (!settings.onlyTopFragment) {
                    int count = getFragmentStack().size() - (isThemePreviewActive() ? 2 : 1);
                    prepareFragmentsForThemeAnimation(count);
                }
                if (settings.instant) {
                    applyThemeAnimationValue(1.0f);
                    clearThemeAnimationState(shouldClearAnimationProgressListenerOnEnd());
                    if (settings.afterAnimationRunnable != null) {
                        settings.afterAnimationRunnable.run();
                    }
                    if (onDone != null) {
                        onDone.run();
                    }
                    return;
                }
                Theme.setAnimatingColor(true);
                applyThemeAnimationValue(0f);
                if (settings.beforeAnimationRunnable != null) {
                    settings.beforeAnimationRunnable.run();
                }
                animationProgressListener = settings.animationProgress;
                if (animationProgressListener != null) {
                    animationProgressListener.setProgress(0);
                }
                startThemeAnimationAnimator(settings);
            }
            if (onDone != null) {
                onDone.run();
            }
        };
        if (fragmentCount >= 1 && settings.applyTheme) {
            if (settings.accentId != -1 && settings.theme != null) {
                settings.theme.setCurrentAccentId(settings.accentId);
                Theme.saveThemeAccents(settings.theme, true, false, true, false);
            }
            if (onDone == null) {
                Theme.applyTheme(settings.theme, settings.nightTheme);
                next.run();
            } else {
                Theme.applyThemeInBackground(settings.theme, settings.nightTheme, () -> AndroidUtilities.runOnUIThread(next));
            }
        } else {
            next.run();
        }
    }
}
