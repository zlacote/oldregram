package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.ChatListItemAnimator;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;

import java.util.function.Consumer;

public class BotWebViewUtils {
    public final static int POLL_PERIOD = 60000;

    public interface ColorResolver {
        int getColor(int key);
    }

    public interface ProlongCallback {
        void onResult(TLRPC.TL_error error);
    }

    public static void fillThemeParams(TLRPC.TL_messages_requestWebView req, int bgColorKey, ColorResolver resolver) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("bg_color", resolver.getColor(bgColorKey));
            jsonObject.put("secondary_bg_color", resolver.getColor(Theme.key_windowBackgroundGray));
            jsonObject.put("text_color", resolver.getColor(Theme.key_windowBackgroundWhiteBlackText));
            jsonObject.put("hint_color", resolver.getColor(Theme.key_windowBackgroundWhiteHintText));
            jsonObject.put("link_color", resolver.getColor(Theme.key_windowBackgroundWhiteLinkText));
            jsonObject.put("button_color", resolver.getColor(Theme.key_featuredStickers_addButton));
            jsonObject.put("button_text_color", resolver.getColor(Theme.key_featuredStickers_buttonText));

            req.theme_params = new TLRPC.TL_dataJSON();
            req.theme_params.data = jsonObject.toString();
            req.flags |= 4;
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public static void attachProgressListener(BotWebViewContainer webViewContainer, ChatAttachAlertBotWebViewLayout.WebProgressView progressView, Runnable onComplete) {
        webViewContainer.setWebViewProgressListener(progress -> {
            progressView.setLoadProgressAnimated(progress);
            if (progress == 1f) {
                ValueAnimator animator = ValueAnimator.ofFloat(1, 0).setDuration(200);
                animator.setInterpolator(CubicBezierInterpolator.DEFAULT);
                animator.addUpdateListener(animation -> progressView.setAlpha((Float) animation.getAnimatedValue()));
                animator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        progressView.setVisibility(View.GONE);
                    }
                });
                animator.start();
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
    }

    public static void reloadWebView(BotWebViewContainer webViewContainer, ChatAttachAlertBotWebViewLayout.WebProgressView progressView, int currentAccount, long botId, ActionBarMenuSubItem settingsItem) {
        if (webViewContainer.getWebView() != null) {
            webViewContainer.getWebView().animate().cancel();
            webViewContainer.getWebView().animate().alpha(0).start();
        }

        progressView.setLoadProgress(0);
        progressView.setAlpha(1f);
        progressView.setVisibility(View.VISIBLE);

        webViewContainer.setBotUser(MessagesController.getInstance(currentAccount).getUser(botId));
        webViewContainer.loadFlickerAndSettingsItem(currentAccount, botId, settingsItem);
        webViewContainer.reload();
    }

    public static void requestProlongWebView(int currentAccount, long botId, long peerId, long queryId, boolean silent, int replyToMsgId, ProlongCallback callback) {
        TLRPC.TL_messages_prolongWebView prolongWebView = new TLRPC.TL_messages_prolongWebView();
        prolongWebView.bot = MessagesController.getInstance(currentAccount).getInputUser(botId);
        prolongWebView.peer = MessagesController.getInstance(currentAccount).getInputPeer(peerId);
        prolongWebView.query_id = queryId;
        prolongWebView.silent = silent;
        if (replyToMsgId != 0) {
            prolongWebView.reply_to_msg_id = replyToMsgId;
            prolongWebView.flags |= 1;
        }
        if (peerId < 0) {
            TLRPC.ChatFull chatFull = MessagesController.getInstance(currentAccount).getChatFull(-peerId);
            if (chatFull != null) {
                TLRPC.Peer peer = chatFull.default_send_as;
                if (peer != null) {
                    prolongWebView.send_as = MessagesController.getInstance(currentAccount).getInputPeer(peer);
                    prolongWebView.flags |= 8192;
                }
            }
        }

        ConnectionsManager.getInstance(currentAccount).sendRequest(prolongWebView, (response, error) -> AndroidUtilities.runOnUIThread(() -> callback.onResult(error)));
    }

    public static boolean checkCloseConfirmation(Context context, int currentAccount, long botId, boolean needCloseConfirmation, int redButtonColor, Runnable onDismiss) {
        if (needCloseConfirmation) {
            String botName = null;
            TLRPC.User user = MessagesController.getInstance(currentAccount).getUser(botId);
            if (user != null) {
                botName = ContactsController.formatName(user.first_name, user.last_name);
            }
            AlertDialog dialog = new AlertDialog.Builder(context)
                    .setTitle(botName)
                    .setMessage(LocaleController.getString(R.string.BotWebViewChangesMayNotBeSaved))
                    .setPositiveButton(LocaleController.getString(R.string.BotWebViewCloseAnyway), (dialog2, which) -> onDismiss.run())
                    .setNegativeButton(LocaleController.getString(R.string.Cancel), null)
                    .create();
            dialog.show();
            TextView textView = (TextView) dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            textView.setTextColor(redButtonColor);
            return false;
        } else {
            onDismiss.run();
            return true;
        }
    }

    public static ValueAnimator createWebViewScrollAnimator(final BotWebViewContainer webViewContainer, int fromY, int toY, final Consumer<ValueAnimator> onFinished) {
        final ValueAnimator animator = ValueAnimator.ofInt(fromY, toY).setDuration(250);
        animator.setInterpolator(ChatListItemAnimator.DEFAULT_INTERPOLATOR);
        animator.addUpdateListener(animation -> {
            int val = (int) animation.getAnimatedValue();
            if (webViewContainer.getWebView() != null) {
                webViewContainer.getWebView().setScrollY(val);
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (webViewContainer.getWebView() != null) {
                    webViewContainer.getWebView().setScrollY(toY);
                }
                if (onFinished != null) {
                    onFinished.accept(animator);
                }
            }
        });
        return animator;
    }
}
