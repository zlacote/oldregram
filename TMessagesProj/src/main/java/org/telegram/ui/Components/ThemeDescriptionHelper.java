package org.telegram.ui.Components;

import android.view.View;

import org.telegram.ui.Cells.ManageChatUserCell;

public final class ThemeDescriptionHelper {

    private ThemeDescriptionHelper() {
    }

    public static void updateManageChatUserCells(RecyclerListView listView) {
        if (listView != null) {
            int count = listView.getChildCount();
            for (int a = 0; a < count; a++) {
                View child = listView.getChildAt(a);
                if (child instanceof ManageChatUserCell) {
                    ((ManageChatUserCell) child).update(0);
                }
            }
        }
    }
}
