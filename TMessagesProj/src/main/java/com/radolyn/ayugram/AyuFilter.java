/*
 * This is the source code of AyuGram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright @Radolyn, 2023
 */

package com.radolyn.ayugram;

import android.text.TextUtils;
import android.util.LongSparseArray;
import android.util.SparseBooleanArray;
import com.exteragram.messenger.utils.ChatUtils;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;

import java.util.ArrayList;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class AyuFilter {
    private static final int MAX_CACHED_DIALOGS = 128;
    private static final int MAX_CACHED_MESSAGES_PER_DIALOG = 512;

    private static final Object cacheLock = new Object();
    private static volatile ArrayList<Pattern> patterns;
    private static LongSparseArray<SparseBooleanArray> filteredCache = new LongSparseArray<>();

    public static void rebuildCache() {
        var filters = AyuConfig.getRegexFilters();

        var flags = Pattern.MULTILINE;
        if (AyuConfig.regexFiltersCaseInsensitive) {
            flags |= Pattern.CASE_INSENSITIVE;
        }

        var nextPatterns = new ArrayList<Pattern>(filters.size());
        for (var filter : filters) {
            if (TextUtils.isEmpty(filter)) {
                continue;
            }
            try {
                nextPatterns.add(Pattern.compile(filter, flags));
            } catch (PatternSyntaxException e) {
                FileLog.e("Invalid regex filter skipped: " + filter, e);
            }
        }

        synchronized (cacheLock) {
            patterns = nextPatterns;
            filteredCache = new LongSparseArray<>();
        }
    }

    private static boolean isFiltered(CharSequence text, ArrayList<Pattern> activePatterns) {
        if (TextUtils.isEmpty(text)) {
            return false;
        }

        for (int i = 0, size = activePatterns.size(); i < size; i++) {
            if (activePatterns.get(i).matcher(text).find()) {
                return true;
            }
        }

        return false;
    }

    public static boolean isFiltered(MessageObject msg, MessageObject.GroupedMessages group) {
        if (!AyuConfig.regexFiltersEnabled || msg == null) {
            return false;
        }

        var activePatterns = patterns;
        if (activePatterns == null) {
            rebuildCache();
            activePatterns = patterns;
        }

        if (activePatterns == null || activePatterns.isEmpty()) {
            return false;
        }

        var dialogId = msg.getDialogId();
        var msgId = msg.getId();
        synchronized (cacheLock) {
            var cached = filteredCache.get(dialogId);
            if (cached != null) {
                var idx = cached.indexOfKey(msgId);
                if (idx >= 0) {
                    return cached.valueAt(idx);
                }
            }
        }

        var res = isFiltered(ChatUtils.getMessageText(msg, group), activePatterns);

        synchronized (cacheLock) {
            if (patterns != activePatterns) {
                return res;
            }
            var cached = filteredCache.get(dialogId);
            if (cached == null) {
                if (filteredCache.size() >= MAX_CACHED_DIALOGS) {
                    filteredCache.clear();
                }
                cached = new SparseBooleanArray();
                filteredCache.put(dialogId, cached);
            } else if (cached.size() >= MAX_CACHED_MESSAGES_PER_DIALOG) {
                cached.clear();
            }

            cached.put(msgId, res);

            if (group != null && group.messages != null && !group.messages.isEmpty()) {
                for (int i = 0, size = group.messages.size(); i < size; i++) {
                    cached.put(group.messages.get(i).getId(), res);
                }
            }
        }

        return res;
    }
}
