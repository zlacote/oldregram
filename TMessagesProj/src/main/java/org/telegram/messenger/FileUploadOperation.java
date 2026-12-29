/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.messenger;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.SharedPreferences;
import android.util.Log;
import android.util.SparseArray;
import android.util.SparseIntArray;

import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileDescriptor;
import java.io.RandomAccessFile;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;

import com.exteragram.messenger.ExteraConfig;

public class FileUploadOperation {

    private static class UploadCachedResult {
        private long bytesOffset;
        private byte[] iv;
    }

    private int currentAccount;
    private boolean isLastPart;
    private boolean nextPartFirst;
    private int operationGuid;
    private static final int minUploadChunkSize = 128;
    private static final int minUploadChunkBoostSize = 512;
    // Big files use the largest part the server accepts: each part costs roughly fixed time on the server.
    private static final int minUploadChunkSizeBig = 512;
    private static final int minUploadChunkSlowNetworkSize = 32;
    private static final int initialRequestsCount = 8;
    private static final int initialRequestsSlowNetworkCount = 1;
    private static final int maxUploadingKBytes = 1024 * 8;
    private static final int maxUploadingSlowNetworkKBytes = 32;

    private static Method getIntMethod;

    private int maxRequestsCount;
    private int uploadConnectionsCount = 4;
    private final int[] uploadRequestsPerConnection = new int[ConnectionsManager.UploadConnectionsCountPremium];
    private int uploadChunkSize = 64 * 1024;
    private boolean slowNetwork;
    private ArrayList<byte[]> freeRequestIvs;
    private int requestNum;
    private String uploadingFilePath;
    private final boolean isMusicFile;
    private volatile int state;
    private byte[] readBuffer;
    private FileUploadOperationDelegate delegate;
    public final SparseIntArray requestTokens = new SparseIntArray();
    public final ArrayList<Integer> uiRequestTokens = new ArrayList<>();
    private int currentPartNum;
    private long currentFileId;
    private long totalFileSize;
    private int totalPartsCount;
    private long readBytesCount;
    private long uploadedBytesCount;
    private int saveInfoTimes;
    private byte[] key;
    private byte[] iv;
    private byte[] ivChange;
    private boolean isEncrypted;
    private int fingerprint;
    private boolean isBigFile;
    private boolean forceSmallFile;
    private String fileKey;
    private String fileKeyTime;
    private String fileKeySize;
    private String fileKeyUploaded;
    private String fileKeyId;
    private String fileKeyIv;
    private String fileKeyKey;
    private String fileKeyIvc;
    private long estimatedSize;
    private int uploadStartTime;
    private RandomAccessFile stream;
    private boolean started;
    private int currentUploadRequetsCount;
    private SharedPreferences preferences;
    private int currentType;
    private int lastSavedPartNum;
    private long availableSize;
    private boolean uploadFirstPartLater;
    private SparseArray<UploadCachedResult> cachedResults = new SparseArray<>();
    private final ArrayList<UploadCachedResult> freeCachedResults = new ArrayList<>();
    private boolean recalculatedEstimatedSize75;
    private boolean recalculatedEstimatedSize95;
    protected long lastProgressUpdateTime;

    public volatile boolean caughtPremiumFloodWait;

    public interface FileUploadOperationDelegate {
        void didFinishUploadingFile(FileUploadOperation operation, TLRPC.InputFile inputFile, TLRPC.InputEncryptedFile inputEncryptedFile, byte[] key, byte[] iv);
        void didFailedUploadingFile(FileUploadOperation operation);
        void didChangedUploadProgress(FileUploadOperation operation, long uploadedSize, long totalSize);
    }

    public FileUploadOperation(int instance, String location, boolean encrypted, long estimated, int type) {
        currentAccount = instance;
        uploadingFilePath = location;
        int len = location != null ? location.length() : 0;
        isMusicFile = len >= 3 && (location.regionMatches(true, len - 3, "mp3", 0, 3) || location.regionMatches(true, len - 3, "m4a", 0, 3));
        isEncrypted = encrypted;
        estimatedSize = estimated;
        currentType = type;
        uploadFirstPartLater = estimated != 0 && !isEncrypted;
    }

