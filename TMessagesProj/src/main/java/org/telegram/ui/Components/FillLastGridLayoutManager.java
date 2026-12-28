package org.telegram.ui.Components;

import android.content.Context;
import android.view.View;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class FillLastGridLayoutManager extends GridLayoutManager {

    private final FillLastLayoutHelper helper;
    protected int lastItemHeight = -1;

    public void setBind(boolean bind) {
        helper.bind = bind;
    }

    public FillLastGridLayoutManager(Context context, int spanCount, int h, RecyclerView recyclerView) {
        super(context, spanCount);
        helper = new FillLastLayoutHelper(this, recyclerView, h);
    }

    public FillLastGridLayoutManager(Context context, int spanCount, int orientation, boolean reverseLayout, int h, RecyclerView recyclerView) {
        super(context, spanCount, orientation, reverseLayout);
        helper = new FillLastLayoutHelper(this, recyclerView, h);
    }

    public void setAdditionalHeight(int value) {
        helper.additionalHeight = value;
        calcLastItemHeight();
    }

    protected void calcLastItemHeight() {
        if (helper.listHeight <= 0 || !shouldCalcLastItemHeight()) {
            return;
        }
        RecyclerView.Adapter adapter = helper.listView.getAdapter();
        if (adapter == null) {
            return;
        }
        int spanCount = getSpanCount();
        int spanCounter = 0;
        int count = adapter.getItemCount() - 1;
        int allHeight = 0;
        final SpanSizeLookup spanSizeLookup = getSpanSizeLookup();
        boolean add = true;
        for (int a = 0; a < count; a++) {
            final int spanSize = spanSizeLookup.getSpanSize(a);
            spanCounter += spanSize;
            if (spanSize == spanCount || spanCounter > spanCount) {
                spanCounter = spanSize;
                add = true;
            }
            if (!add) {
                continue;
            }
            add = false;

            allHeight += helper.measureItemHeight(adapter, a);
            if (allHeight >= (helper.listHeight - helper.additionalHeight - helper.listView.getPaddingBottom())) {
                break;
            }
        }
        lastItemHeight = Math.max(0, helper.listHeight - allHeight - helper.additionalHeight - helper.listView.getPaddingBottom());
        helper.lastItemHeight = lastItemHeight;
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
    protected void measureChild(View view, int otherDirParentSpecMode, boolean alreadyMeasured) {
        helper.applyLastItemHeight(view, lastItemHeight);
        super.measureChild(view, otherDirParentSpecMode, alreadyMeasured);
    }

    protected boolean shouldCalcLastItemHeight() {
        return true;
    }

    public void setCanScrollVertically(boolean value) {
        helper.canScrollVertically = value;
    }

    @Override
    public boolean canScrollVertically() {
        return helper.canScrollVertically;
    }
}
