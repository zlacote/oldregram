package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.TimeInterpolator;
import android.view.View;
import android.view.ViewPropertyAnimator;
import android.view.animation.DecelerateInterpolator;

import androidx.recyclerview.widget.RecyclerView.ViewHolder;

import org.telegram.ui.Adapters.DialogsAdapter;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.Cells.DialogsEmptyCell;

import java.util.List;

public class DialogsItemAnimator extends BaseItemAnimator {
    private static final boolean DEBUG = false;

    private static TimeInterpolator sDefaultInterpolator = new DecelerateInterpolator();

    private DialogCell removingDialog;
    private int topClip;
    private int bottomClip;

    private final static int deleteDuration = 180;
    private final static int changeDuration = 180;

    private final RecyclerListView listView;

    public DialogsItemAnimator(RecyclerListView listView) {
        setSupportsChangeAnimations(false);
        this.listView = listView;
    }

    @Override
    protected TimeInterpolator getDefaultInterpolator() {
        return sDefaultInterpolator;
    }

    @Override
    public boolean animateRemove(final ViewHolder holder, ItemHolderInfo info) {
        resetAnimation(holder);
        mPendingRemovals.add(holder);
        int top = Integer.MIN_VALUE;
        DialogCell bottomView = null;
        for (int i = 0; i < listView.getChildCount(); i++) {
            View view = listView.getChildAt(i);
            if (view.getTop() > top && view instanceof DialogCell) {
                bottomView = (DialogCell) view;
            }
        }
        if (holder.itemView == bottomView) {
            removingDialog = bottomView;
        }
        return true;
    }

    public void prepareForRemove() {
        topClip = Integer.MAX_VALUE;
        bottomClip = Integer.MAX_VALUE;
        removingDialog = null;
    }

