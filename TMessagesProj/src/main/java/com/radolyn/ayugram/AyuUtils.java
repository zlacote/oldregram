/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2023
 */

package com.radolyn.ayugram;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.provider.Settings.Secure;
import android.text.Html;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import androidx.core.util.Pair;
import com.exteragram.messenger.utils.LocaleUtils;
import androidx.media3.common.util.Log;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

public class AyuUtils {
    public static Pair<Integer, Integer> extractImageSizeFromName(String name) {
        if (TextUtils.isEmpty(name)) {
            return null;
        }

        var start = name.lastIndexOf("#") + 1;
        if (start == 0) {
            return null;
        }

        var end = name.lastIndexOf("@");
        if (end <= start) {
            return null;
        }

        try {
            var size = name.substring(start, end).split("x");
            if (size.length < 2) {
                return null;
            }
            var w = Integer.parseInt(size[0]);
            var h = Integer.parseInt(size[1]);

            return new Pair<>(w, h);
        } catch (Exception e) {
            Log.d("Regram", "extractImageSizeFromName fucked", e);
            return null;
        }
    }

    public static Pair<Integer, Integer> extractImageSizeFromFile(String path) {
        try {
            var options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, options);

            var w = options.outWidth;
            var h = options.outHeight;

            return new Pair<>(w, h);
        } catch (Exception e) {
            Log.d("Regram", "extractImageSizeFromFile fucked", e);
            return null;
        }
    }

    public static String getPackageName() {
        return ApplicationLoader.applicationContext.getPackageName();
    }

    @SuppressLint("HardwareIds")
    public static String getDeviceIdentifier() {
        return Secure.getString(ApplicationLoader.applicationContext.getContentResolver(), Secure.ANDROID_ID);
    }

    public static String getDeviceName() {
        return Build.MANUFACTURER + " " + Build.MODEL;
    }

    public static void killApplication(Activity activity) {
        activity.finishAndRemoveTask();
        int pid = android.os.Process.myPid();
        android.os.Process.killProcess(pid);
    }

    public static int getMinRealId(ArrayList<MessageObject> messages) {
        if (messages == null) {
            return Integer.MAX_VALUE;
        }
        for (int i = messages.size() - 1; i >= 0; i--) {
            var message = messages.get(i);
            if (message != null && message.getId() > 0 && message.isSent()) {
                return message.getId();
            }
        }

        return Integer.MAX_VALUE; // no questions
    }

    public static void shiftEntities(ArrayList<TLRPC.MessageEntity> entities, int offset) {
        if (entities == null || entities.isEmpty()) {
            return;
        }

        for (var entity : entities) {
            entity.offset += offset;
        }
    }

    public static CharSequence shortify(CharSequence text, int maxLength) {
        if (maxLength <= 0) {
            return "";
        }
        if (TextUtils.isEmpty(text) || text.length() <= maxLength) {
            return text;
        }

        return text.subSequence(0, maxLength - 1) + "…";
    }

    public static void blurify(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return;
        }

        if (!TextUtils.isEmpty(messageObject.messageOwner.message)) {
            if (messageObject.messageOwner.entities == null) {
                messageObject.messageOwner.entities = new ArrayList<>();
            }
            var entity = new TLRPC.TL_messageEntitySpoiler();
            entity.offset = 0;
            entity.length = messageObject.messageOwner.message.length();
            messageObject.messageOwner.entities.add(entity);
        }

        if (messageObject.messageOwner.media != null) {
            messageObject.messageOwner.media.spoiler = true;
        }
    }

    public static CharSequence htmlToString(String text) {
        if (text == null) {
            return "";
        }
        Spannable htmlParsed;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            htmlParsed = new SpannableString(Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY));
        } else {
            htmlParsed = new SpannableString(Html.fromHtml(text));
        }

        return LocaleUtils.formatWithURLs(htmlParsed);
    }

    public static boolean isMediaDownloadable(MessageObject message, boolean toGalleryOnly) {
        if (message == null || message.messageOwner == null || message.messageOwner.media == null) {
            return false;
        }

        if (message.messageOwner.media.photo instanceof TLRPC.TL_photoEmpty) {
            return false;
        }

        if (message.messageOwner.media.document instanceof TLRPC.TL_documentEmpty) {
            return false;
        }

        if (MessageObject.isMediaEmpty(message.messageOwner)) {
            return false;
        }

        var res = message.isSecretMedia() ||
                message.isGif() ||
                message.isNewGif() ||
                message.isRoundVideo() ||
                message.isVideo() ||
                message.isPhoto();

        if (toGalleryOnly || res) {
            return res;
        }

        return message.isDocument() ||
                message.isMusic() ||
                message.isVoice();
    }
}
