package org.telegram.ui.Adapters;

import android.text.TextUtils;
import android.util.LongSparseArray;
import android.util.SparseArray;
import android.util.SparseIntArray;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Cells.StickerSetNameCell;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

public abstract class BaseStickersSearchAdapter extends RecyclerListView.SelectionAdapter {

    protected final SparseArray<Object> rowStartPack = new SparseArray<>();
    public final SparseArray<Object> cache = new SparseArray<>();
    protected final SparseArray<Object> cacheParent = new SparseArray<>();
    protected final SparseIntArray positionToRow = new SparseIntArray();
    protected final SparseArray<String> positionToEmoji = new SparseArray<>();
    public int totalItems;

    protected ArrayList<TLRPC.StickerSetCovered> serverPacks = new ArrayList<>();
    protected ArrayList<TLRPC.TL_messages_stickerSet> localPacks = new ArrayList<>();
    protected HashMap<TLRPC.TL_messages_stickerSet, Boolean> localPacksByShortName = new HashMap<>();
    protected HashMap<TLRPC.TL_messages_stickerSet, Integer> localPacksByName = new HashMap<>();
    protected HashMap<ArrayList<TLRPC.Document>, String> emojiStickers = new HashMap<>();
    protected ArrayList<ArrayList<TLRPC.Document>> emojiArrays = new ArrayList<>();
    public SparseArray<TLRPC.StickerSetCovered> positionsToSets = new SparseArray<>();

    protected int reqId;
    protected int reqId2;
    protected int emojiSearchId;
    protected boolean cleared;
    public String searchQuery;

    protected abstract int getAccount();

    protected abstract int getStickersPerRow();

    protected abstract String[] getLastSearchKeyboardLanguage();

    protected abstract void setLastSearchKeyboardLanguage(String[] language);

    protected boolean hasLeadingSearchRow() {
        return false;
    }

    protected void clearSearchCollections() {
        emojiStickers.clear();
        emojiArrays.clear();
        localPacks.clear();
        serverPacks.clear();
        localPacksByShortName.clear();
        localPacksByName.clear();
    }

    protected void clearSearchResultsIfNeeded() {
        if (cleared) {
            return;
        }
        cleared = true;
        clearSearchCollections();
    }

    protected void cancelPendingRequests() {
        if (reqId != 0) {
            ConnectionsManager.getInstance(getAccount()).cancelRequest(reqId, true);
            reqId = 0;
        }
        if (reqId2 != 0) {
            ConnectionsManager.getInstance(getAccount()).cancelRequest(reqId2, true);
            reqId2 = 0;
        }
    }

    protected static String normalizeEmojiQuery(String query) {
        CharSequence emoji = query;
        int length = emoji.length();
        for (int a = 0; a < length; a++) {
            if (a < length - 1 && (emoji.charAt(a) == 0xD83C && emoji.charAt(a + 1) >= 0xDFFB && emoji.charAt(a + 1) <= 0xDFFF || emoji.charAt(a) == 0x200D && (emoji.charAt(a + 1) == 0x2640 || emoji.charAt(a + 1) == 0x2642))) {
                emoji = TextUtils.concat(emoji.subSequence(0, a), emoji.subSequence(a + 2, emoji.length()));
                length -= 2;
                a--;
            } else if (emoji.charAt(a) == 0xfe0f) {
                emoji = TextUtils.concat(emoji.subSequence(0, a), emoji.subSequence(a + 1, emoji.length()));
                length--;
                a--;
            }
        }
        return emoji.toString();
    }

    protected HashMap<String, ArrayList<TLRPC.Document>> addEmojiStickersFromAll(
            String query,
            ArrayList<TLRPC.Document> emojiStickersArray,
            LongSparseArray<TLRPC.Document> emojiStickersMap,
            HashMap<ArrayList<TLRPC.Document>, String> emojiStickersOut,
            ArrayList<ArrayList<TLRPC.Document>> emojiArraysOut,
            String putKey,
            Runnable beforeAdd) {
        HashMap<String, ArrayList<TLRPC.Document>> allStickers = MediaDataController.getInstance(getAccount()).getAllStickers();
        if (query.length() <= 14) {
            String emoji = normalizeEmojiQuery(query);
            ArrayList<TLRPC.Document> newStickers = allStickers != null ? allStickers.get(emoji) : null;
            if (newStickers != null && !newStickers.isEmpty()) {
                if (beforeAdd != null) {
                    beforeAdd.run();
                }
                emojiStickersArray.addAll(newStickers);
                for (int a = 0, size = newStickers.size(); a < size; a++) {
                    TLRPC.Document document = newStickers.get(a);
                    emojiStickersMap.put(document.id, document);
                }
                emojiStickersOut.put(emojiStickersArray, putKey);
                emojiArraysOut.add(emojiStickersArray);
            }
        }
        return allStickers;
    }

