package org.telegram.ui;

import android.util.SparseIntArray;

import androidx.recyclerview.widget.DiffUtil;

public abstract class RowDiffCallback extends DiffUtil.Callback {

    protected static final int SKIP_POSITION = -2;

    protected final SparseIntArray oldPositionToItem = new SparseIntArray();
    protected final SparseIntArray newPositionToItem = new SparseIntArray();
    protected int oldRowCount;

    protected static void fillPositions(SparseIntArray sparseIntArray, int... positions) {
        sparseIntArray.clear();
        int pointer = 0;
        for (int position : positions) {
            if (position == SKIP_POSITION) {
                continue;
            }
            ++pointer;
            if (position >= 0) {
                sparseIntArray.put(position, pointer);
            }
        }
    }

    protected boolean isSameMappedPosition(int oldItemPosition, int newItemPosition) {
        int oldIndex = oldPositionToItem.get(oldItemPosition, -1);
        int newIndex = newPositionToItem.get(newItemPosition, -1);
        return oldIndex == newIndex && oldIndex >= 0;
    }

    protected abstract int getNewRowCount();

    @Override
    public int getOldListSize() {
        return oldRowCount;
    }

    @Override
    public int getNewListSize() {
        return getNewRowCount();
    }

    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        return areItemsTheSame(oldItemPosition, newItemPosition);
    }
}
