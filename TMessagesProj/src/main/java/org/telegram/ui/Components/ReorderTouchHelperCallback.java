package org.telegram.ui.Components;

import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Common base for vertical drag-and-drop reordering callbacks attached to a
 * {@link RecyclerListView}.
 */
public abstract class ReorderTouchHelperCallback extends ItemTouchHelper.Callback {

    protected final RecyclerListView listView;

    protected ReorderTouchHelperCallback(RecyclerListView listView) {
        this.listView = listView;
    }

    protected abstract int getDragViewType();

    /**
     * Swaps the items at the given adapter positions. Returns whether the swap
     * was actually performed (used to decide if {@link #onItemsSwapped} is called).
     */
    protected abstract boolean swapElements(int fromPosition, int toPosition);

    protected void onItemsSwapped(RecyclerView.ViewHolder source, RecyclerView.ViewHolder target, int fromPosition, int toPosition) {
    }

    protected void onDragStarted(RecyclerView.ViewHolder viewHolder) {
    }

    protected void onDragFinished() {
    }

    @Override
    public boolean isLongPressDragEnabled() {
        return false;
    }

    @Override
    public int getMovementFlags(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        if (viewHolder.getItemViewType() != getDragViewType()) {
            return makeMovementFlags(0, 0);
        }
        return makeMovementFlags(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0);
    }

    @Override
    public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder source, @NonNull RecyclerView.ViewHolder target) {
        if (source.getItemViewType() != target.getItemViewType()) {
            return false;
        }
        int fromPosition = source.getAdapterPosition();
        int toPosition = target.getAdapterPosition();
        if (swapElements(fromPosition, toPosition)) {
            onItemsSwapped(source, target, fromPosition, toPosition);
        }
        return true;
    }

    @Override
    public void onSelectedChanged(RecyclerView.ViewHolder viewHolder, int actionState) {
        if (actionState != ItemTouchHelper.ACTION_STATE_IDLE) {
            listView.cancelClickRunnables(false);
            viewHolder.itemView.setPressed(true);
            onDragStarted(viewHolder);
        } else {
            onDragFinished();
        }
        super.onSelectedChanged(viewHolder, actionState);
    }

    @Override
    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
    }

    @Override
    public void clearView(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        super.clearView(recyclerView, viewHolder);
        viewHolder.itemView.setPressed(false);
    }

    /**
     * Creates a touch listener that starts dragging the given list item when
     * its reorder handle is pressed.
     */
    public static View.OnTouchListener createDragTouchListener(RecyclerListView listView, ItemTouchHelper itemTouchHelper, View itemView) {
        return (v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                itemTouchHelper.startDrag(listView.getChildViewHolder(itemView));
            }
            return false;
        };
    }
}
