package org.telegram.ui;

import androidx.annotation.Nullable;

import org.telegram.ui.Components.RecyclerListView;

public abstract class LogActivityAdapter extends RecyclerListView.SelectionAdapter {

    protected int rowsCount;

    protected abstract void updateRows();

    protected void onNotifyException(Exception e) {
        if (e instanceof RuntimeException) {
            throw (RuntimeException) e;
        }
        throw new RuntimeException(e);
    }

    @Override
    public void notifyDataSetChanged() {
        updateRows();
        try {
            super.notifyDataSetChanged();
        } catch (Exception e) {
            onNotifyException(e);
        }
    }

    @Override
    public void notifyItemChanged(int position) {
        updateRows();
        try {
            super.notifyItemChanged(position);
        } catch (Exception e) {
            onNotifyException(e);
        }
    }

    @Override
    public void notifyItemChanged(int position, @Nullable Object payload) {
        updateRows();
        try {
            super.notifyItemChanged(position, payload);
        } catch (Exception e) {
            onNotifyException(e);
        }
    }

    @Override
    public void notifyItemRangeChanged(int positionStart, int itemCount) {
        updateRows();
        try {
            super.notifyItemRangeChanged(positionStart, itemCount);
        } catch (Exception e) {
            onNotifyException(e);
        }
    }

    @Override
    public void notifyItemRangeChanged(int positionStart, int itemCount, @Nullable Object payload) {
        updateRows();
        try {
            super.notifyItemRangeChanged(positionStart, itemCount, payload);
        } catch (Exception e) {
            onNotifyException(e);
        }
    }

    @Override
    public void notifyItemInserted(int position) {
        updateRows();
        try {
            super.notifyItemInserted(position);
        } catch (Exception e) {
            onNotifyException(e);
        }
    }

    @Override
    public void notifyItemMoved(int fromPosition, int toPosition) {
        updateRows();
        try {
            super.notifyItemMoved(fromPosition, toPosition);
        } catch (Exception e) {
            onNotifyException(e);
        }
    }

    @Override
    public void notifyItemRangeInserted(int positionStart, int itemCount) {
        updateRows();
        try {
            super.notifyItemRangeInserted(positionStart, itemCount);
        } catch (Exception e) {
            onNotifyException(e);
        }
    }

    @Override
    public void notifyItemRemoved(int position) {
        updateRows();
        try {
            super.notifyItemRemoved(position);
        } catch (Exception e) {
            onNotifyException(e);
        }
    }

    @Override
    public void notifyItemRangeRemoved(int positionStart, int itemCount) {
        updateRows();
        try {
            super.notifyItemRangeRemoved(positionStart, itemCount);
        } catch (Exception e) {
            onNotifyException(e);
        }
    }

    @Override
    public int getItemCount() {
        return rowsCount;
    }
}
