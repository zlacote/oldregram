package org.telegram.ui.Components;

import android.view.View;

public class TabsAnimationHelper {

    public static final int STATE_IDLE = 0;
    public static final int STATE_IN_PROGRESS = 1;
    public static final int STATE_CANCELLED = 2;

    public static int checkTabsAnimationInProgress(View[] pages, boolean tabsAnimationInProgress, boolean backAnimation, boolean animatingForward) {
        if (tabsAnimationInProgress) {
            boolean cancel = false;
            if (backAnimation) {
                if (Math.abs(pages[0].getTranslationX()) < 1) {
                    pages[0].setTranslationX(0);
                    pages[1].setTranslationX(pages[0].getMeasuredWidth() * (animatingForward ? 1 : -1));
                    cancel = true;
                }
            } else if (Math.abs(pages[1].getTranslationX()) < 1) {
                pages[0].setTranslationX(pages[0].getMeasuredWidth() * (animatingForward ? -1 : 1));
                pages[1].setTranslationX(0);
                cancel = true;
            }
            if (cancel) {
                return STATE_CANCELLED;
            }
            return STATE_IN_PROGRESS;
        }
        return STATE_IDLE;
    }
}
