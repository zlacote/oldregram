package org.telegram.ui.Components;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ProfileActivity;

import java.util.ArrayList;

import com.exteragram.messenger.utils.ChatUtils;

public class StickerSetMenuHelper {

    public static ActionBarMenuItem createOptionsButton(Context context, Theme.ResourcesProvider resourcesProvider, ActionBarMenuItem.ActionBarMenuItemDelegate delegate) {
        ActionBarMenuItem optionsButton = new ActionBarMenuItem(context, null, 0, Theme.getColor(Theme.key_sheet_other, resourcesProvider), resourcesProvider);
        optionsButton.setLongClickEnabled(false);
        optionsButton.setSubMenuOpenSide(2);
        optionsButton.setIcon(R.drawable.ic_ab_other);
        optionsButton.setBackgroundDrawable(Theme.createSelectorDrawable(Theme.getColor(Theme.key_player_actionBarSelector, resourcesProvider), 1));
        optionsButton.addSubItem(1, R.drawable.msg_share, LocaleController.getString("StickersShare", R.string.StickersShare));
        optionsButton.addSubItem(2, R.drawable.msg_link, LocaleController.getString("CopyLink", R.string.CopyLink));
        optionsButton.addSubItem(3, R.drawable.msg_openprofile, LocaleController.getString("ChannelCreator", R.string.ChannelCreator));
        optionsButton.setOnClickListener(v -> optionsButton.toggleSubMenu());
        optionsButton.setDelegate(delegate);
        optionsButton.setContentDescription(LocaleController.getString("AccDescrMoreOptions", R.string.AccDescrMoreOptions));
        return optionsButton;
    }

    public static void onSubItemClick(
            int id,
            TLRPC.TL_messages_stickerSet stickerSet,
            BaseFragment fragment,
            Activity parentActivity,
            Context fallbackContext,
            FrameLayout containerView,
            int currentAccount,
            Theme.ResourcesProvider resourcesProvider,
            boolean adjustChatInsets,
            Runnable dismissAction) {
        String stickersUrl;
        if (stickerSet.set != null && stickerSet.set.emojis) {
            stickersUrl = "https://" + MessagesController.getInstance(currentAccount).linkPrefix + "/addemoji/" + stickerSet.set.short_name;
        } else {
            stickersUrl = "https://" + MessagesController.getInstance(currentAccount).linkPrefix + "/addstickers/" + stickerSet.set.short_name;
        }
        if (id == 1) {
            Context context = parentActivity;
            if (context == null && fragment != null) {
                context = fragment.getParentActivity();
            }
            if (context == null) {
                context = fallbackContext;
            }
            ShareAlert alert = new ShareAlert(context, null, stickersUrl, false, stickersUrl, false, resourcesProvider) {
                @Override
                public void dismissInternal() {
                    super.dismissInternal();
                    if (adjustChatInsets && fragment instanceof ChatActivity) {
                        AndroidUtilities.requestAdjustResize(fragment.getParentActivity(), fragment.getClassGuid());
                        if (((ChatActivity) fragment).getChatActivityEnterView().getVisibility() == View.VISIBLE) {
                            fragment.getFragmentView().requestLayout();
                        }
                    }
                }

                @Override
                protected void onSend(androidx.collection.LongSparseArray<TLRPC.Dialog> dids, int count, TLRPC.TL_forumTopic topic) {
                    AndroidUtilities.runOnUIThread(() -> {
                        UndoView undoView;
                        if (fragment instanceof ChatActivity) {
                            undoView = ((ChatActivity) fragment).getUndoView();
                        } else if (fragment instanceof ProfileActivity) {
                            undoView = ((ProfileActivity) fragment).getUndoView();
                        } else {
                            undoView = null;
                        }
                        if (undoView != null) {
                            if (dids.size() == 1) {
                                undoView.showWithAction(dids.valueAt(0).id, UndoView.ACTION_FWD_MESSAGES, count);
                            } else {
                                undoView.showWithAction(0, UndoView.ACTION_FWD_MESSAGES, count, dids.size(), null, null);
                            }
                        }
                    }, 100);
                }
            };
            if (fragment != null) {
                fragment.showDialog(alert);
                if (adjustChatInsets && fragment instanceof ChatActivity) {
                    alert.setCalcMandatoryInsets(((ChatActivity) fragment).isKeyboardVisible());
                }
            } else {
                alert.show();
            }
        } else if (id == 2) {
            try {
                AndroidUtilities.addToClipboard(stickersUrl);
                BulletinFactory.of(containerView, resourcesProvider).createCopyLinkBulletin().show();
            } catch (Exception e) {
                FileLog.e(e);
            }
        } else if (id == 3) {
            try {
                ChatUtils.searchById(stickerSet.set.id >> 32, user -> {
                    if (user != null) {
                        Bundle args = new Bundle();
                        args.putLong("user_id", user.id);
                        ProfileActivity newFragment = new ProfileActivity(args);
                        AndroidUtilities.runOnUIThread(() -> {
                            fragment.presentFragment(newFragment, false, false);
                            dismissAction.run();
                        });
                    } else {
                        AndroidUtilities.addToClipboard(ChatUtils.getOwnerIds(stickerSet.set.id));
                        BulletinFactory.of(containerView, resourcesProvider).createCopyBulletin(LocaleController.getString("TextCopied", R.string.TextCopied)).show();
                    }
                });
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
    }
}
