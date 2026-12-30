/*
 * This is the source code of Regram for Android.
 */

package com.exteragram.messenger.preferences;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.exteragram.messenger.ExteraConfig;
import com.exteragram.messenger.utils.PopupUtils;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;

public class RegramPreferencesActivity extends BasePreferencesActivity {

    private final CharSequence[] downloadCountLabels = new CharSequence[]{"1", "2", "3", "4", "6", "8"};
    private final int[] downloadCountValues = new int[]{1, 2, 3, 4, 6, 8};

    private int downloadsHeaderRow;
    private int largeDownloadsRow;
    private int smallDownloadsRow;
    private int originalPriorityOrderRow;
    private int downloadsDividerRow;

    private int indexOfDownloadCount(int value) {
        for (int i = 0; i < downloadCountValues.length; i++) {
            if (downloadCountValues[i] == value) {
                return i;
            }
        }
        return 1;
    }

    @Override
    protected void updateRowsId() {
        super.updateRowsId();

        downloadsHeaderRow = newRow();
        largeDownloadsRow = newRow();
        smallDownloadsRow = newRow();
        originalPriorityOrderRow = newRow();
        downloadsDividerRow = newRow();
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == largeDownloadsRow) {
            PopupUtils.showDialog(downloadCountLabels, "Parallel large downloads", indexOfDownloadCount(ExteraConfig.largeQueueMaxActiveOperations), getContext(), i -> {
                ExteraConfig.editor.putInt("largeQueueMaxActiveOperations", ExteraConfig.largeQueueMaxActiveOperations = downloadCountValues[i]).apply();
                listAdapter.notifyItemChanged(largeDownloadsRow, payload);
            });
        } else if (position == smallDownloadsRow) {
            PopupUtils.showDialog(downloadCountLabels, "Parallel small downloads", indexOfDownloadCount(ExteraConfig.smallQueueMaxActiveOperations), getContext(), i -> {
                ExteraConfig.editor.putInt("smallQueueMaxActiveOperations", ExteraConfig.smallQueueMaxActiveOperations = downloadCountValues[i]).apply();
                listAdapter.notifyItemChanged(smallDownloadsRow, payload);
            });
        } else if (position == originalPriorityOrderRow) {
            ExteraConfig.editor.putBoolean("downloadOriginalPriorityOrder", ExteraConfig.downloadOriginalPriorityOrder ^= true).apply();
            ((TextCheckCell) view).setChecked(ExteraConfig.downloadOriginalPriorityOrder);
        }
    }

    @Override
    protected String getTitle() {
        return "Regram";
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    private class ListAdapter extends BaseListAdapter {

        public ListAdapter(Context context) {
            super(context);
        }

        @Override
        public int getItemCount() {
            return rowCount;
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, boolean payload) {
            switch (holder.getItemViewType()) {
                case 3:
                    HeaderCell headerCell = (HeaderCell) holder.itemView;
                    if (position == downloadsHeaderRow) {
                        headerCell.setText(LocaleController.getString(R.string.Downloads));
                    }
                    break;
                case 5:
                    TextCheckCell textCheckCell = (TextCheckCell) holder.itemView;
                    if (position == originalPriorityOrderRow) {
                        textCheckCell.setTextAndCheck("Classic download priority order", ExteraConfig.downloadOriginalPriorityOrder, false);
                    }
                    break;
                case 7:
                    TextSettingsCell textSettingsCell = (TextSettingsCell) holder.itemView;
                    if (position == largeDownloadsRow) {
                        textSettingsCell.setTextAndValue("Parallel large downloads", String.valueOf(ExteraConfig.largeQueueMaxActiveOperations), payload, true);
                    } else if (position == smallDownloadsRow) {
                        textSettingsCell.setTextAndValue("Parallel small downloads", String.valueOf(ExteraConfig.smallQueueMaxActiveOperations), payload, true);
                    }
                    break;
                case 8:
                    TextInfoPrivacyCell infoCell = (TextInfoPrivacyCell) holder.itemView;
                    if (position == downloadsDividerRow) {
                        infoCell.setText("Configure concurrent file download queues and whether new priority downloads preempt existing ones.");
                    }
                    break;
                default:
                    holder.itemView.setBackground(Theme.getThemedDrawable(mContext, R.drawable.greydivider, Theme.key_windowBackgroundGrayShadow));
                    break;
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == downloadsHeaderRow) {
                return 3;
            } else if (position == originalPriorityOrderRow) {
                return 5;
            } else if (position == largeDownloadsRow || position == smallDownloadsRow) {
                return 7;
            } else if (position == downloadsDividerRow) {
                return 8;
            }
            return 1;
        }
    }
}
