package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.view.View;

/**
 * Shared animation/visibility controller for the avatar loading spinner used in
 * profile/avatar editors.
 */
public class AvatarProgressController {

    /** Fades the primary view (e.g. avatar editor) out and the progress view in. */
    public static final int MODE_EDITOR = 0;
    /** Shows the primary overlay together with the progress view. */
    public static final int MODE_OVERLAY = 1;
    /** Shows only the progress view. */
    public static final int MODE_PROGRESS = 2;

    private final View primaryView;
    private final View progressView;
    private final int mode;
    private AnimatorSet animation;

    public AvatarProgressController(View primaryView, View progressView, int mode) {
        this.primaryView = primaryView;
        this.progressView = progressView;
        this.mode = mode;
    }

    public void show(boolean show, boolean animated) {
        if (progressView == null || (mode != MODE_PROGRESS && primaryView == null)) {
            return;
        }
        if (animation != null) {
            animation.removeAllListeners();
            animation.cancel();
            animation = null;
        }
        if (animated) {
            animation = new AnimatorSet();
            if (show) {
                progressView.setVisibility(View.VISIBLE);
                if (mode == MODE_EDITOR) {
                    animation.playTogether(ObjectAnimator.ofFloat(primaryView, View.ALPHA, 0.0f),
                            ObjectAnimator.ofFloat(progressView, View.ALPHA, 1.0f));
                } else if (mode == MODE_OVERLAY) {
                    primaryView.setVisibility(View.VISIBLE);
                    animation.playTogether(ObjectAnimator.ofFloat(progressView, View.ALPHA, 1.0f),
                            ObjectAnimator.ofFloat(primaryView, View.ALPHA, 1.0f));
                } else {
                    animation.playTogether(ObjectAnimator.ofFloat(progressView, View.ALPHA, 1.0f));
                }
            } else {
                if (mode == MODE_EDITOR) {
                    if (primaryView.getVisibility() != View.VISIBLE) {
                        primaryView.setAlpha(0.0f);
                    }
                    primaryView.setVisibility(View.VISIBLE);
                    animation.playTogether(ObjectAnimator.ofFloat(primaryView, View.ALPHA, 1.0f),
                            ObjectAnimator.ofFloat(progressView, View.ALPHA, 0.0f));
                } else if (mode == MODE_OVERLAY) {
                    animation.playTogether(ObjectAnimator.ofFloat(progressView, View.ALPHA, 0.0f),
                            ObjectAnimator.ofFloat(primaryView, View.ALPHA, 0.0f));
                } else {
                    animation.playTogether(ObjectAnimator.ofFloat(progressView, View.ALPHA, 0.0f));
                }
            }
            animation.setDuration(180);
            animation.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animator) {
                    if (animation == null) {
                        return;
                    }
                    if (mode == MODE_EDITOR) {
                        if (show) {
                            primaryView.setVisibility(View.INVISIBLE);
                        } else {
                            progressView.setVisibility(View.INVISIBLE);
                        }
                    } else if (mode == MODE_OVERLAY) {
                        if (!show) {
                            progressView.setVisibility(View.INVISIBLE);
                            primaryView.setVisibility(View.INVISIBLE);
                        }
                    } else if (!show) {
                        progressView.setVisibility(View.INVISIBLE);
                    }
                    animation = null;
                }

                @Override
                public void onAnimationCancel(Animator animator) {
                    animation = null;
                }
            });
            animation.start();
        } else {
            if (show) {
                if (mode == MODE_EDITOR) {
                    primaryView.setAlpha(1.0f);
                    primaryView.setVisibility(View.INVISIBLE);
                } else if (mode == MODE_OVERLAY) {
                    primaryView.setAlpha(1.0f);
                    primaryView.setVisibility(View.VISIBLE);
                }
                progressView.setAlpha(1.0f);
                progressView.setVisibility(View.VISIBLE);
            } else {
                if (mode == MODE_EDITOR) {
                    primaryView.setAlpha(1.0f);
                    primaryView.setVisibility(View.VISIBLE);
                } else if (mode == MODE_OVERLAY) {
                    primaryView.setAlpha(0.0f);
                    primaryView.setVisibility(View.INVISIBLE);
                }
                progressView.setAlpha(0.0f);
                progressView.setVisibility(View.INVISIBLE);
            }
        }
    }
}
