/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @immat0x1, 2023

*/

package com.exteragram.messenger.utils;

import android.net.Uri;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONTokener;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DispatchQueue;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LanguageDetector;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.Utilities;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;

public class TranslatorUtils {

    private static final int HTTP_CONNECT_TIMEOUT_MS = 15000;
    private static final int HTTP_READ_TIMEOUT_MS = 15000;
    private static final Object queueLock = new Object();
    private static volatile boolean queueStarted;

    public static final DispatchQueue translateQueue = new DispatchQueue("translateQueue", false);

    public static final String[] deviceModels = {
            "Galaxy S6", "Galaxy S7", "Galaxy S8", "Galaxy S9", "Galaxy S10", "Galaxy S21",
            "Pixel 3", "Pixel 4", "Pixel 5",
            "OnePlus 6", "OnePlus 7", "OnePlus 8", "OnePlus 9", "Xperia XZ", "Xperia XZ2", "Xperia XZ3", "Xperia 1", "Xperia 5", "Xperia 10", "Xperia L4"
    };
    private static final String[] chromeVersions = {
            "111.0.5563.57", "94.0.4606.81", "80.0.3987.119", "69.0.3497.100", "92.0.4515.159", "71.0.3578.99"
    };

    public static String formatUserAgent() {
        String androidVersion = String.valueOf(Utilities.random.nextInt(7) + 6);
        String deviceModel = deviceModels[Utilities.random.nextInt(deviceModels.length)];
        String chromeVersion = chromeVersions[Utilities.random.nextInt(chromeVersions.length)];
        return String.format("Mozilla/5.0 (Linux; Android %s; %s) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/%s Mobile Safari/537.36", androidVersion, deviceModel, chromeVersion);
    }

    static String httpGetUtf8(String url) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URI(url).toURL().openConnection();
        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(HTTP_CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(HTTP_READ_TIMEOUT_MS);
            connection.setRequestProperty("User-Agent", formatUserAgent());
            connection.setRequestProperty("Content-Type", "application/json");

            StringBuilder textBuilder = new StringBuilder();
            char[] buffer = new char[4096];
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                int read;
                while ((read = reader.read(buffer)) != -1) {
                    textBuilder.append(buffer, 0, read);
                }
            }
            return textBuilder.toString();
        } finally {
            connection.disconnect();
        }
    }

    public interface OnTranslationSuccess {
        void run(CharSequence translated);
    }

    public interface OnTranslationFail {
        void run();
    }

    // todo
    public static void translate(MessageObject messageObject) {
    }

    public static void translate(CharSequence text, String toLang, OnTranslationSuccess onSuccess, OnTranslationFail onFail) {
        if (TextUtils.isEmpty(text)) {
            return;
        }
        if (LanguageDetector.hasSupport()) {
            LanguageDetector.detectLanguage(text.toString(), lng -> {
                String fromLang = "auto";
                if (lng != null && !lng.equals("und")) {
                    fromLang = lng;
                }
                translate(text, fromLang, toLang, onSuccess, onFail);
            }, e -> {
                FileLog.e(e);
                translate(text, "auto", toLang, onSuccess, onFail);
            });
        } else {
            translate(text, "auto", toLang, onSuccess, onFail);
        }
    }

    public static void translate(CharSequence text, String fromLang, String toLang, OnTranslationSuccess onSuccess, OnTranslationFail onFail) {
        if (TextUtils.isEmpty(text)) {
            return;
        }
        if (!queueStarted) {
            synchronized (queueLock) {
                if (!queueStarted) {
                    if (!translateQueue.isAlive()) {
                        translateQueue.start();
                    }
                    queueStarted = true;
                }
            }
        }
        String safeFromLang = TextUtils.isEmpty(fromLang) ? "auto" : fromLang;
        String safeToLang = toLang != null ? toLang : "";
        translateQueue.postRunnable(() -> {
            try {
                String uri = "https://translate.googleapis.com/translate_a/single?client=gtx&sl="
                        + Uri.encode(safeFromLang)
                        + "&tl=" + Uri.encode(safeToLang)
                        + "&dt=t&ie=UTF-8&oe=UTF-8&otf=1&ssel=0&tsel=0&kc=7&dt=at&dt=bd&dt=ex&dt=ld&dt=md&dt=qca&dt=rw&dt=rm&dt=ss&q="
                        + Uri.encode(text.toString());

                String responseBody = httpGetUtf8(uri);
                JSONTokener tokener = new JSONTokener(responseBody);
                JSONArray array = new JSONArray(tokener);
                JSONArray array1 = array.getJSONArray(0);
                StringBuilder result = new StringBuilder();
                for (int i = 0; i < array1.length(); ++i) {
                    String blockText = array1.getJSONArray(i).getString(0);
                    if (blockText != null && !blockText.equals("null"))
                        result.append(blockText);
                }
                if (text.length() > 0 && text.charAt(0) == '\n') result.insert(0, "\n");
                if (onSuccess != null)
                    AndroidUtilities.runOnUIThread(() -> onSuccess.run(result.toString()));
            } catch (Exception e) {
                FileLog.e(e);
                if (onFail != null)
                    AndroidUtilities.runOnUIThread(onFail::run);
            }
        });
    }
}
