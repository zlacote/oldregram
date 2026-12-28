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
import org.telegram.messenger.MessageObject;

import java.util.ArrayList;
import java.util.regex.Pattern;

public class AyuFilter {
    private static ArrayList<Pattern> patterns;
    private static LongSparseArray<SparseBooleanArray> filteredCache;

    public static void rebuildCache() {
        var filters = AyuConfig.getRegexFilters();

        var flags = Pattern.MULTILINE;
        if (AyuConfig.regexFiltersCaseInsensitive) {
            flags |= Pattern.CASE_INSENSITIVE;
        }

        var nextPatterns = new ArrayList<Pattern>(filters.size());
        for (var filter : filters) {
            nextPatterns.add(Pattern.compile(filter, flags));
        }

        patterns = nextPatterns;
        filteredCache = new LongSparseArray<>();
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

        if (patterns == null) {
            rebuildCache();
        }

        var activePatterns = patterns;
        if (activePatterns.isEmpty()) {
            return false;
        }

        var dialogId = msg.getDialogId();
        var msgId = msg.getId();
        var cached = filteredCache.get(dialogId);
        if (cached != null) {
            var idx = cached.indexOfKey(msgId);
            if (idx >= 0) {
                return cached.valueAt(idx);
            }
        }

        var res = isFiltered(ChatUtils.getMessageText(msg, group), activePatterns);

        if (cached == null) {
            cached = new SparseBooleanArray();
            filteredCache.put(dialogId, cached);
        }

        cached.put(msgId, res);

        if (group != null && group.messages != null && !group.messages.isEmpty()) {
            for (int i = 0, size = group.messages.size(); i < size; i++) {
                cached.put(group.messages.get(i).getId(), res);
            }
        }

        return res;
    }
}
