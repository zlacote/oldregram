package org.telegram.ui.Components;

import android.content.Context;
import android.view.ViewGroup;

import androidx.core.util.Consumer;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearSmoothScroller;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.WallpaperCell;
import org.telegram.ui.WallpapersListActivity;

import java.util.ArrayList;

public class ChatAttachAlertColorsLayout extends ChatAttachAlert.AttachAlertLayout {

    public RecyclerListView gridView;
    private int itemSize = AndroidUtilities.dp(80);
    GridLayoutManager layoutManager;
    Adapter adapter;
    private int itemsPerRow = 3;
    Consumer<Object> wallpaperConsumer;


    public ChatAttachAlertColorsLayout(ChatAttachAlert alert, Context context, Theme.ResourcesProvider resourcesProvider) {
        super(alert, context, resourcesProvider);

        gridView = ChatAttachAlertLayoutHelper.createPhotoGridView(context, parentAlert, resourcesProvider);
        gridView.setAdapter(adapter = new Adapter(context));
        gridView.setClipToPadding(false);
        gridView.setItemAnimator(null);
        gridView.setLayoutAnimation(null);
        gridView.setVerticalScrollBarEnabled(false);
        gridView.setGlowColor(getThemedColor(Theme.key_dialogScrollGlow));
        addView(gridView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        gridView.setOnScrollListener(new RecyclerView.OnScrollListener() {

            boolean parentPinnedToTop;

            @Override
            public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                if (gridView.getChildCount() <= 0) {
                    return;
                }
                parentAlert.updateLayout(ChatAttachAlertColorsLayout.this, true, dy);
            }

            @Override
            public void onScrollStateChanged(RecyclerView recyclerView, int newState) {
                ChatAttachAlertLayoutHelper.onGridScrollStateChanged(parentAlert, gridView, newState);
            }
        });
        layoutManager = new GridLayoutManager(context, itemSize) {
            @Override
            public boolean supportsPredictiveItemAnimations() {
                return false;
            }

            @Override
            public void smoothScrollToPosition(RecyclerView recyclerView, RecyclerView.State state, int position) {
                LinearSmoothScroller linearSmoothScroller = ChatAttachAlertLayoutHelper.createAttachSmoothScroller(recyclerView, gridView, 7);
                linearSmoothScroller.setTargetPosition(position);
                startSmoothScroll(linearSmoothScroller);
            }
        };
        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
//                if (position == adapter.getItemCount() - 1) {
//                    return layoutManager.getSpanCount();
//                }
                return itemSize + (position % itemsPerRow != itemsPerRow - 1 ? AndroidUtilities.dp(5) : 0);
            }
        });
        gridView.setLayoutManager(layoutManager);
    }

    @Override
    void scrollToTop() {
        gridView.smoothScrollToPosition(0);
    }

    @Override
    int needsActionBar() {
        return 1;
    }

    @Override
    int getListTopPadding() {
        return gridView.getPaddingTop();
    }

    public int currentItemTop = 0;

    @Override
    int getCurrentItemTop() {
        int top = ChatAttachAlertLayoutHelper.getGridCurrentItemTop(gridView);
        currentItemTop = top == Integer.MAX_VALUE ? gridView.getPaddingTop() : top;
        return top;
    }

    @Override
    int getFirstOffset() {
        return getListTopPadding() + AndroidUtilities.dp(56);
    }

    @Override
    public void setTranslationY(float translationY) {
        super.setTranslationY(translationY);
        parentAlert.getSheetContainer().invalidate();
        invalidate();
    }

    @Override
    public void onPreMeasure(int availableWidth, int availableHeight) {
        itemsPerRow = ChatAttachAlertLayoutHelper.getGridItemsPerRow();
        ChatAttachAlertLayoutHelper.updateLayoutTopMargin(this);

        int itemSize = ChatAttachAlertLayoutHelper.getGridItemSize(availableWidth, itemsPerRow);
        if (this.itemSize != itemSize) {
            this.itemSize = itemSize;
            adapter.notifyDataSetChanged();
        }
        layoutManager.setSpanCount(ChatAttachAlertLayoutHelper.getGridSpanCount(itemSize, itemsPerRow));
        int paddingTop = ChatAttachAlertLayoutHelper.getGridPaddingTop(availableHeight);
        ChatAttachAlertLayoutHelper.updateGridPadding(gridView, paddingTop);
    }


    public void setDelegate(Consumer<Object> wallpaperConsumer) {
        this.wallpaperConsumer = wallpaperConsumer;
    }

    public void updateColors(boolean isDark) {
        adapter.wallpapers.clear();
        WallpapersListActivity.fillDefaultColors(adapter.wallpapers, isDark);
        adapter.notifyDataSetChanged();
    }

    private class Adapter extends RecyclerListView.SelectionAdapter {


        private Context mContext;
        private final ArrayList<Object> wallpapers = new ArrayList<>();

        public Adapter(Context context) {
            mContext = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() == 0;
        }

        @Override
        public int getItemCount() {
            return wallpapers.size();
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            WallpaperCell view = new WallpaperCell(mContext, 1) {
                @Override
                protected void onWallpaperClick(Object wallPaper, int index) {
                    if (wallpaperConsumer != null) {
                        wallpaperConsumer.accept(wallPaper);
                    }
                }
            };
            view.drawStubBackground = false;
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            WallpaperCell wallpaperCell = (WallpaperCell) holder.itemView;
            wallpaperCell.setParams(1, false, false);
            wallpaperCell.setSize(itemSize);

            Object object = wallpapers.get(position);
            wallpaperCell.setWallpaper(WallpapersListActivity.TYPE_COLOR, 0, object, null, null, false);
        }

        @Override
        public int getItemViewType(int position) {
            return 0;
        }
    }

    @Override
    void onShow(ChatAttachAlert.AttachAlertLayout previousLayout) {
        try {
            parentAlert.actionBar.getTitleTextView().setBuildFullLayout(true);
        } catch (Exception ignore) {}
        parentAlert.actionBar.setTitle(LocaleController.getString("SelectColor", R.string.SelectColor));
        layoutManager.scrollToPositionWithOffset(0, 0);
    }
}

