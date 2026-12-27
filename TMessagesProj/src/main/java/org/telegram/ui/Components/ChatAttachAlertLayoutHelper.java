package org.telegram.ui.Components;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.LinearSmoothScroller;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.PhotoViewer;

import java.util.ArrayList;

final class ChatAttachAlertLayoutHelper {

    private ChatAttachAlertLayoutHelper() {
    }

    static int getAttachLandscapePadding(int availableHeight) {
        if (!AndroidUtilities.isTablet() && AndroidUtilities.displaySize.x > AndroidUtilities.displaySize.y) {
            return (int) (availableHeight / 3.5f);
        }
        return (availableHeight / 5 * 2);
    }

    static int getAttachListPaddingTop(ChatAttachAlert parentAlert, int availableHeight) {
        if (parentAlert.sizeNotifierFrameLayout.measureKeyboardHeight() > AndroidUtilities.dp(20)) {
            parentAlert.setAllowNestedScroll(false);
            return AndroidUtilities.dp(8);
        }
        parentAlert.setAllowNestedScroll(true);
        return getAttachLandscapePadding(availableHeight);
    }

    static int getGridItemsPerRow() {
        if (AndroidUtilities.isTablet()) {
            return 4;
        }
        return AndroidUtilities.displaySize.x > AndroidUtilities.displaySize.y ? 4 : 3;
    }

    static int getGridItemSize(int availableWidth, int itemsPerRow) {
        return (availableWidth - AndroidUtilities.dp(6 * 2) - AndroidUtilities.dp(5 * 2)) / itemsPerRow;
    }

    static int getGridSpanCount(int itemSize, int itemsPerRow) {
        return Math.max(1, itemSize * itemsPerRow + AndroidUtilities.dp(5) * (itemsPerRow - 1));
    }

    static int getGridExtraSpace(int availableHeight, int itemSize, int itemsPerRow, int itemCount) {
        int rows = (int) Math.ceil((itemCount - 1) / (float) itemsPerRow);
        int contentSize = rows * itemSize + (rows - 1) * AndroidUtilities.dp(5);
        return Math.max(0, availableHeight - contentSize - ActionBar.getCurrentActionBarHeight() - AndroidUtilities.dp(48 + 12));
    }

    static int getGridPaddingTop(int availableHeight) {
        int paddingTop = getAttachLandscapePadding(availableHeight) - AndroidUtilities.dp(52);
        if (paddingTop < 0) {
            paddingTop = 0;
        }
        return paddingTop;
    }

    static void updateGridPadding(RecyclerView gridView, int paddingTop) {
        if (gridView.getPaddingTop() != paddingTop) {
            gridView.setPadding(AndroidUtilities.dp(6), paddingTop, AndroidUtilities.dp(6), AndroidUtilities.dp(48));
        }
    }

    static void updateLayoutTopMargin(View view) {
        ViewGroup.MarginLayoutParams layoutParams = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        layoutParams.topMargin = ActionBar.getCurrentActionBarHeight();
    }

    static int getGridCurrentItemTop(RecyclerListView gridView) {
        if (gridView.getChildCount() <= 0) {
            gridView.setTopGlowOffset(gridView.getPaddingTop());
            return Integer.MAX_VALUE;
        }
        View child = gridView.getChildAt(0);
        RecyclerListView.Holder holder = (RecyclerListView.Holder) gridView.findContainingViewHolder(child);
        int top = child.getTop();
        int newOffset = AndroidUtilities.dp(7);
        if (top >= AndroidUtilities.dp(7) && holder != null && holder.getAdapterPosition() == 0) {
            newOffset = top;
        }
        gridView.setTopGlowOffset(newOffset);
        return newOffset;
    }

    static RecyclerListView createPhotoGridView(Context context, ChatAttachAlert parentAlert, Theme.ResourcesProvider resourcesProvider) {
        return new RecyclerListView(context, resourcesProvider) {
            @Override
            public boolean onTouchEvent(MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN && e.getY() < parentAlert.scrollOffsetY[0] - AndroidUtilities.dp(80)) {
                    return false;
                }
                return super.onTouchEvent(e);
            }

            @Override
            public boolean onInterceptTouchEvent(MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN && e.getY() < parentAlert.scrollOffsetY[0] - AndroidUtilities.dp(80)) {
                    return false;
                }
                return super.onInterceptTouchEvent(e);
            }

