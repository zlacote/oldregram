package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.ui.ActionBar.ActionBar;

public class ActionBarScrollHelper {

    public interface HeaderTitleProvider {
        TextView getTitleTextView(View itemView);
    }

    private final ActionBar actionBar;
    private final View actionBarBackground;
    private final RecyclerView listView;
    private final LinearLayoutManager layoutManager;
    private final int animationDuration;
    private final int[] location = new int[2];
    private AnimatorSet actionBarAnimator;

    public ActionBarScrollHelper(ActionBar actionBar, View actionBarBackground, RecyclerView listView, LinearLayoutManager layoutManager, int animationDuration) {
        this.actionBar = actionBar;
        this.actionBarBackground = actionBarBackground;
        this.listView = listView;
        this.layoutManager = layoutManager;
        this.animationDuration = animationDuration;
    }

    public void checkScroll(boolean animated, HeaderTitleProvider titleProvider) {
        int first = layoutManager.findFirstVisibleItemPosition();
        boolean show;
        if (first != 0) {
            show = true;
        } else {
            RecyclerView.ViewHolder holder = listView.findViewHolderForAdapterPosition(first);
            if (holder == null) {
                show = true;
            } else {
                TextView titleTextView = titleProvider.getTitleTextView(holder.itemView);
                titleTextView.getLocationOnScreen(location);
                show = location[1] + titleTextView.getMeasuredHeight() < actionBar.getBottom();
            }
        }
        boolean visible = actionBarBackground.getTag() == null;
        if (show != visible) {
            actionBarBackground.setTag(show ? null : 1);
            if (actionBarAnimator != null) {
                actionBarAnimator.cancel();
                actionBarAnimator = null;
            }
            if (animated) {
                actionBarAnimator = new AnimatorSet();
                actionBarAnimator.playTogether(
                        ObjectAnimator.ofFloat(actionBarBackground, View.ALPHA, show ? 1.0f : 0.0f),
                        ObjectAnimator.ofFloat(actionBar.getTitleTextView(), View.ALPHA, show ? 1.0f : 0.0f)
                );
                actionBarAnimator.setDuration(animationDuration);
                actionBarAnimator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (animation.equals(actionBarAnimator)) {
                            actionBarAnimator = null;
                        }
                    }
                });
                actionBarAnimator.start();
            } else {
                actionBarBackground.setAlpha(show ? 1.0f : 0.0f);
                actionBar.getTitleTextView().setAlpha(show ? 1.0f : 0.0f);
            }
        }
    }
}