    public long getTotalFileSize() {
        return totalFileSize;
    }

    public void setDelegate(FileUploadOperationDelegate fileUploadOperationDelegate) {
        delegate = fileUploadOperationDelegate;
    }

    public void start() {
        if (state != 0) {
            return;
        }
        state = 1;
        AutoDeleteMediaTask.lockFile(uploadingFilePath);
        Utilities.stageQueue.postRunnable(() -> {
            preferences = ApplicationLoader.applicationContext.getSharedPreferences("uploadinfo", Activity.MODE_PRIVATE);
            slowNetwork = ApplicationLoader.isConnectionSlow();
            if (BuildVars.LOGS_ENABLED) {
                FileLog.d("start upload on slow network = " + slowNetwork);
            }
            for (int a = 0, count = (slowNetwork ? initialRequestsSlowNetworkCount : initialRequestsCount); a < count; a++) {
                startUploadRequest();
            }
            startUploadRequests();
        });
    }

    // Keeps the whole budget in flight. Parts used to be added one per answer, plus one per
    // socket write, which is rarely reported, so uploads stayed at the initial request count.
    private void startUploadRequests() {
        while (state == 1 && currentUploadRequetsCount < maxRequestsCount) {
            int count = currentUploadRequetsCount;
            startUploadRequest();
            if (currentUploadRequetsCount == count) {
                break;
            }
        }
    }