    protected void addEmojiSuggestions(
            String query,
            HashMap<String, ArrayList<TLRPC.Document>> allStickers,
            HashMap<ArrayList<TLRPC.Document>, String> emojiStickersOut,
            ArrayList<ArrayList<TLRPC.Document>> emojiArraysOut,
            int lastId,
            Runnable beforeAdd,
            boolean runOnDoneWhenSkipped,
            Utilities.Callback<Boolean> onDone) {
        if (allStickers != null && !allStickers.isEmpty() && query.length() > 1) {
            String[] newLanguage = AndroidUtilities.getCurrentKeyboardLanguage();
            if (!Arrays.equals(getLastSearchKeyboardLanguage(), newLanguage)) {
                MediaDataController.getInstance(getAccount()).fetchNewEmojiKeywords(newLanguage);
            }
            setLastSearchKeyboardLanguage(newLanguage);
            MediaDataController.getInstance(getAccount()).getEmojiSuggestions(getLastSearchKeyboardLanguage(), query, false, (param, alias) -> {
                if (lastId != emojiSearchId) {
                    return;
                }
                boolean added = false;
                for (int a = 0, size = param.size(); a < size; a++) {
                    String emoji = param.get(a).emoji;
                    ArrayList<TLRPC.Document> newStickers = allStickers.get(emoji);
                    if (newStickers != null && !newStickers.isEmpty()) {
                        if (beforeAdd != null) {
                            beforeAdd.run();
                        }
                        if (!emojiStickersOut.containsKey(newStickers)) {
                            emojiStickersOut.put(newStickers, emoji);
                            emojiArraysOut.add(newStickers);
                            added = true;
                        }
                    }
                }
                if (onDone != null) {
                    onDone.run(added);
                }
            }, false);
        } else if (runOnDoneWhenSkipped && onDone != null) {
            onDone.run(false);
        }
    }

    protected void collectLocalPacks(
            ArrayList<TLRPC.TL_messages_stickerSet> outPacks,
            HashMap<TLRPC.TL_messages_stickerSet, Boolean> outByShortName,
            HashMap<TLRPC.TL_messages_stickerSet, Integer> outByName,
            int type,
            boolean filterPremium,
            Runnable beforeAdd) {
        int account = getAccount();
        ArrayList<TLRPC.TL_messages_stickerSet> local = MediaDataController.getInstance(account).getStickerSets(type);
        if (filterPremium) {
            MessagesController.getInstance(account).filterPremiumStickers(local);
        }
        int index;
        for (int a = 0, size = local.size(); a < size; a++) {
            TLRPC.TL_messages_stickerSet set = local.get(a);
            if ((index = AndroidUtilities.indexOfIgnoreCase(set.set.title, searchQuery)) >= 0) {
                if (index == 0 || set.set.title.charAt(index - 1) == ' ') {
                    if (beforeAdd != null) {
                        beforeAdd.run();
                    }
                    outPacks.add(set);
                    outByName.put(set, index);
                }
            } else if (set.set.short_name != null && (index = AndroidUtilities.indexOfIgnoreCase(set.set.short_name, searchQuery)) >= 0) {
                if (index == 0 || set.set.short_name.charAt(index - 1) == ' ') {
                    if (beforeAdd != null) {
                        beforeAdd.run();
                    }
                    outPacks.add(set);
                    outByShortName.put(set, true);
                }
            }
        }
    }

    protected boolean applyEmojiStickersResponse(
            TLRPC.TL_messages_stickers res,
            ArrayList<TLRPC.Document> emojiStickersArray,
            LongSparseArray<TLRPC.Document> emojiStickersMap,
            HashMap<ArrayList<TLRPC.Document>, String> emojiStickersOut,
            ArrayList<ArrayList<TLRPC.Document>> emojiArraysOut,
            Runnable onChanged) {
        int oldCount = emojiStickersArray.size();
        for (int a = 0, size = res.stickers.size(); a < size; a++) {
            TLRPC.Document document = res.stickers.get(a);
            if (emojiStickersMap.indexOfKey(document.id) >= 0) {
                continue;
            }
            emojiStickersArray.add(document);
        }
        int newCount = emojiStickersArray.size();
        if (oldCount != newCount) {
            emojiStickersOut.put(emojiStickersArray, searchQuery);
            if (oldCount == 0) {
                emojiArraysOut.add(emojiStickersArray);
            }
            if (onChanged != null) {
                onChanged.run();
            }
            return true;
        }
        return false;
    }

