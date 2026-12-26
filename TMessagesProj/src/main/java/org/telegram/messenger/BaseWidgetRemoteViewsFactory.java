package org.telegram.messenger;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import androidx.collection.LongSparseArray;

import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AvatarDrawable;

import java.io.File;
import java.util.ArrayList;

abstract class BaseWidgetRemoteViewsFactory implements RemoteViewsService.RemoteViewsFactory {

    protected ArrayList<Long> dids = new ArrayList<>();
    protected Context mContext;
    protected int appWidgetId;
    protected AccountInstance accountInstance;
    private Paint roundPaint;
    private RectF bitmapRect;
    protected LongSparseArray<TLRPC.Dialog> dialogs = new LongSparseArray<>();
    protected boolean deleted;

    protected BaseWidgetRemoteViewsFactory(Context context, Intent intent) {
        mContext = context;
        Theme.createDialogsResources(context);
        appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        SharedPreferences preferences = context.getSharedPreferences("shortcut_widget", Activity.MODE_PRIVATE);
        int accountId = preferences.getInt("account" + appWidgetId, -1);
        if (accountId >= 0) {
            accountInstance = AccountInstance.getInstance(accountId);
        }
        deleted = preferences.getBoolean("deleted" + appWidgetId, false) || accountInstance == null;
    }

    /** Widget type used by EditWidgetActivity and MessagesStorage#getWidgetDialogs. */
    protected abstract int getWidgetType();

    /** String resource shown on the "edit widget" item. */
    protected abstract int getEditItemStringRes();

    /** Called at the start of onDataSetChanged, before the account check. */
    protected void clearExtraState() {
    }

    /** Called after users/chats/messages have been fetched and put into controllers. */
    protected void onWidgetDialogsLoaded(LongSparseArray<TLRPC.Message> messages) {
    }

    @Override
    public void onCreate() {
        ApplicationLoader.postInitApplication();
    }

    @Override
    public void onDestroy() {

    }

    @Override
    public RemoteViews getLoadingView() {
        return null;
    }

    @Override
    public int getViewTypeCount() {
        return 2;
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    @Override
    public void onDataSetChanged() {
        dids.clear();
        clearExtraState();
        if (accountInstance == null || !accountInstance.getUserConfig().isClientActivated()) {
            return;
        }
        ArrayList<TLRPC.User> users = new ArrayList<>();
        ArrayList<TLRPC.Chat> chats = new ArrayList<>();
        LongSparseArray<TLRPC.Message> messages = new LongSparseArray<>();
        accountInstance.getMessagesStorage().getWidgetDialogs(appWidgetId, getWidgetType(), dids, dialogs, messages, users, chats);
        accountInstance.getMessagesController().putUsers(users, true);
        accountInstance.getMessagesController().putChats(chats, true);
        onWidgetDialogsLoaded(messages);
    }

    protected RemoteViews getDeletedView() {
        RemoteViews rv = new RemoteViews(mContext.getPackageName(), R.layout.widget_deleted);
        rv.setTextViewText(R.id.widget_deleted_text, LocaleController.getString("WidgetLoggedOff", R.string.WidgetLoggedOff));
        return rv;
    }

    protected RemoteViews getEditItemView() {
        RemoteViews rv = new RemoteViews(mContext.getPackageName(), R.layout.widget_edititem);
        rv.setTextViewText(R.id.widget_edititem_text, LocaleController.getString(getEditItemStringRes()));
        Bundle extras = new Bundle();
        extras.putInt("appWidgetId", appWidgetId);
        extras.putInt("appWidgetType", getWidgetType());
        extras.putInt("currentAccount", accountInstance.getCurrentAccount());
        Intent fillInIntent = new Intent();
        fillInIntent.putExtras(extras);
        rv.setOnClickFillInIntent(R.id.widget_edititem, fillInIntent);
        return rv;
    }

    protected void setAvatar(RemoteViews rv, int imageViewId, TLRPC.User user, TLRPC.Chat chat, TLRPC.FileLocation photoPath) {
        try {
            Bitmap bitmap = null;
            if (photoPath != null) {
                File path = FileLoader.getInstance(UserConfig.selectedAccount).getPathToAttach(photoPath, true);
                bitmap = BitmapFactory.decodeFile(path.toString());
            }

            int size = AndroidUtilities.dp(48);
            Bitmap result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            result.eraseColor(Color.TRANSPARENT);
            Canvas canvas = new Canvas(result);
            if (bitmap == null) {
                AvatarDrawable avatarDrawable;
                if (user != null) {
                    avatarDrawable = new AvatarDrawable(user);
                    if (UserObject.isReplyUser(user)) {
                        avatarDrawable.setAvatarType(AvatarDrawable.AVATAR_TYPE_REPLIES);
                    } else if (UserObject.isUserSelf(user)) {
                        avatarDrawable.setAvatarType(AvatarDrawable.AVATAR_TYPE_SAVED);
                    }
                } else {
                    avatarDrawable = new AvatarDrawable(chat);
                }
                avatarDrawable.setBounds(0, 0, size, size);
                avatarDrawable.draw(canvas);
            } else {
                BitmapShader shader = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                if (roundPaint == null) {
                    roundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    bitmapRect = new RectF();
                }
                float scale = size / (float) bitmap.getWidth();
                canvas.save();
                canvas.scale(scale, scale);
                roundPaint.setShader(shader);
                bitmapRect.set(0, 0, bitmap.getWidth(), bitmap.getHeight());
                canvas.drawRoundRect(bitmapRect, bitmap.getWidth(), bitmap.getHeight(), roundPaint);
                canvas.restore();
            }
            canvas.setBitmap(null);
            rv.setImageViewBitmap(imageViewId, result);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    protected void setClickFillInIntent(RemoteViews rv, int viewId, long id) {
        Bundle extras = new Bundle();
        if (DialogObject.isUserDialog(id)) {
            extras.putLong("userId", id);
        } else {
            extras.putLong("chatId", -id);
        }
        extras.putInt("currentAccount", accountInstance.getCurrentAccount());

        Intent fillInIntent = new Intent();
        fillInIntent.putExtras(extras);
        rv.setOnClickFillInIntent(viewId, fillInIntent);
    }
}
