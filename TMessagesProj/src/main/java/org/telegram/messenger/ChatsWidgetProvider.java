package org.telegram.messenger;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.widget.RemoteViewsService;

import org.telegram.ui.EditWidgetActivity;

import java.util.ArrayList;

public class ChatsWidgetProvider extends BaseWidgetProvider {

    @Override
    protected Class<? extends RemoteViewsService> getServiceClass() {
        return ChatsWidgetService.class;
    }

    @Override
    protected int getWidgetType() {
        return EditWidgetActivity.TYPE_CHATS;
    }

    @Override
    protected int getCellSize() {
        return 72;
    }

    @Override
    protected int getItemCount(ArrayList<Long> selectedDialogs) {
        return selectedDialogs.size();
    }

    @Override
    protected int getLayoutId(int level) {
        switch (level) {
            case 1:
                return R.layout.shortcut_widget_layout_1;
            case 2:
                return R.layout.shortcut_widget_layout_2;
            case 3:
                return R.layout.shortcut_widget_layout_3;
            default:
                return R.layout.shortcut_widget_layout_4;
        }
    }

    public static void updateWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        updateWidget(new ChatsWidgetProvider(), context, appWidgetManager, appWidgetId);
    }
}