    @Override
    protected void animateRemoveImpl(final ViewHolder holder, int totalHeight) {
        final View view = holder.itemView;
        mRemoveAnimations.add(holder);
        if (view instanceof DialogCell) {
            DialogCell dialogCell = (DialogCell) view;
            if (view == removingDialog) {
                if (topClip != Integer.MAX_VALUE) {
                    bottomClip = removingDialog.getMeasuredHeight() - topClip;
                    removingDialog.setTopClip(topClip);
                    removingDialog.setBottomClip(bottomClip);
                } else if (bottomClip != Integer.MAX_VALUE) {
                    topClip = removingDialog.getMeasuredHeight() - bottomClip;
                    removingDialog.setTopClip(topClip);
                    removingDialog.setBottomClip(bottomClip);
                }
                dialogCell.setElevation(-1);
                dialogCell.setOutlineProvider(null);
                final ObjectAnimator animator = ObjectAnimator.ofFloat(dialogCell, AnimationProperties.CLIP_DIALOG_CELL_PROGRESS, 1.0f)
                        .setDuration(deleteDuration);
                animator.setInterpolator(sDefaultInterpolator);
                animator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationStart(Animator animator) {
                        dispatchRemoveStarting(holder);
                    }

                    @Override
                    public void onAnimationEnd(Animator animator) {
                        animator.removeAllListeners();
                        dialogCell.setClipProgress(0.0f);
                        dialogCell.setElevation(0);
                        dispatchRemoveFinished(holder);
                        mRemoveAnimations.remove(holder);
                        dispatchFinishedWhenDone();
                    }
                });
                animator.start();
            } else {
                final ObjectAnimator animator = ObjectAnimator.ofFloat(dialogCell, View.ALPHA, 1.0f).setDuration(deleteDuration);
                animator.setInterpolator(sDefaultInterpolator);
                animator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationStart(Animator animator) {
                        dispatchRemoveStarting(holder);
                    }

                    @Override
                    public void onAnimationEnd(Animator animator) {
                        animator.removeAllListeners();
                        dialogCell.setClipProgress(0.0f);
                        dialogCell.setElevation(0);
                        dispatchRemoveFinished(holder);
                        mRemoveAnimations.remove(holder);
                        dispatchFinishedWhenDone();
                    }
                });
                animator.start();
            }
        } else {
            final ViewPropertyAnimator animation = view.animate();
            animation.setDuration(deleteDuration).alpha(0).setListener(
                    new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationStart(Animator animator) {
                            dispatchRemoveStarting(holder);
                        }

                        @Override
                        public void onAnimationEnd(Animator animator) {
                            animation.setListener(null);
                            view.setAlpha(1);
                            dispatchRemoveFinished(holder);
                            mRemoveAnimations.remove(holder);
                            dispatchFinishedWhenDone();
                        }
                    }).start();
        }
    }

    @Override
    public boolean animateAdd(final ViewHolder holder) {
        resetAnimation(holder);
        if (!(holder.itemView instanceof DialogCell)) {
            holder.itemView.setAlpha(0);
        }

        mPendingAdditions.add(holder);
        if (mPendingAdditions.size() > 2) {
            for (int i = 0; i < mPendingAdditions.size(); i++) {
                mPendingAdditions.get(i).itemView.setAlpha(0);
                if (mPendingAdditions.get(i).itemView instanceof DialogCell) {
                    ((DialogCell) mPendingAdditions.get(i).itemView).setMoving(true);
                }
            }
        }
        return true;
    }

    @Override
    protected void animateAddImpl(final ViewHolder holder, int position, int count, int totalHeight) {
        final View view = holder.itemView;
        mAddAnimations.add(holder);

        final ViewPropertyAnimator animation = view.animate();
        animation.alpha(1).setDuration(deleteDuration)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationStart(Animator animator) {
                        dispatchAddStarting(holder);
                    }

                    @Override
                    public void onAnimationCancel(Animator animator) {
                        view.setAlpha(1);
                    }

                    @Override
                    public void onAnimationEnd(Animator animator) {
                        animation.setListener(null);
                        dispatchAddFinished(holder);
                        mAddAnimations.remove(holder);
                        dispatchFinishedWhenDone();

                        if (holder.itemView instanceof DialogCell) {
                            ((DialogCell) holder.itemView).setMoving(false);
                        }
                    }
                }).start();
    }

    public void onListScroll(int dy) {
        if (!mPendingRemovals.isEmpty()) {
            for (int a = 0, N = mPendingRemovals.size(); a < N; a++) {
                ViewHolder holder = mPendingRemovals.get(a);
                holder.itemView.setTranslationY(holder.itemView.getTranslationY() + dy);
            }
        }
        if (!mRemoveAnimations.isEmpty()) {
            for (int a = 0, N = mRemoveAnimations.size(); a < N; a++) {
                ViewHolder holder = mRemoveAnimations.get(a);
                holder.itemView.setTranslationY(holder.itemView.getTranslationY() + dy);
            }
        }
    }

    @Override
    protected void onMoveAnimationPrepared(ViewHolder holder) {
        if (holder.itemView instanceof DialogCell) {
            ((DialogCell) holder.itemView).setMoving(true);
        } else if (holder.itemView instanceof DialogsAdapter.LastEmptyView) {
            ((DialogsAdapter.LastEmptyView) holder.itemView).moving = true;
        }
    }

    @Override
    protected void animateMoveImpl(final ViewHolder holder, int fromX, int fromY, int toX, int toY) {
        final View view = holder.itemView;
        final int deltaX = toX - fromX;
        final int deltaY = toY - fromY;
        if (deltaX != 0) {
            view.animate().translationX(0);
        }
        if (deltaY != 0) {
            view.animate().translationY(0);
        }
        if (fromY > toY) {
            bottomClip = fromY - toY;
        } else {
            topClip = toY - fromY;
        }
        if (removingDialog != null) {
            if (topClip != Integer.MAX_VALUE) {
                bottomClip = removingDialog.getMeasuredHeight() - topClip;
                removingDialog.setTopClip(topClip);
                removingDialog.setBottomClip(bottomClip);
            } else if (bottomClip != Integer.MAX_VALUE) {
                topClip = removingDialog.getMeasuredHeight() - bottomClip;
                removingDialog.setTopClip(topClip);
                removingDialog.setBottomClip(bottomClip);
            }
        }
        // TODO: make EndActions end listeners instead, since end actions aren't called when
        // vpas are canceled (and can't end them. why?)
        // need listener functionality in VPACompat for this. Ick.
        final ViewPropertyAnimator animation = view.animate();
        mMoveAnimations.add(holder);
        animation.setDuration(deleteDuration).setListener(new AnimatorListenerAdapter() {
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

                if (holder.itemView instanceof DialogCell) {
                    ((DialogCell) holder.itemView).setMoving(false);
                } else if (holder.itemView instanceof DialogsAdapter.LastEmptyView) {
                    ((DialogsAdapter.LastEmptyView) holder.itemView).moving = false;
                }
            }

            @Override
            public void onAnimationEnd(Animator animator) {
                animation.setListener(null);
                dispatchMoveFinished(holder);
                mMoveAnimations.remove(holder);
                dispatchFinishedWhenDone();
                if (holder.itemView instanceof DialogCell) {
                    ((DialogCell) holder.itemView).setMoving(false);
                } else if (holder.itemView instanceof DialogsAdapter.LastEmptyView) {
                    ((DialogsAdapter.LastEmptyView) holder.itemView).moving = false;
                }

                view.setTranslationX(0);
                view.setTranslationY(0);
            }
        }).start();
    }

    @Override
    public boolean animateChange(ViewHolder oldHolder, ViewHolder newHolder,ItemHolderInfo info, int fromX, int fromY, int toX, int toY) {
        if (oldHolder.itemView instanceof DialogCell) {
            resetAnimation(oldHolder);
            resetAnimation(newHolder);
            oldHolder.itemView.setAlpha(1.0f);
            newHolder.itemView.setAlpha(0.0f);
            newHolder.itemView.setTranslationX(0.0f);
            mPendingChanges.add(new ChangeInfo(oldHolder, newHolder, fromX, fromY, toX, toY));
            return true;
        }
        return false;
    }

    @Override
    protected void animateChangeImpl(final ChangeInfo changeInfo) {
        final ViewHolder holder = changeInfo.oldHolder;
        final ViewHolder newHolder = changeInfo.newHolder;
        if (holder == null || newHolder == null) {
            return;
        }

        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.setDuration(changeDuration);
        animatorSet.playTogether(
                ObjectAnimator.ofFloat(holder.itemView, View.ALPHA, 0.0f),
                ObjectAnimator.ofFloat(newHolder.itemView, View.ALPHA, 1.0f));

        mChangeAnimations.add(changeInfo.oldHolder);
        mChangeAnimations.add(changeInfo.newHolder);
        animatorSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationStart(Animator animator) {
                dispatchChangeStarting(changeInfo.oldHolder, true);
                dispatchChangeStarting(changeInfo.newHolder, false);
            }

            @Override
            public void onAnimationEnd(Animator animator) {
                holder.itemView.setAlpha(1);

                animatorSet.removeAllListeners();

                dispatchChangeFinished(changeInfo.oldHolder, true);
                mChangeAnimations.remove(changeInfo.oldHolder);
                dispatchFinishedWhenDone();

                dispatchChangeFinished(changeInfo.newHolder, false);
                mChangeAnimations.remove(changeInfo.newHolder);
                dispatchFinishedWhenDone();
            }
        });
        animatorSet.start();
    }

    @Override
    protected void onPendingRemovalCancelled(ViewHolder item) {
        resetDialogCellProgress(item.itemView, 0.0f);
    }

    @Override
    protected void onPendingAdditionCancelled(ViewHolder item) {
        resetDialogCellProgress(item.itemView, 0.0f);
    }

    @Override
    protected void onQueuedAdditionCancelled(ViewHolder item) {
        resetDialogCellProgress(item.itemView, 1.0f);
    }

    @Override
    protected void onPendingRemovalEnded(ViewHolder item) {
        View view = item.itemView;
        view.setTranslationY(0);
        view.setTranslationX(0);
    }

    @Override
    protected void onPendingAdditionEnded(ViewHolder item) {
        resetDialogCellProgress(item.itemView, 0.0f);
    }

    @Override
    protected void onQueuedAdditionEnded(ViewHolder item) {
        resetDialogCellProgress(item.itemView, 0.0f);
    }

    @Override
    protected void onEndAnimationFinished(ViewHolder item) {
        if (mRemoveAnimations.remove(item) && DEBUG) {
            throw new IllegalStateException("after animation is cancelled, item should not be in "
                    + "mRemoveAnimations list");
        }

        if (mAddAnimations.remove(item) && DEBUG) {
            throw new IllegalStateException("after animation is cancelled, item should not be in "
                    + "mAddAnimations list");
        }

        if (mChangeAnimations.remove(item) && DEBUG) {
            throw new IllegalStateException("after animation is cancelled, item should not be in "
                    + "mChangeAnimations list");
        }

        if (mMoveAnimations.remove(item) && DEBUG) {
            throw new IllegalStateException("after animation is cancelled, item should not be in "
                    + "mMoveAnimations list");
        }
    }

    private void resetDialogCellProgress(View view, float clipProgress) {
        if (view instanceof DialogCell) {
            ((DialogCell) view).setClipProgress(clipProgress);
        } else {
            view.setAlpha(1);
        }
    }

    @Override
    public boolean canReuseUpdatedViewHolder(ViewHolder viewHolder, List<Object> payloads) {
        return viewHolder.itemView instanceof DialogsEmptyCell;
    }
}