    protected void bindStickerSetNameCell(StickerSetNameCell cell, int position) {
        Object object = cache.get(position);
        if (object instanceof TLRPC.TL_messages_stickerSet) {
            TLRPC.TL_messages_stickerSet set = (TLRPC.TL_messages_stickerSet) object;
            if (!TextUtils.isEmpty(searchQuery) && localPacksByShortName.containsKey(set)) {
                if (set.set != null) {
                    cell.setText(set.set.title, 0);
                }
                cell.setUrl(set.set.short_name, searchQuery.length());
            } else {
                Integer start = localPacksByName.get(set);
                if (set.set != null && start != null) {
                    cell.setText(set.set.title, 0, start, !TextUtils.isEmpty(searchQuery) ? searchQuery.length() : 0);
                }
                cell.setUrl(null, 0);
            }
        }
    }

    protected void rebuildItems() {
        rowStartPack.clear();
        positionToRow.clear();
        cache.clear();
        positionsToSets.clear();
        positionToEmoji.clear();
        totalItems = 0;
        int startRow = 0;
        if (hasLeadingSearchRow()) {
            cache.put(totalItems++, "search");
            startRow++;
        }
        int localCount = localPacks.size();
        int emojiCount = emojiArrays.isEmpty() ? 0 : 1;
        int serverCount = serverPacks.size();
        int stickersPerRow = getStickersPerRow();
        int account = getAccount();
        for (int a = 0; a < serverCount + localCount + emojiCount; a++) {
            ArrayList<TLRPC.Document> documents;
            Object pack = null;
            int idx = a;
            if (idx < localCount) {
                TLRPC.TL_messages_stickerSet set = localPacks.get(idx);
                documents = set.documents;
                pack = set;
            } else {
                idx -= localCount;
                if (idx < emojiCount) {
                    int documentsCount = 0;
                    String lastEmoji = "";
                    for (int i = 0, N = emojiArrays.size(); i < N; i++) {
                        documents = emojiArrays.get(i);
                        String emoji = emojiStickers.get(documents);
                        if (emoji != null && !lastEmoji.equals(emoji)) {
                            lastEmoji = emoji;
                            positionToEmoji.put(totalItems + documentsCount, lastEmoji);
                        }
                        for (int b = 0, size = documents.size(); b < size; b++) {
                            int num = documentsCount + totalItems;
                            int row = startRow + documentsCount / stickersPerRow;

                            TLRPC.Document document = documents.get(b);
                            cache.put(num, document);
                            Object parent = MediaDataController.getInstance(account).getStickerSetById(MediaDataController.getStickerSetId(document));
                            if (parent != null) {
                                cacheParent.put(num, parent);
                            }
                            positionToRow.put(num, row);
                            documentsCount++;
                        }
                    }
                    int count = (int) Math.ceil(documentsCount / (float) stickersPerRow);
                    for (int b = 0; b < count; b++) {
                        rowStartPack.put(startRow + b, documentsCount);
                    }
                    totalItems += count * stickersPerRow;
                    startRow += count;
                    continue;
                } else {
                    idx -= emojiCount;
                    TLRPC.StickerSetCovered set = serverPacks.get(idx);
                    documents = set.covers;
                    pack = set;
                }
            }
            if (documents.isEmpty()) {
                continue;
            }
            int count = (int) Math.ceil(documents.size() / (float) stickersPerRow);
            cache.put(totalItems, pack);
            if (a >= localCount && pack instanceof TLRPC.StickerSetCovered) {
                positionsToSets.put(totalItems, (TLRPC.StickerSetCovered) pack);
            }
            positionToRow.put(totalItems, startRow);
            for (int b = 0, size = documents.size(); b < size; b++) {
                int num = 1 + b + totalItems;
                int row = startRow + 1 + b / stickersPerRow;
                TLRPC.Document document = documents.get(b);
                cache.put(num, document);
                if (pack != null) {
                    cacheParent.put(num, pack);
                }
                positionToRow.put(num, row);
                if (a >= localCount && pack instanceof TLRPC.StickerSetCovered) {
                    positionsToSets.put(num, (TLRPC.StickerSetCovered) pack);
                }
            }
            for (int b = 0, N = count + 1; b < N; b++) {
                rowStartPack.put(startRow + b, pack);
            }
            totalItems += 1 + count * stickersPerRow;
            startRow += count + 1;
        }
    }

    @Override
    public int getItemCount() {
        return totalItems + 1;
    }

    public Object getItem(int i) {
        return cache.get(i);
    }

    @Override
    public void notifyDataSetChanged() {
        rebuildItems();
        super.notifyDataSetChanged();
    }
}