    protected void onNetworkChanged(final boolean slow) {
        if (state != 1) {
            return;
        }
        Utilities.stageQueue.postRunnable(() -> {
            if (slowNetwork != slow) {
                slowNetwork = slow;
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.d("network changed to slow = " + slowNetwork);
                }
                cancelRequests();
                cleanup();
                isLastPart = false;
                nextPartFirst = false;
                requestNum = 0;
                currentPartNum = 0;
                readBytesCount = 0;
                uploadedBytesCount = 0;
                saveInfoTimes = 0;
                key = null;
                iv = null;
                ivChange = null;
                currentUploadRequetsCount = 0;
                Arrays.fill(uploadRequestsPerConnection, 0);
                lastSavedPartNum = 0;
                uploadFirstPartLater = false;
                cachedResults.clear();

                operationGuid++;
                for (int a = 0, count = (slowNetwork ? initialRequestsSlowNetworkCount : initialRequestsCount); a < count; a++) {
                    startUploadRequest();
                }
            }
        });
        AndroidUtilities.runOnUIThread(uiRequestTokens::clear);
    }

    private void cancelRequests() {
        ConnectionsManager connectionsManager = ConnectionsManager.getInstance(currentAccount);
        for (int a = 0; a < requestTokens.size(); a++) {
            connectionsManager.cancelRequest(requestTokens.valueAt(a), true);
        }
        requestTokens.clear();
        AndroidUtilities.runOnUIThread(uiRequestTokens::clear);
    }

    public void cancel() {
        if (state == 3 || state == 2 || state == 4) {
            return;
        }
        state = 2;
        Utilities.stageQueue.postRunnable(() -> {
            cancelRequests();
            cleanup();
        });
        AutoDeleteMediaTask.unlockFile(uploadingFilePath);
        if (delegate != null) {
            delegate.didFailedUploadingFile(this);
        }
    }

    private void onFail() {
        if (state == 3 || state == 4 || state == 2) {
            return;
        }
        state = 4;
        cancelRequests();
        if (delegate != null) {
            delegate.didFailedUploadingFile(this);
        }
        cleanup();
    }

    private void cleanup() {
        if (fileKey != null) {
            if (preferences == null) {
                preferences = ApplicationLoader.applicationContext.getSharedPreferences("uploadinfo", Activity.MODE_PRIVATE);
            }
            preferences.edit().remove(fileKeyTime).
                    remove(fileKeySize).
                    remove(fileKeyUploaded).
                    remove(fileKeyId).
                    remove(fileKeyIv).
                    remove(fileKeyKey).
                    remove(fileKeyIvc).apply();
        }
        if (stream != null) {
            try {
                try {
                    stream.getChannel().close();
                } catch (Exception e) {
                    FileLog.e(e);
                }
                stream.close();
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                stream = null;
            }
        }
        readBuffer = null;
        cachedResults.clear();
        if (freeRequestIvs != null) {
            freeRequestIvs.clear();
        }
        freeCachedResults.clear();
        AndroidUtilities.runOnUIThread(uiRequestTokens::clear);
        AutoDeleteMediaTask.unlockFile(uploadingFilePath);
    }

    protected void checkNewDataAvailable(final long newAvailableSize, final long finalSize, final Float progress) {
        Utilities.stageQueue.postRunnable(() -> {
            if (progress != null && estimatedSize != 0 && finalSize == 0) {
                boolean needRecalculation = false;
                if (progress > 0.75f && !recalculatedEstimatedSize75) {
                    recalculatedEstimatedSize75 = true;
                    needRecalculation = true;
                }
                if (progress > 0.95f && !recalculatedEstimatedSize95) {
                    recalculatedEstimatedSize95 = true;
                    needRecalculation = true;
                }
                if (needRecalculation) {
                    estimatedSize = (long) (newAvailableSize / progress);
                }
            }

            if (estimatedSize != 0 && finalSize != 0) {
                estimatedSize = 0;
                totalFileSize = finalSize;
                calcTotalPartsCount();
                if (!uploadFirstPartLater && started) {
                    storeFileUploadInfo();
                }
            }
            availableSize = finalSize > 0 ? finalSize : newAvailableSize;
            if (currentUploadRequetsCount < maxRequestsCount) {
                startUploadRequest();
            }
        });
    }

    private void storeFileUploadInfo() {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putInt(fileKeyTime, uploadStartTime);
        editor.putLong(fileKeySize, totalFileSize);
        editor.putLong(fileKeyId, currentFileId);
        editor.remove(fileKeyUploaded);
        if (isEncrypted) {
            editor.putString(fileKeyIv, Utilities.bytesToHex(iv));
            editor.putString(fileKeyIvc, Utilities.bytesToHex(ivChange));
            editor.putString(fileKeyKey, Utilities.bytesToHex(key));
        }
        editor.apply();
    }

    private void calcTotalPartsCount() {
        if (uploadFirstPartLater) {
            if (isBigFile) {
                totalPartsCount = 1 + (int) (((totalFileSize - uploadChunkSize) + uploadChunkSize - 1) / uploadChunkSize);
            } else {
                totalPartsCount = 1 + (int) (((totalFileSize - 1024) + uploadChunkSize - 1) / uploadChunkSize);
            }
        } else {
            totalPartsCount = (int) ((totalFileSize + uploadChunkSize - 1) / uploadChunkSize);
        }
    }

    public void setForceSmallFile() {
        forceSmallFile = true;
    }

    private void startUploadRequest() {
        if (state != 1) {
            return;
        }

        final TLObject finalRequest;
        final int currentRequestPartNum;

        final int currentRequestBytes;
        final byte[] currentRequestIv;
        NativeByteBuffer sendBuffer = null;
        try {
            started = true;
            if (stream == null) {
                File cacheFile = new File(uploadingFilePath);
//                if (AndroidUtilities.isInternalUri(Uri.fromFile(cacheFile))) {
//                    throw new FileLog.IgnoreSentException("trying to upload internal file");
//                }
                stream = new RandomAccessFile(cacheFile, "r");
                boolean isInternalFile = false;
                try {
                    if (getIntMethod == null) {
                        @SuppressLint("DiscouragedPrivateApi") Method m = FileDescriptor.class.getDeclaredMethod("getInt$");
                        getIntMethod = m;
                    }
                    int fdint = (Integer) getIntMethod.invoke(stream.getFD());
                    if (AndroidUtilities.isInternalUri(fdint)) {
                        isInternalFile = true;
                    }
                } catch (Throwable e) {
                    FileLog.e(e);
                }
                if (isInternalFile) {
                    throw new Exception("trying to upload internal file");
                }
                if (estimatedSize != 0) {
                    totalFileSize = estimatedSize;
                } else {
                    totalFileSize = cacheFile.length();
                }
                if (!forceSmallFile && totalFileSize > 10 * 1024 * 1024) {
                    isBigFile = true;
                }

                long maxUploadParts = MessagesController.getInstance(currentAccount).config.uploadMaxFileParts.get();
                if (AccountInstance.getInstance(currentAccount).getUserConfig().isPremium() && totalFileSize > FileLoader.DEFAULT_MAX_FILE_SIZE) {
                    maxUploadParts = MessagesController.getInstance(currentAccount).config.uploadMaxFilePartsPremium.get();
                }
                uploadChunkSize = (int) Math.max(slowNetwork ? minUploadChunkSlowNetworkSize : isBigFile ? minUploadChunkSizeBig : ExteraConfig.uploadSpeedBoost ? minUploadChunkBoostSize : minUploadChunkSize, (totalFileSize + 1024L * maxUploadParts - 1) / (1024L * maxUploadParts));
                if (1024 % uploadChunkSize != 0) {
                    int chunkSize = 64;
                    while (uploadChunkSize > chunkSize) {
                        chunkSize *= 2;
                    }
                    uploadChunkSize = chunkSize;
                }
                maxRequestsCount = Math.max(1, (slowNetwork ? maxUploadingSlowNetworkKBytes : maxUploadingKBytes) / uploadChunkSize);
                // TDLib uploads premium files over 8 sessions.
                uploadConnectionsCount = AccountInstance.getInstance(currentAccount).getUserConfig().isPremium() ? ConnectionsManager.UploadConnectionsCountPremium : 4;

                if (isEncrypted) {
                    freeRequestIvs = new ArrayList<>(maxRequestsCount);
                    for (int a = 0; a < maxRequestsCount; a++) {
                        freeRequestIvs.add(new byte[32]);
                    }
                }

                uploadChunkSize *= 1024;
                calcTotalPartsCount();
                readBuffer = new byte[uploadChunkSize];

                fileKey = Utilities.MD5(uploadingFilePath + (isEncrypted ? "enc" : ""));
                fileKeyTime = fileKey + "_time";
                fileKeySize = fileKey + "_size";
                fileKeyUploaded = fileKey + "_uploaded";
                fileKeyId = fileKey + "_id";
                fileKeyIv = fileKey + "_iv";
                fileKeyKey = fileKey + "_key";
                fileKeyIvc = fileKey + "_ivc";
                long fileSize = preferences.getLong(fileKeySize, 0);
                uploadStartTime = (int)(System.currentTimeMillis() / 1000);
                boolean rewrite = false;
                if (!uploadFirstPartLater && !nextPartFirst && estimatedSize == 0 && fileSize == totalFileSize) {
                    currentFileId = preferences.getLong(fileKeyId, 0);
                    int date = preferences.getInt(fileKeyTime, 0);
                    long uploadedSize = preferences.getLong(fileKeyUploaded, 0);
                    if (isEncrypted) {
                        String ivString = preferences.getString(fileKeyIv, null);
                        String keyString = preferences.getString(fileKeyKey, null);
                        if (ivString != null && keyString != null) {
                            key = Utilities.hexToBytes(keyString);
                            iv = Utilities.hexToBytes(ivString);
                            if (key != null && iv != null && key.length == 32 && iv.length == 32) {
                                ivChange = new byte[32];
                                System.arraycopy(iv, 0, ivChange, 0, 32);
                            } else {
                                rewrite = true;
                            }
                        } else {
                            rewrite = true;
                        }
                    }
                    if (!rewrite && date != 0) {
                        if (isBigFile && date < uploadStartTime - 60 * 60 * 24) {
                            date = 0;
                        } else if (!isBigFile && date < uploadStartTime - 60 * 60 * 1.5f) {
                            date = 0;
                        }
                        if (date != 0) {
                            if (uploadedSize > 0) {
                                readBytesCount = uploadedSize;
                                currentPartNum = (int) (uploadedSize / uploadChunkSize);
                                if (!isBigFile) {
                                    long chunksToSkip = readBytesCount / uploadChunkSize;
                                    if (isEncrypted) {
                                        if (chunksToSkip > 0) {
                                            NativeByteBuffer skipBuffer = new NativeByteBuffer(uploadChunkSize);
                                            try {
                                                for (long b = 0; b < chunksToSkip; b++) {
                                                    int bytesRead = stream.read(readBuffer);
                                                    if (bytesRead <= 0) {
                                                        break;
                                                    }
                                                    int toAdd = 0;
                                                    if (bytesRead % 16 != 0) {
                                                        toAdd = 16 - bytesRead % 16;
                                                    }
                                                    if (bytesRead != uploadChunkSize || totalPartsCount == currentPartNum + 1) {
                                                        isLastPart = true;
                                                    }
                                                    skipBuffer.limit(bytesRead + toAdd);
                                                    skipBuffer.position(0);
                                                    skipBuffer.writeBytes(readBuffer, 0, bytesRead);
                                                    for (int a = 0; a < toAdd; a++) {
                                                        skipBuffer.writeByte(0);
                                                    }
                                                    Utilities.aesIgeEncryption(skipBuffer.buffer, key, ivChange, true, true, 0, bytesRead + toAdd);
                                                }
                                            } finally {
                                                skipBuffer.reuse();
                                            }
                                        }
                                    } else if (chunksToSkip > 0) {
                                        stream.seek(chunksToSkip * (long) uploadChunkSize);
                                        if (totalPartsCount == currentPartNum + 1) {
                                            isLastPart = true;
                                        }
                                    }
                                } else {
                                    stream.seek(uploadedSize);
                                    if (isEncrypted) {
                                        String ivcString = preferences.getString(fileKeyIvc, null);
                                        if (ivcString != null) {
                                            ivChange = Utilities.hexToBytes(ivcString);
                                            if (ivChange == null || ivChange.length != 32) {
                                                rewrite = true;
                                                readBytesCount = 0;
                                                currentPartNum = 0;
                                            }
                                        } else {
                                            rewrite = true;
                                            readBytesCount = 0;
                                            currentPartNum = 0;
                                        }
                                    }
                                }
                            } else {
                                rewrite = true;
                            }
                        }
                    } else {
                        rewrite = true;
                    }
                } else {
                    rewrite = true;
                }
                if (rewrite) {
                    if (isEncrypted) {
                        iv = new byte[32];
                        key = new byte[32];
                        ivChange = new byte[32];
                        Utilities.random.nextBytes(iv);
                        Utilities.random.nextBytes(key);
                        System.arraycopy(iv, 0, ivChange, 0, 32);
                    }
                    currentFileId = Utilities.random.nextLong();
                    if (!nextPartFirst && !uploadFirstPartLater && estimatedSize == 0) {
                        storeFileUploadInfo();
                    }
                }

                if (isEncrypted) {
                    try {
                        java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
                        byte[] arr = new byte[64];
                        System.arraycopy(key, 0, arr, 0, 32);
                        System.arraycopy(iv, 0, arr, 32, 32);
                        byte[] digest = md.digest(arr);
                        for (int a = 0; a < 4; a++) {
                            fingerprint |= ((digest[a] ^ digest[a + 4]) & 0xFF) << (a * 8);
                        }
                    } catch (Exception e) {
                        FileLog.e(e);
                    }
                }
                uploadedBytesCount = readBytesCount;
                lastSavedPartNum = currentPartNum;

                if (uploadFirstPartLater) {
                    if (isBigFile) {
                        stream.seek(uploadChunkSize);
                        readBytesCount = uploadChunkSize;
                    } else {
                        stream.seek(1024);
                        readBytesCount = 1024;
                    }
                    currentPartNum = 1;
                }
            }

            if (estimatedSize != 0) {
                if (readBytesCount + uploadChunkSize > availableSize) {
                    return;
                }
            }

            if (nextPartFirst) {
                stream.seek(0);
                if (isBigFile) {
                    currentRequestBytes = stream.read(readBuffer);
                } else {
                    currentRequestBytes = stream.read(readBuffer, 0, 1024);
                }
                currentPartNum = 0;
            } else {
                currentRequestBytes = stream.read(readBuffer);
            }
            if (currentRequestBytes == -1) {
                return;
            }
            int toAdd = 0;
            if (isEncrypted && currentRequestBytes % 16 != 0) {
                toAdd += 16 - currentRequestBytes % 16;
            }
            sendBuffer = new NativeByteBuffer(currentRequestBytes + toAdd);
            if (nextPartFirst || currentRequestBytes != uploadChunkSize || estimatedSize == 0 && totalPartsCount == currentPartNum + 1) {
                if (uploadFirstPartLater) {
                    nextPartFirst = true;
                    uploadFirstPartLater = false;
                } else {
                    isLastPart = true;
                }
            }
            sendBuffer.writeBytes(readBuffer, 0, currentRequestBytes);
            if (isEncrypted) {
                for (int a = 0; a < toAdd; a++) {
                    sendBuffer.writeByte(0);
                }
                Utilities.aesIgeEncryption(sendBuffer.buffer, key, ivChange, true, true, 0, currentRequestBytes + toAdd);
                currentRequestIv = freeRequestIvs.isEmpty() ? new byte[32] : freeRequestIvs.remove(freeRequestIvs.size() - 1);
                System.arraycopy(ivChange, 0, currentRequestIv, 0, 32);
            } else {
                currentRequestIv = null;
            }
            if (isBigFile) {
                TLRPC.TL_upload_saveBigFilePart req = new TLRPC.TL_upload_saveBigFilePart();
                req.file_part = currentRequestPartNum = currentPartNum;
                req.file_id = currentFileId;
                if (estimatedSize != 0) {
                    req.file_total_parts = -1;
                } else {
                    req.file_total_parts = totalPartsCount;
                }
                req.bytes = sendBuffer;
                finalRequest = req;
            } else {
                TLRPC.TL_upload_saveFilePart req = new TLRPC.TL_upload_saveFilePart();
                req.file_part = currentRequestPartNum = currentPartNum;
                req.file_id = currentFileId;
                req.bytes = sendBuffer;
                finalRequest = req;
            }
            if (isLastPart && nextPartFirst) {
                nextPartFirst = false;
                currentPartNum = totalPartsCount - 1;
                stream.seek(totalFileSize);
            }
            readBytesCount += currentRequestBytes;
        } catch (Exception e) {
            FileLog.e(e);
            if (sendBuffer != null) {
                sendBuffer.reuse();
            }
            onFail();
            return;
        }
        currentPartNum++;
        currentUploadRequetsCount++;
        final int requestNumFinal = requestNum++;
        final long currentRequestBytesOffset = currentRequestPartNum + currentRequestBytes;
        final int requestSize = finalRequest.getObjectSize() + 4;
        final int currentOperationGuid = operationGuid;

        int connectionType;
        if (slowNetwork) {
            connectionType = ConnectionsManager.ConnectionTypeUpload;
        } else {
            // Like TDLib's SessionMultiProxy: the connection with the fewest parts in flight, so a slow
            // connection gets fewer parts instead of every Nth one holding up the whole upload.
            int connectionNum = requestNumFinal % uploadConnectionsCount;
            for (int a = 1; a < uploadConnectionsCount; a++) {
                int num = (requestNumFinal + a) % uploadConnectionsCount;
                if (uploadRequestsPerConnection[num] < uploadRequestsPerConnection[connectionNum]) {
                    connectionNum = num;
                }
            }
            connectionType = ConnectionsManager.ConnectionTypeUpload | (connectionNum << 16);
        }
        final int requestConnectionNum = connectionType >> 16;
        uploadRequestsPerConnection[requestConnectionNum]++;
        final int requestToken = ConnectionsManager.getInstance(currentAccount).sendRequest(finalRequest, (response, error) -> {
            if (currentOperationGuid != operationGuid) {
                return;
            }
            final int reqToken = requestTokens.get(requestNumFinal);
            requestTokens.delete(requestNumFinal);
            AndroidUtilities.runOnUIThread(() -> uiRequestTokens.remove(Integer.valueOf(reqToken)));
            uploadRequestsPerConnection[requestConnectionNum]--;
            if (BuildVars.LOGS_ENABLED) {
                FileLog.d("debug_uploading: " + " response reqId " + reqToken + " time" + uploadingFilePath);
            }
            int networkType = response != null ? response.networkType : ApplicationLoader.getCurrentNetworkType();
            if (currentType == ConnectionsManager.FileTypeAudio) {
                StatsController.getInstance(currentAccount).incrementSentBytesCount(networkType, StatsController.TYPE_AUDIOS, requestSize);
            } else if (currentType == ConnectionsManager.FileTypeVideo) {
                StatsController.getInstance(currentAccount).incrementSentBytesCount(networkType, StatsController.TYPE_VIDEOS, requestSize);
            } else if (currentType == ConnectionsManager.FileTypePhoto) {
                StatsController.getInstance(currentAccount).incrementSentBytesCount(networkType, StatsController.TYPE_PHOTOS, requestSize);
            } else if (currentType == ConnectionsManager.FileTypeFile) {
                if (isMusicFile) {
                    StatsController.getInstance(currentAccount).incrementSentBytesCount(networkType, StatsController.TYPE_MUSIC, requestSize);
                } else {
                    StatsController.getInstance(currentAccount).incrementSentBytesCount(networkType, StatsController.TYPE_FILES, requestSize);
                }
            }
            if (currentRequestIv != null && freeRequestIvs != null) {
                freeRequestIvs.add(currentRequestIv);
            }
            if (response instanceof TLRPC.TL_boolTrue) {
                if (state != 1) {
                    return;
                }
                uploadedBytesCount += currentRequestBytes;
                long size;
                if (estimatedSize != 0) {
                    size = Math.max(availableSize, estimatedSize);
                } else {
                    size = totalFileSize;
                }
                delegate.didChangedUploadProgress(FileUploadOperation.this, uploadedBytesCount, size);
                currentUploadRequetsCount--;
                if (isLastPart && currentUploadRequetsCount == 0 && state == 1) {
                    state = 3;
                    if (key == null) {
                        TLRPC.InputFile result;
                        if (isBigFile) {
                            result = new TLRPC.TL_inputFileBig();
                        } else {
                            result = new TLRPC.TL_inputFile();
                            result.md5_checksum = "";
                        }
                        result.parts = currentPartNum;
                        result.id = currentFileId;
                        result.name = uploadingFilePath.substring(uploadingFilePath.lastIndexOf("/") + 1);
                        delegate.didFinishUploadingFile(FileUploadOperation.this, result, null, null, null);
                        cleanup();
                    } else {
                        TLRPC.InputEncryptedFile result;
                        if (isBigFile) {
                            result = new TLRPC.TL_inputEncryptedFileBigUploaded();
                        } else {
                            result = new TLRPC.TL_inputEncryptedFileUploaded();
                            result.md5_checksum = "";
                        }
                        result.parts = currentPartNum;
                        result.id = currentFileId;
                        result.key_fingerprint = fingerprint;
                        delegate.didFinishUploadingFile(FileUploadOperation.this, null, result, key, iv);
                        cleanup();
                    }
                    if (currentType == ConnectionsManager.FileTypeAudio) {
                        StatsController.getInstance(currentAccount).incrementSentItemsCount(ApplicationLoader.getCurrentNetworkType(), StatsController.TYPE_AUDIOS, 1);
                    } else if (currentType == ConnectionsManager.FileTypeVideo) {
                        StatsController.getInstance(currentAccount).incrementSentItemsCount(ApplicationLoader.getCurrentNetworkType(), StatsController.TYPE_VIDEOS, 1);
                    } else if (currentType == ConnectionsManager.FileTypePhoto) {
                        StatsController.getInstance(currentAccount).incrementSentItemsCount(ApplicationLoader.getCurrentNetworkType(), StatsController.TYPE_PHOTOS, 1);
                    } else if (currentType == ConnectionsManager.FileTypeFile) {
                        if (isMusicFile) {
                            StatsController.getInstance(currentAccount).incrementSentItemsCount(ApplicationLoader.getCurrentNetworkType(), StatsController.TYPE_MUSIC, 1);
                        } else {
                            StatsController.getInstance(currentAccount).incrementSentItemsCount(ApplicationLoader.getCurrentNetworkType(), StatsController.TYPE_FILES, 1);
                        }
                    }
                } else if (currentUploadRequetsCount < maxRequestsCount) {
                    if (estimatedSize == 0 && !uploadFirstPartLater && !nextPartFirst) {
                        if (saveInfoTimes >= 4) {
                            saveInfoTimes = 0;
                        }
                        if (currentRequestPartNum == lastSavedPartNum) {
                            lastSavedPartNum++;
                            long offsetToSave = currentRequestBytesOffset;
                            byte[] ivToSave = currentRequestIv;
                            UploadCachedResult result;
                            while ((result = cachedResults.get(lastSavedPartNum)) != null) {
                                offsetToSave = result.bytesOffset;
                                ivToSave = result.iv;
                                cachedResults.remove(lastSavedPartNum);
                                freeCachedResults.add(result);
                                lastSavedPartNum++;
                            }
                            if (isBigFile && offsetToSave % (1024 * 1024) == 0 || !isBigFile && saveInfoTimes == 0) {
                                SharedPreferences.Editor editor = preferences.edit();
                                editor.putLong(fileKeyUploaded, offsetToSave);
                                if (isEncrypted) {
                                    editor.putString(fileKeyIvc, Utilities.bytesToHex(ivToSave));
                                }
                                editor.apply();
                            }
                        } else {
                            UploadCachedResult result = freeCachedResults.isEmpty() ? new UploadCachedResult() : freeCachedResults.remove(freeCachedResults.size() - 1);
                            result.bytesOffset = currentRequestBytesOffset;
                            if (currentRequestIv != null) {
                                if (result.iv == null) {
                                    result.iv = new byte[32];
                                }
                                System.arraycopy(currentRequestIv, 0, result.iv, 0, 32);
                            }
                            cachedResults.put(currentRequestPartNum, result);
                        }
                        saveInfoTimes++;
                    }
                    startUploadRequests();
                }
            } else {
                onFail();
            }
        }, null, () -> Utilities.stageQueue.postRunnable(() -> {
            startUploadRequests();
        }), forceSmallFile ? ConnectionsManager.RequestFlagCanCompress : 0, ConnectionsManager.DEFAULT_DATACENTER_ID, connectionType, true);
        if (BuildVars.LOGS_ENABLED) {
            FileLog.d("debug_uploading: " + " send reqId " + requestToken + " " + uploadingFilePath + " file_part=" + currentRequestPartNum + " isBig=" + isBigFile + " file_id=" + currentFileId);
        }
        requestTokens.put(requestNumFinal, requestToken);
        AndroidUtilities.runOnUIThread(() -> uiRequestTokens.add(requestToken));
    }
}
