package org.telegram.ui.Components;

import android.content.Context;

import androidx.recyclerview.widget.RecyclerView;

import org.telegram.ui.Cells.ManageChatUserCell;

public abstract class ManageChatSelectionAdapter extends RecyclerListView.SelectionAdapter {

    protected final Context mContext;

    protected ManageChatSelectionAdapter(Context context) {
        mContext = context;
    }

    @Override
    public void onViewRecycled(RecyclerView.ViewHolder holder) {
        if (holder.itemView instanceof ManageChatUserCell) {
            ((ManageChatUserCell) holder.itemView).recycle();
        }
    }
}
