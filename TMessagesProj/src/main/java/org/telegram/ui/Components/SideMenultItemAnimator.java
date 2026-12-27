package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.ViewPropertyAnimator;

import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class SideMenultItemAnimator extends BaseItemAnimator {

    private static TimeInterpolator sDefaultInterpolator;

    private RecyclerListView parentRecyclerView;
    private boolean shouldClipChildren;

    public SideMenultItemAnimator(RecyclerListView view) {
        parentRecyclerView = view;
        view.setChildDrawingOrderCallback((childCount, i) -> {
            int childPos = i;
            if (i == childCount - 1) {
                childPos = 0;
            } else if (i >= 0) {
                childPos = i + 1;
            }
            return childPos;
        });
    }

    @Override
    protected TimeInterpolator getDefaultInterpolator() {
        if (sDefaultInterpolator == null) {
            sDefaultInterpolator = new ValueAnimator().getInterpolator();
        }
        return sDefaultInterpolator;
    }

    @Override
    protected int getTotalAnimationHeight(List<RecyclerView.ViewHolder> holders) {
        int height = 0;
        for (int a = 0, N = holders.size(); a < N; a++) {
            height += holders.get(a).itemView.getMeasuredHeight();
        }
        return height;
    }

    @Override
    protected void onRunPendingAnimationsFinished() {
        parentRecyclerView.invalidateViews();
        parentRecyclerView.invalidate();
    }

    @Override
    protected boolean isPendingRemovalsRunning() {
        return true;
    }

    @Override
    public boolean animateRemove(final RecyclerView.ViewHolder holder, ItemHolderInfo info) {
        resetAnimation(holder);
        mPendingRemovals.add(holder);
        return true;
    }

    @Override
    protected void animateRemoveImpl(final RecyclerView.ViewHolder holder, int totalHeight) {
        final View view = holder.itemView;
        final ViewPropertyAnimator animation = view.animate();
        mRemoveAnimations.add(holder);
        animation.setDuration(220).translationY(-totalHeight).setInterpolator(CubicBezierInterpolator.EASE_OUT)
                .setListener(
                new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationStart(Animator animator) {
                        dispatchRemoveStarting(holder);
                    }

                    @Override
                    public void onAnimationEnd(Animator animator) {
                        animation.setListener(null);
                        dispatchRemoveFinished(holder);
                        mRemoveAnimations.remove(holder);
                        dispatchFinishedWhenDone();
                    }
                }).start();
    }

    @Override
    public boolean animateAdd(final RecyclerView.ViewHolder holder) {
        resetAnimation(holder);
        mPendingAdditions.add(holder);
        holder.itemView.setAlpha(0.0f);
        return true;
    }

    @Override
    protected void animateAddImpl(final RecyclerView.ViewHolder holder, int num, int addCount, int totalHeight) {
        final View view = holder.itemView;
        final ViewPropertyAnimator animation = view.animate();
        mAddAnimations.add(holder);
        view.setAlpha(1.0f);
        view.setTranslationY(-totalHeight);
        animation.translationY(0.0f).setDuration(220).setInterpolator(CubicBezierInterpolator.EASE_OUT)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationStart(Animator animator) {
                        dispatchAddStarting(holder);
                    }

                    @Override
                    public void onAnimationCancel(Animator animator) {
                        view.setTranslationY(0.0f);
                    }

                    @Override
                    public void onAnimationEnd(Animator animator) {
                        animation.setListener(null);
                        dispatchAddFinished(holder);
                        mAddAnimations.remove(holder);
                        dispatchFinishedWhenDone();
                    }
                }).start();
    }

    @Override
    protected void animateMoveImpl(final RecyclerView.ViewHolder holder, int fromX, int fromY, int toX, int toY) {
        final View view = holder.itemView;
        final int deltaX = toX - fromX;
        final int deltaY = toY - fromY;
        if (deltaX != 0) {
            view.animate().translationX(0);
        }
        if (deltaY != 0) {
            view.animate().translationY(0);
        }
        final ViewPropertyAnimator animation = view.animate();
        mMoveAnimations.add(holder);
        animation.setDuration(220).setInterpolator(CubicBezierInterpolator.EASE_OUT)
                .setListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationStart(Animator animator) {
                dispatchMoveStarting(holder);
            }

            @Override
            public void onAnimationCancel(Animator animator) {
                if (deltaX != 0) {
                    view.setTranslationX(0);
                }
                if (deltaY != 0) {
                    view.setTranslationY(0);
                }
            }

            @Override
            public void onAnimationEnd(Animator animator) {
                animation.setListener(null);
                dispatchMoveFinished(holder);
                mMoveAnimations.remove(holder);
                dispatchFinishedWhenDone();
            }
        }).start();
    }

    @Override
    public boolean animateChange(RecyclerView.ViewHolder oldHolder, RecyclerView.ViewHolder newHolder, ItemHolderInfo info, int fromX, int fromY, int toX, int toY) {
        if (oldHolder == newHolder) {
            return animateMove(oldHolder, null, fromX, fromY, toX, toY);
        }
        final float prevTranslationX = oldHolder.itemView.getTranslationX();
        final float prevTranslationY = oldHolder.itemView.getTranslationY();
        final float prevAlpha = oldHolder.itemView.getAlpha();
        resetAnimation(oldHolder);
        int deltaX = (int) (toX - fromX - prevTranslationX);
        int deltaY = (int) (toY - fromY - prevTranslationY);
        oldHolder.itemView.setTranslationX(prevTranslationX);
        oldHolder.itemView.setTranslationY(prevTranslationY);
        oldHolder.itemView.setAlpha(prevAlpha);
        if (newHolder != null) {
            resetAnimation(newHolder);
            newHolder.itemView.setTranslationX(-deltaX);
            newHolder.itemView.setTranslationY(-deltaY);
            newHolder.itemView.setAlpha(0);
        }
        mPendingChanges.add(new ChangeInfo(oldHolder, newHolder, fromX, fromY, toX, toY));
        return true;
    }

    @Override
    protected void animateChangeImpl(final ChangeInfo changeInfo) {
        final RecyclerView.ViewHolder holder = changeInfo.oldHolder;
        final View view = holder == null ? null : holder.itemView;
        final RecyclerView.ViewHolder newHolder = changeInfo.newHolder;
        final View newView = newHolder != null ? newHolder.itemView : null;
        if (view != null) {
            final ViewPropertyAnimator oldViewAnim = view.animate().setDuration(getChangeRemoveDuration());
            mChangeAnimations.add(changeInfo.oldHolder);
            oldViewAnim.translationX(changeInfo.toX - changeInfo.fromX);
            oldViewAnim.translationY(changeInfo.toY - changeInfo.fromY);
            oldViewAnim.alpha(0).setListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationStart(Animator animator) {
                    dispatchChangeStarting(changeInfo.oldHolder, true);
                }

                @Override
                public void onAnimationEnd(Animator animator) {
                    oldViewAnim.setListener(null);
                    view.setAlpha(1);
                    view.setTranslationX(0);
                    view.setTranslationY(0);
                    dispatchChangeFinished(changeInfo.oldHolder, true);
                    mChangeAnimations.remove(changeInfo.oldHolder);
                    dispatchFinishedWhenDone();
                }
            }).start();
        }
        if (newView != null) {
            final ViewPropertyAnimator newViewAnimation = newView.animate();
            mChangeAnimations.add(changeInfo.newHolder);
            newViewAnimation.translationX(0).translationY(0).setDuration(getChangeAddDuration())
                .setStartDelay(getChangeDuration() - getChangeAddDuration()).alpha(1).setListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationStart(Animator animator) {
                    dispatchChangeStarting(changeInfo.newHolder, false);
                }

                @Override
                public void onAnimationEnd(Animator animator) {
                    newViewAnimation.setListener(null);
                    newView.setAlpha(1);
                    newView.setTranslationX(0);
                    newView.setTranslationY(0);
                    dispatchChangeFinished(changeInfo.newHolder, false);
                    mChangeAnimations.remove(changeInfo.newHolder);
                    dispatchFinishedWhenDone();
                }
            }).start();
        }
    }

    @Override
    protected void onPendingRemovalCancelled(RecyclerView.ViewHolder item) {
        item.itemView.setTranslationY(0.0f);
    }

    @Override
    protected void onPendingAdditionCancelled(RecyclerView.ViewHolder item) {
        item.itemView.setTranslationY(0.0f);
    }

    @Override
    protected void onQueuedAdditionCancelled(RecyclerView.ViewHolder item) {
        item.itemView.setTranslationY(0.0f);
    }

    @Override
    protected void onPendingAdditionEnded(RecyclerView.ViewHolder item) {
        item.itemView.setTranslationY(0.0f);
    }

    @Override
    protected void onQueuedAdditionEnded(RecyclerView.ViewHolder item) {
        item.itemView.setTranslationY(0.0f);
    }

    public boolean isAnimatingChild(View child) {
        if (!shouldClipChildren) {
            return false;
        }
        for (int a = 0, N = mRemoveAnimations.size(); a < N; a++) {
            if (mRemoveAnimations.get(a).itemView == child) {
                return true;
            }
        }
        for (int a = 0, N = mAddAnimations.size(); a < N; a++) {
            if (mAddAnimations.get(a).itemView == child) {
                return true;
            }
        }
        return false;
    }

    public void setShouldClipChildren(boolean value) {
        shouldClipChildren = value;
    }

    public int getAnimationClipTop() {
        if (!shouldClipChildren) {
            return 0;
        }
        if (!mRemoveAnimations.isEmpty()) {
            int top = Integer.MAX_VALUE;
            for (int a = 0, N = mRemoveAnimations.size(); a < N; a++) {
                top = Math.min(top, mRemoveAnimations.get(a).itemView.getTop());
            }
            return top;
        }
        if (!mAddAnimations.isEmpty()) {
            int top = Integer.MAX_VALUE;
            for (int a = 0, N = mAddAnimations.size(); a < N; a++) {
                top = Math.min(top, mAddAnimations.get(a).itemView.getTop());
            }
            return top;
        }
        return 0;
    }

    @Override
    public boolean canReuseUpdatedViewHolder(RecyclerView.ViewHolder viewHolder, List<Object> payloads) {
        return !payloads.isEmpty() || super.canReuseUpdatedViewHolder(viewHolder, payloads);
    }
}