            @Override
            protected void onLayout(boolean changed, int l, int t, int r, int b) {
                super.onLayout(changed, l, t, r, b);
                PhotoViewer.getInstance().checkCurrentImageVisibility();
            }
        };
    }

    static void onGridScrollStateChanged(ChatAttachAlert parentAlert, RecyclerListView gridView, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_IDLE) {
            int offset = AndroidUtilities.dp(13) + (parentAlert.selectedMenuItem != null ? AndroidUtilities.dp(parentAlert.selectedMenuItem.getAlpha() * 26) : 0);
            int backgroundPaddingTop = parentAlert.getBackgroundPaddingTop();
            int top = parentAlert.scrollOffsetY[0] - backgroundPaddingTop - offset;
            if (top + backgroundPaddingTop < ActionBar.getCurrentActionBarHeight()) {
                RecyclerListView.Holder holder = (RecyclerListView.Holder) gridView.findViewHolderForAdapterPosition(0);
                if (holder != null && holder.itemView.getTop() > AndroidUtilities.dp(7)) {
                    gridView.smoothScrollBy(0, holder.itemView.getTop() - AndroidUtilities.dp(7));
                }
            }
        }
    }

    static LinearSmoothScroller createAttachSmoothScroller(RecyclerView recyclerView, RecyclerListView listView, int topOffsetDp) {
        return new LinearSmoothScroller(recyclerView.getContext()) {
            @Override
            public int calculateDyToMakeVisible(View view, int snapPreference) {
                int dy = super.calculateDyToMakeVisible(view, snapPreference);
                dy -= (listView.getPaddingTop() - AndroidUtilities.dp(topOffsetDp));
                return dy;
            }

            @Override
            protected int calculateTimeForDeceleration(int dx) {
                return super.calculateTimeForDeceleration(dx) * 2;
            }
        };
    }

    static String[] getSearchStrings(String search1) {
        String search2 = LocaleController.getInstance().getTranslitString(search1);
        if (search1.equals(search2) || search2.length() == 0) {
            search2 = null;
        }
        String[] search = new String[1 + (search2 != null ? 1 : 0)];
        search[0] = search1;
        if (search2 != null) {
            search[1] = search2;
        }
        return search;
    }

    static void addSearchFieldThemeDescriptions(ArrayList<ThemeDescription> themeDescriptions, SearchField searchField) {
        themeDescriptions.add(new ThemeDescription(searchField.getSearchBackground(), ThemeDescription.FLAG_BACKGROUNDFILTER, null, null, null, null, Theme.key_dialogSearchBackground));
        themeDescriptions.add(new ThemeDescription(searchField, ThemeDescription.FLAG_IMAGECOLOR, new Class[]{SearchField.class}, new String[]{"searchIconImageView"}, null, null, null, Theme.key_dialogSearchIcon));
        themeDescriptions.add(new ThemeDescription(searchField, ThemeDescription.FLAG_IMAGECOLOR, new Class[]{SearchField.class}, new String[]{"clearSearchImageView"}, null, null, null, Theme.key_dialogSearchIcon));
        themeDescriptions.add(new ThemeDescription(searchField.getSearchEditText(), ThemeDescription.FLAG_TEXTCOLOR, null, null, null, null, Theme.key_dialogSearchText));
        themeDescriptions.add(new ThemeDescription(searchField.getSearchEditText(), ThemeDescription.FLAG_HINTTEXTCOLOR, null, null, null, null, Theme.key_dialogSearchHint));
        themeDescriptions.add(new ThemeDescription(searchField.getSearchEditText(), ThemeDescription.FLAG_CURSORCOLOR, null, null, null, null, Theme.key_featuredStickers_addedIcon));
    }

    static void addAttachListViewThemeDescriptions(ArrayList<ThemeDescription> themeDescriptions, RecyclerListView listView) {
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_LISTGLOWCOLOR, null, null, null, null, Theme.key_dialogScrollGlow));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_SELECTOR, null, null, null, null, Theme.key_listSelector));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{View.class}, Theme.dividerPaint, null, null, Theme.key_divider));
    }

    static void addEmptyViewThemeDescriptions(ArrayList<ThemeDescription> themeDescriptions, EmptyTextProgressView emptyView) {
        themeDescriptions.add(new ThemeDescription(emptyView, ThemeDescription.FLAG_TEXTCOLOR, null, null, null, null, Theme.key_emptyListPlaceholder));
        themeDescriptions.add(new ThemeDescription(emptyView, ThemeDescription.FLAG_PROGRESSBAR, null, null, null, null, Theme.key_progressCircle));
    }
}
