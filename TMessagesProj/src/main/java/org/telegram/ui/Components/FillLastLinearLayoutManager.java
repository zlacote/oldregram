package org.telegram.ui.Components;

import android.content.Context;
import android.view.View;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class FillLastLinearLayoutManager extends LinearLayoutManager {

    private final FillLastLayoutHelper helper;
    private boolean skipFirstItem;
    boolean fixedLastItemHeight;
    private int minimumHeight;

    public FillLastLinearLayoutManager(Context context, int h, RecyclerView recyclerView) {
        super(context);
        helper = new FillLastLayoutHelper(this, recyclerView, h);
    }

    public FillLastLinearLayoutManager(Context context, int orientation, boolean reverseLayout, int h, RecyclerView recyclerView) {
        super(context, orientation, reverseLayout);
        helper = new FillLastLayoutHelper(this, recyclerView, h);
    }

    public void setAdditionalHeight(int value) {
        helper.additionalHeight = value;
        calcLastItemHeight();
    }

    public void setSkipFirstItem() {
        skipFirstItem = true;
    }

    public void setBind(boolean value) {
        helper.bind = value;
    }

    public void setCanScrollVertically(boolean value) {
        helper.canScrollVertically = value;
    }

    @Override
    public boolean canScrollVertically() {
        return helper.canScrollVertically;
    }

    private void calcLastItemHeight() {
        if (helper.listHeight <= 0) {
            return;
        }
        RecyclerView.Adapter adapter = helper.listView.getAdapter();
        if (adapter == null) {
            return;
        }
        int count = adapter.getItemCount() - 1;
        int allHeight = 0;
        int firstItemHeight = 0;
        for (int a = skipFirstItem ? 1 : 0; a < count; a++) {
            int itemHeight = helper.measureItemHeight(adapter, a);
            allHeight += itemHeight;
            if (a == 0) {
                firstItemHeight = itemHeight;
            }
            if (fixedLastItemHeight) {
                if (allHeight >= helper.listHeight + firstItemHeight) {
                    break;
                }
            } else {
                if (allHeight >= helper.listHeight) {
                    break;
                }
            }
        }
        if (fixedLastItemHeight) {
            helper.lastItemHeight = Math.max(minimumHeight, firstItemHeight + (helper.listHeight - allHeight - helper.additionalHeight - helper.listView.getPaddingBottom()));
        } else {
            helper.lastItemHeight = Math.max(minimumHeight, helper.listHeight - allHeight - helper.additionalHeight - helper.listView.getPaddingBottom());
        }
    }

    @Override
    public void onMeasure(RecyclerView.Recycler recycler, RecyclerView.State state, int widthSpec, int heightSpec) {
        if (helper.onMeasure(widthSpec, heightSpec)) {
            calcLastItemHeight();
        }
        super.onMeasure(recycler, state, widthSpec, heightSpec);
    }

    @Override
    public void onAdapterChanged(RecyclerView.Adapter oldAdapter, RecyclerView.Adapter newAdapter) {
        helper.clearHeights();
        calcLastItemHeight();
        super.onAdapterChanged(oldAdapter, newAdapter);
    }

    @Override
    public void onItemsChanged(RecyclerView recyclerView) {
        helper.clearHeights();
        calcLastItemHeight();
        super.onItemsChanged(recyclerView);
    }

    @Override
    public void onItemsAdded(RecyclerView recyclerView, int positionStart, int itemCount) {
        super.onItemsAdded(recyclerView, positionStart, itemCount);
        calcLastItemHeight();
    }

    @Override
    public void onItemsRemoved(RecyclerView recyclerView, int positionStart, int itemCount) {
        super.onItemsRemoved(recyclerView, positionStart, itemCount);
        calcLastItemHeight();
    }

    @Override
    public void onItemsMoved(RecyclerView recyclerView, int from, int to, int itemCount) {
        super.onItemsMoved(recyclerView, from, to, itemCount);
        calcLastItemHeight();
    }

    @Override
    public void onItemsUpdated(RecyclerView recyclerView, int positionStart, int itemCount) {
        super.onItemsUpdated(recyclerView, positionStart, itemCount);
        calcLastItemHeight();
    }

    @Override
    public void onItemsUpdated(RecyclerView recyclerView, int positionStart, int itemCount, Object payload) {
        super.onItemsUpdated(recyclerView, positionStart, itemCount, payload);
        calcLastItemHeight();
    }

    @Override
    public void measureChildWithMargins(View child, int widthUsed, int heightUsed) {
        helper.applyLastItemHeight(child, helper.lastItemHeight);
        super.measureChildWithMargins(child, 0, 0);
    }

    public void setFixedLastItemHeight() {
        fixedLastItemHeight = true;
    }

    public void setMinimumLastViewHeight(int height) {
        minimumHeight = height;
    }
}
