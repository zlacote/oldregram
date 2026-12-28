package org.telegram.ui.Components;

import android.util.SparseArray;
import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

class FillLastLayoutHelper {

    final SparseArray<RecyclerView.ViewHolder> heights = new SparseArray<>();
    int lastItemHeight = -1;
    int listHeight;
    int listWidth;
    int additionalHeight;
    final RecyclerView listView;
    private final RecyclerView.LayoutManager layoutManager;
    boolean bind = true;
    boolean canScrollVertically = true;

    FillLastLayoutHelper(RecyclerView.LayoutManager layoutManager, RecyclerView listView, int additionalHeight) {
        this.layoutManager = layoutManager;
        this.listView = listView;
        this.additionalHeight = additionalHeight;
    }

    boolean onMeasure(int widthSpec, int heightSpec) {
        int lastHeight = listHeight;
        listWidth = View.MeasureSpec.getSize(widthSpec);
        listHeight = View.MeasureSpec.getSize(heightSpec);
        return lastHeight != listHeight;
    }

    void clearHeights() {
        heights.clear();
    }

    @SuppressWarnings("unchecked")
    int measureItemHeight(RecyclerView.Adapter adapter, int position) {
        int type = adapter.getItemViewType(position);
        RecyclerView.ViewHolder holder = heights.get(type, null);
        if (holder == null) {
            holder = adapter.createViewHolder(listView, type);
            heights.put(type, holder);
            if (holder.itemView.getLayoutParams() == null) {
                holder.itemView.setLayoutParams(layoutManager.generateDefaultLayoutParams());
            }
        }
        if (bind) {
            adapter.onBindViewHolder(holder, position);
        }

        final RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) holder.itemView.getLayoutParams();
        final int widthSpec = RecyclerView.LayoutManager.getChildMeasureSpec(
                listWidth,
                layoutManager.getWidthMode(),
                layoutManager.getPaddingLeft() + layoutManager.getPaddingRight() + lp.leftMargin + lp.rightMargin,
                lp.width,
                layoutManager.canScrollHorizontally()
        );
        final int heightSpec = RecyclerView.LayoutManager.getChildMeasureSpec(
                listHeight,
                layoutManager.getHeightMode(),
                layoutManager.getPaddingTop() + layoutManager.getPaddingBottom() + lp.topMargin + lp.bottomMargin,
                lp.height,
                layoutManager.canScrollVertically()
        );
        holder.itemView.measure(widthSpec, heightSpec);
        return holder.itemView.getMeasuredHeight();
    }

    void applyLastItemHeight(View child, int itemHeight) {
        RecyclerView.ViewHolder holder = listView.findContainingViewHolder(child);
        int pos = holder.getAdapterPosition();
        if (pos == layoutManager.getItemCount() - 1) {
            RecyclerView.LayoutParams layoutParams = (RecyclerView.LayoutParams) child.getLayoutParams();
            layoutParams.height = Math.max(itemHeight, 0);
        }
    }
}
