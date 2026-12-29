/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.messenger;

import org.telegram.messenger.simbinding.SimBindController;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.telephony.TelephonyManager;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import com.exteragram.messenger.camera.CameraXUtils;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GooglePlayServicesUtil;

import org.json.JSONObject;
import org.telegram.messenger.utils.Choreographer60FpsContent;
import com.radolyn.ayugram.sync.AyuSyncController;
import org.telegram.messenger.voip.VideoCapturerDevice;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.ForegroundDetector;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.IUpdateLayout;
import org.telegram.ui.LauncherIconController;

import java.io.File;
import java.util.Locale;

public class ApplicationLoader extends Application {

    public static ApplicationLoader applicationLoaderInstance;

    @SuppressLint("StaticFieldLeak")
    public static volatile Context applicationContext;
    public static volatile NetworkInfo currentNetworkInfo;
    public static volatile Handler applicationHandler;

    private static volatile ConnectivityManager connectivityManager;
    private static volatile boolean applicationInited = false;
    private static final Object initLock = new Object();
    private static final Object networkCallbackLock = new Object();
    private static volatile ConnectivityManager.NetworkCallback networkCallback;
    private static volatile File cachedFilesDir;
    private static long lastNetworkCheckTypeTime;
    private static int lastKnownNetworkType = -1;

    public static long startTime;

    public static volatile boolean isScreenOn = false;
    public static volatile boolean mainInterfacePaused = true;
    public static volatile boolean mainInterfaceStopped = true;
    public static volatile boolean externalInterfacePaused = true;
    public static volatile boolean mainInterfacePausedStageQueue = true;
    public static boolean canDrawOverlays;
    public static volatile long mainInterfacePausedStageQueueTime;

    private static PushListenerController.IPushListenerServiceProvider pushProvider;
    private static IMapsProvider mapsProvider;
    private static ILocationServiceProvider locationServiceProvider;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
    }

    public static ILocationServiceProvider getLocationServiceProvider() {
        if (locationServiceProvider == null) {
            locationServiceProvider = applicationLoaderInstance.onCreateLocationServiceProvider();
            locationServiceProvider.init(applicationContext);
        }
        return locationServiceProvider;
    }

    protected ILocationServiceProvider onCreateLocationServiceProvider() {
        return new GoogleLocationProvider();
    }

    public static IMapsProvider getMapsProvider() {
        if (mapsProvider == null) {
            mapsProvider = applicationLoaderInstance.onCreateMapsProvider();
        }
        return mapsProvider;
    }

    protected IMapsProvider onCreateMapsProvider() {
        return new GoogleMapsProvider();
    }

    public static PushListenerController.IPushListenerServiceProvider getPushProvider() {
        if (pushProvider == null) {
            pushProvider = applicationLoaderInstance.onCreatePushProvider();
        }
        return pushProvider;
    }

    protected PushListenerController.IPushListenerServiceProvider onCreatePushProvider() {
        return PushListenerController.GooglePushListenerServiceProvider.INSTANCE;
    }

    public static String getApplicationId() {
        return applicationLoaderInstance.onGetApplicationId();
    }

    protected String onGetApplicationId() {
        return null;
    }

    public static boolean isHuaweiStoreBuild() {
        return applicationLoaderInstance.isHuaweiBuild();
    }

    public static boolean isStandaloneBuild() {
        return applicationLoaderInstance.isStandalone();
    }

    public static boolean isBetaBuild() {
        return applicationLoaderInstance.isBeta();
    }

    public static boolean isAndroidTestEnvironment() {
        return applicationLoaderInstance.isAndroidTestEnv();
    }

    protected boolean isHuaweiBuild() {
        return false;
    }

    protected boolean isStandalone() {
        return false;
    }

    protected boolean isBeta() {
        return false;
    }

    protected boolean isAndroidTestEnv() {
        return false;
    }

    public static File getFilesDirFixed() {
        File cached = cachedFilesDir;
        if (cached != null) {
            return cached;
        }
        Context context = ApplicationLoader.applicationContext;
        if (context != null) {
            for (int a = 0; a < 10; a++) {
                File path = context.getFilesDir();
                if (path != null) {
                    cachedFilesDir = path;
                    return path;
                }
            }
            try {
                ApplicationInfo info = context.getApplicationInfo();
                if (info != null && info.dataDir != null) {
                    File path = new File(info.dataDir, "files");
                    if (!path.exists()) {
                        path.mkdirs();
                    }
                    cachedFilesDir = path;
                    return path;
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return new File("/data/data/org.telegram.messenger/files");
    }

    public static File getFilesDirFixed(String child) {
        if (child == null) {
            return null;
        }
        try {
            File path = getFilesDirFixed();
            File dir = new File(path, child);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            return dir;
        } catch (Exception e) {
            FileLog.e(e);
        }
        return null;
    }

    public static void postInitApplication() {
        if (applicationInited || applicationContext == null) {
            return;
        }
        synchronized (initLock) {
            if (applicationInited || applicationContext == null) {
                return;
            }
            applicationInited = true;
        }
        NativeLoader.initNativeLibs(ApplicationLoader.applicationContext);

        try {
            LocaleController.getInstance(); //TODO improve
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            getConnectivityManager();
            BroadcastReceiver networkStateReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    try {
                        ConnectivityManager cm = getConnectivityManager();
                        currentNetworkInfo = cm != null ? cm.getActiveNetworkInfo() : null;
                        lastKnownNetworkType = -1;
                        lastNetworkCheckTypeTime = 0;
                    } catch (Throwable ignore) {

                    }

                    boolean isSlow = isConnectionSlow();
                    for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                        ConnectionsManager.getInstance(a).checkConnection();
                        FileLoader.getInstance(a).onNetworkChanged(isSlow);
                    }
                }
            };
            IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
            ApplicationLoader.applicationContext.registerReceiver(networkStateReceiver, filter);
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            final IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            final BroadcastReceiver mReceiver = new ScreenReceiver();
            applicationContext.registerReceiver(mReceiver, filter);
        } catch (Exception e) {
            e.printStackTrace();
        }

        LiteMode.registerBatteryReceiver();

        try {
            PowerManager pm = (PowerManager) ApplicationLoader.applicationContext.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                isScreenOn = Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT_WATCH ? pm.isInteractive() : pm.isScreenOn();
            }
            if (BuildVars.LOGS_ENABLED) {
                FileLog.d("screen state = " + isScreenOn);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        SharedConfig.loadConfig();
        try {
            CameraXUtils.loadCameraXSizes();
        } catch (Throwable e) {
            FileLog.e(e);
        }
        SharedPrefsHelper.init(applicationContext);
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) { //TODO improve account
            UserConfig.getInstance(a).loadConfig();
            MessagesController.getInstance(a);
            if (a == 0) {
                SharedConfig.pushStringStatus = "__FIREBASE_GENERATING_SINCE_" + ConnectionsManager.getInstance(a).getCurrentTime() + "__";
            } else {
                ConnectionsManager.getInstance(a);
            }
            TLRPC.User user = UserConfig.getInstance(a).getCurrentUser();
            if (user != null) {
                MessagesController.getInstance(a).putUser(user, true);
                SendMessagesHelper.getInstance(a).checkUnsentMessages();
                FeedReports.resume(a);
            }
        }

        ApplicationLoader app = applicationContext instanceof ApplicationLoader
                ? (ApplicationLoader) applicationContext
                : applicationLoaderInstance;
        if (app != null) {
            app.initPushServices();
        }
        if (BuildVars.LOGS_ENABLED) {
            FileLog.d("app initied");
        }

        MediaController.getInstance();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) { //TODO improve account
            ContactsController.getInstance(a).checkAppAccount();
            DownloadController.getInstance(a);
        }
        BillingController.getInstance().startConnection();
        // HTML widgets: the isolated engine's process up front, after the app's own start, so that a widget's first
        // frame does not wait for it.
        AndroidUtilities.runOnUIThread(() -> Utilities.globalQueue.postRunnable(() -> {
            try {
                org.telegram.utils.twidget.WidgetSandboxSession.prewarmEngine(applicationContext);
            } catch (Throwable e) {
                FileLog.e(e);
            }
            try {
                org.telegram.ui.Dictation.DictationLid.ensureOnStartup(applicationContext);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }), 3000);
    }

    public ApplicationLoader() {
        super();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            try {
                ImageLoader.getInstance().clearMemory();
            } catch (Throwable ignore) {
            }
        }
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        try {
            ImageLoader.getInstance().clearMemory();
        } catch (Throwable ignore) {
        }
    }

    @Override
    public void onCreate() {
        applicationLoaderInstance = this;
        try {
            applicationContext = getApplicationContext();
        } catch (Throwable ignore) {

        }

        final Thread.UncaughtExceptionHandler previousCrashHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                String trace = "Regram crash on thread " + thread.getName() + ":\n" + android.util.Log.getStackTraceString(throwable);
                Context ctx = applicationContext != null ? applicationContext : ApplicationLoader.this;
                try {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("Regram Crash", trace));
                    }
                } catch (Throwable ignore) {
                }
                try {
                    File dir = ctx.getExternalFilesDir(null);
                    if (dir == null) {
                        dir = ctx.getFilesDir();
                    }
                    if (dir != null) {
                        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(new File(dir, "last_crash.txt"))) {
                            fos.write(trace.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        }
                    }
                } catch (Throwable ignore) {
                }
            } catch (Throwable ignore) {
            }
            if (previousCrashHandler != null) {
                previousCrashHandler.uncaughtException(thread, throwable);
            }
        });

        super.onCreate();

        // The widget engine's isolated process has no files, network or accounts: none of the client starts there.
        if (org.telegram.utils.twidget.WidgetEngineService.isEngineProcess()) {
            return;
        }

        // AndroidUtilities must be initialized before FileLog
        final String helloWorld = AndroidUtilities.getHelloWorld();

        if (BuildVars.LOGS_ENABLED) {
            FileLog.d(helloWorld);
            FileLog.d("app start time = " + (startTime = SystemClock.elapsedRealtime()));
            try {
                final PackageInfo info = ApplicationLoader.applicationContext.getPackageManager().getPackageInfo(ApplicationLoader.applicationContext.getPackageName(), 0);
                final String abi;
                switch (info.versionCode % 10) {
                    case 1:
                    case 2:
                        abi = "store bundled " + Build.CPU_ABI + " " + Build.CPU_ABI2;
                        break;
                    default:
                    case 9:
                        if (ApplicationLoader.isStandaloneBuild()) {
                            abi = "direct " + Build.CPU_ABI + " " + Build.CPU_ABI2;
                        } else {
                            abi = "universal " + Build.CPU_ABI + " " + Build.CPU_ABI2;
                        }
                        break;
                }
                FileLog.d("buildVersion = " + String.format(Locale.US, "v%s (%d[%d]) %s", info.versionName, info.versionCode / 10, info.versionCode % 10, abi));
            } catch (Exception e) {
                FileLog.e(e);
            }
            FileLog.d("device = manufacturer=" + Build.MANUFACTURER + ", device=" + Build.DEVICE + ", model=" + Build.MODEL + ", product=" + Build.PRODUCT);
        }
        if (applicationContext == null) {
            applicationContext = getApplicationContext();
        }

        NativeLoader.initNativeLibs(ApplicationLoader.applicationContext);

        try {
            ConnectionsManager.native_setJava(false);
        } catch (UnsatisfiedLinkError error) {
            throw new RuntimeException("can't load native libraries " +  Build.CPU_ABI + " lookup folder " + NativeLoader.getAbiFolder());
        }
        new ForegroundDetector(this) {
            @Override
            public void onActivityStarted(Activity activity) {
                boolean wasInBackground = isBackground();
                super.onActivityStarted(activity);
                if (wasInBackground) {
                    ensureCurrentNetworkGet(true);
                    SimBindController.onAppForeground();
                }
            }

            @Override
            public void onActivityStopped(Activity activity) {
                final boolean wasInBackground = isBackground();
                super.onActivityStopped(activity);
                if (!wasInBackground && isBackground()) {
                    SimBindController.onAppBackground();
                }
            }
        };
        if (BuildConfig.DEBUG_VERSION) {
            new ANRDetector(FileLog::dumpANR);
        }

        if (BuildVars.LOGS_ENABLED) {
            FileLog.d("load libs time = " + (SystemClock.elapsedRealtime() - startTime));
        }

        applicationHandler = new Handler(applicationContext != null ? applicationContext.getMainLooper() : android.os.Looper.getMainLooper());

        AndroidUtilities.runOnUIThread(ApplicationLoader::startPushService);

        LauncherIconController.tryFixLauncherIconIfNeeded();
        ProxyRotationController.init();
        try {
            AyuSyncController.create();
        } catch (Throwable e) {
            FileLog.e(e);
        }

        //if (BuildConfig.DEBUG_PRIVATE_VERSION) {
        //    Choreographer60FpsContent.getInstance().addFrameCallback(debugEverySecondChecks, 1);
        //}
    }

    private final Runnable debugEverySecondChecks = () -> AndroidUtilities.runOnUIThread(() -> {
        NotificationCenter.sanitize();
    });

    public static void startPushService() {
        Context context = applicationContext;
        if (context == null) {
            return;
        }
        SharedPreferences preferences = MessagesController.getGlobalNotificationsSettings();
        boolean enabled;
        if (preferences.contains("pushService")) {
            enabled = preferences.getBoolean("pushService", true);
        } else {
            enabled = MessagesController.getMainSettings(UserConfig.selectedAccount).getBoolean("keepAliveService", false);
        }
        if (enabled) {
            try {
                context.startService(new Intent(context, NotificationsService.class));
            } catch (Throwable ignore) {

            }
        } else {
            try {
                context.stopService(new Intent(context, NotificationsService.class));
            } catch (Throwable ignore) {

            }
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // The widget engine's isolated process skips the client's start in onCreate, and so does every callback after it.
        if (org.telegram.utils.twidget.WidgetEngineService.isEngineProcess()) {
            return;
        }
        try {
            LocaleController.getInstance().onDeviceConfigurationChange(newConfig);
            AndroidUtilities.checkDisplaySize(applicationContext, newConfig);
            VideoCapturerDevice.checkScreenCapturerSize();
            AndroidUtilities.resetTabletFlag();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initPushServices() {
        AndroidUtilities.runOnUIThread(() -> {
            if (getPushProvider().hasServices()) {
                getPushProvider().onRequestPushToken();
            } else {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.d("No valid " + getPushProvider().getLogTitle() + " APK found.");
                }
                SharedConfig.pushStringStatus = "__NO_GOOGLE_PLAY_SERVICES__";
                PushListenerController.sendRegistrationToServer(getPushProvider().getPushType(), null);
            }
        }, 1000);
    }

    private boolean checkPlayServices() {
        try {
            int resultCode = GooglePlayServicesUtil.isGooglePlayServicesAvailable(this);
            return resultCode == ConnectionResult.SUCCESS;
        } catch (Exception e) {
            FileLog.e(e);
        }
        return true;
    }

    private static ConnectivityManager getConnectivityManager() {
        ConnectivityManager cm = connectivityManager;
        if (cm == null) {
            Context context = ApplicationLoader.applicationContext;
            if (context != null) {
                cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
                connectivityManager = cm;
            }
        }
        return cm;
    }

    private static boolean isWifiOrEthernet(NetworkInfo netInfo) {
        int type = netInfo.getType();
        return type == ConnectivityManager.TYPE_WIFI || type == ConnectivityManager.TYPE_ETHERNET;
    }

    private static boolean isFallbackNetworkConnected(ConnectivityManager cm) {
        if (cm == null) {
            return false;
        }
        NetworkInfo netInfo = cm.getNetworkInfo(ConnectivityManager.TYPE_MOBILE);
        if (netInfo != null && netInfo.isConnectedOrConnecting()) {
            return true;
        }
        netInfo = cm.getNetworkInfo(ConnectivityManager.TYPE_WIFI);
        return netInfo != null && netInfo.isConnectedOrConnecting();
    }

    private static long lastNetworkCheck = -1;
    private static void ensureCurrentNetworkGet() {
        final long now = SystemClock.elapsedRealtime();
        boolean force = lastNetworkCheck < 0 || now - lastNetworkCheck > 5000;
        ensureCurrentNetworkGet(force);
        if (force) {
            lastNetworkCheck = now;
        }
    }

    private static void ensureCurrentNetworkGet(boolean force) {
        if (force || currentNetworkInfo == null) {
            try {
                ConnectivityManager cm = getConnectivityManager();
                if (cm == null) {
                    return;
                }
                currentNetworkInfo = cm.getActiveNetworkInfo();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && networkCallback == null) {
                    synchronized (networkCallbackLock) {
                        if (networkCallback == null) {
                            ConnectivityManager.NetworkCallback cb = new ConnectivityManager.NetworkCallback() {
                                @Override
                                public void onAvailable(@NonNull Network network) {
                                    lastKnownNetworkType = -1;
                                    lastNetworkCheckTypeTime = 0;
                                }

                                @Override
                                public void onLost(@NonNull Network network) {
                                    lastKnownNetworkType = -1;
                                    lastNetworkCheckTypeTime = 0;
                                }

                                @Override
                                public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities networkCapabilities) {
                                    lastKnownNetworkType = -1;
                                    lastNetworkCheckTypeTime = 0;
                                }
                            };
                            cm.registerDefaultNetworkCallback(cb);
                            networkCallback = cb;
                        }
                    }
                }
            } catch (Throwable ignore) {

            }
        }
    }

    public static boolean isRoaming() {
        try {
            ensureCurrentNetworkGet(false);
            NetworkInfo netInfo = currentNetworkInfo;
            return netInfo != null && netInfo.isRoaming();
        } catch (Exception e) {
            FileLog.e(e);
        }
        return false;
    }

    public static boolean isConnectedOrConnectingToWiFi() {
        try {
            ensureCurrentNetworkGet(false);
            NetworkInfo netInfo = currentNetworkInfo;
            if (netInfo != null && isWifiOrEthernet(netInfo)) {
                NetworkInfo.State state = netInfo.getState();
                if (state == NetworkInfo.State.CONNECTED || state == NetworkInfo.State.CONNECTING || state == NetworkInfo.State.SUSPENDED) {
                    return true;
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return false;
    }

    public static boolean isConnectedToWiFi() {
        try {
            ensureCurrentNetworkGet(false);
            NetworkInfo netInfo = currentNetworkInfo;
            if (netInfo != null && isWifiOrEthernet(netInfo) && netInfo.getState() == NetworkInfo.State.CONNECTED) {
                return true;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return false;
    }

    public static boolean isConnectionSlow() {
        try {
            ensureCurrentNetworkGet(false);
            NetworkInfo netInfo = currentNetworkInfo;
            if (netInfo != null && netInfo.getType() == ConnectivityManager.TYPE_MOBILE) {
                switch (netInfo.getSubtype()) {
                    case TelephonyManager.NETWORK_TYPE_1xRTT:
                    case TelephonyManager.NETWORK_TYPE_CDMA:
                    case TelephonyManager.NETWORK_TYPE_EDGE:
                    case TelephonyManager.NETWORK_TYPE_GPRS:
                    case TelephonyManager.NETWORK_TYPE_IDEN:
                        return true;
                }
            }
        } catch (Throwable ignore) {

        }
        return false;
    }

    public static int getAutodownloadNetworkType() {
        try {
            ensureCurrentNetworkGet(false);
            NetworkInfo netInfo = currentNetworkInfo;
            if (netInfo == null) {
                return StatsController.TYPE_MOBILE;
            }
            if (isWifiOrEthernet(netInfo)) {
                long now = SystemClock.elapsedRealtime();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && (lastKnownNetworkType == StatsController.TYPE_MOBILE || lastKnownNetworkType == StatsController.TYPE_WIFI) && now - lastNetworkCheckTypeTime < 5000) {
                    return lastKnownNetworkType;
                }
                ConnectivityManager cm = getConnectivityManager();
                if (cm != null && cm.isActiveNetworkMetered()) {
                    lastKnownNetworkType = StatsController.TYPE_MOBILE;
                } else {
                    lastKnownNetworkType = StatsController.TYPE_WIFI;
                }
                lastNetworkCheckTypeTime = now;
                return lastKnownNetworkType;
            }
            if (netInfo.isRoaming()) {
                return StatsController.TYPE_ROAMING;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return StatsController.TYPE_MOBILE;
    }

    public static int getCurrentNetworkType() {
        if (isConnectedOrConnectingToWiFi()) {
            return StatsController.TYPE_WIFI;
        } else if (isRoaming()) {
            return StatsController.TYPE_ROAMING;
        } else {
            return StatsController.TYPE_MOBILE;
        }
    }

    public static boolean isNetworkOnlineFast() {
        try {
            ensureCurrentNetworkGet(false);
            NetworkInfo netInfo = currentNetworkInfo;
            if (netInfo == null) {
                return true;
            }
            if (netInfo.isConnectedOrConnecting() || netInfo.isAvailable()) {
                return true;
            }
            return isFallbackNetworkConnected(getConnectivityManager());
        } catch (Exception e) {
            FileLog.e(e);
            return true;
        }
    }

    public static boolean isNetworkOnlineRealtime() {
        try {
            ConnectivityManager cm = getConnectivityManager();
            if (cm == null) {
                return true;
            }
            NetworkInfo netInfo = cm.getActiveNetworkInfo();
            if (netInfo != null && (netInfo.isConnectedOrConnecting() || netInfo.isAvailable())) {
                return true;
            }
            return isFallbackNetworkConnected(cm);
        } catch (Exception e) {
            FileLog.e(e);
            return true;
        }
    }

    public static boolean isNetworkOnline() {
        boolean result = isNetworkOnlineRealtime();
        if (BuildVars.DEBUG_PRIVATE_VERSION) {
            boolean result2 = isNetworkOnlineFast();
            if (result != result2) {
                FileLog.d("network online mismatch");
            }
        }
        return result;
    }

    public static void startAppCenter(Activity context) {
        if (applicationLoaderInstance != null) {
            applicationLoaderInstance.startAppCenterInternal(context);
        }
    }

    public static void checkForUpdates() {
        if (applicationLoaderInstance != null) {
            applicationLoaderInstance.checkForUpdatesInternal();
        }
    }

    public static void appCenterLog(Throwable e) {
        if (applicationLoaderInstance != null) {
            applicationLoaderInstance.appCenterLogInternal(e);
        }
    }

    protected void appCenterLogInternal(Throwable e) {

    }

    protected void checkForUpdatesInternal() {

    }

    protected void startAppCenterInternal(Activity context) {

    }

    public static void logDualCamera(boolean success, boolean vendor) {
        if (applicationLoaderInstance != null) {
            applicationLoaderInstance.logDualCameraInternal(success, vendor);
        }
    }

    protected void logDualCameraInternal(boolean success, boolean vendor) {

    }

    public boolean checkApkInstallPermissions(final Context context) {
        return false;
    }

    public boolean openApkInstall(Activity activity, TLRPC.Document document) {
        return false;
    }

    public boolean showUpdateAppPopup(Context context, TLRPC.TL_help_appUpdate update, int account) {
        return false;
    }

    public boolean showCustomUpdateAppPopup(Context context, BetaUpdate update, int account) {
        return false;
    }

    public IUpdateLayout takeUpdateLayout(Activity activity, ViewGroup sideMenuContainer) {
        return null;
    }

    public TLRPC.Update parseTLUpdate(int constructor) {
        return null;
    }

    public void processUpdate(int currentAccount, TLRPC.Update update) {

    }

    public boolean onSuggestionFill(String suggestion, CharSequence[] output, boolean[] closeable) {
        return false;
    }

    public boolean onSuggestionClick(String suggestion) {
        return false;
    }

    public void addItemOptions(ItemOptions itemOptions) {

    }

    public boolean checkRequestPermissionResult(int requestCode, String[] permissions, int[] grantResults) {
        return false;
    }

    public boolean consumePush(int account, JSONObject json) {
        return false;
    }

    public void onResume() {

    }

    public boolean onPause() {
        return false;
    }

    public BaseFragment openSettings(int n) {
        return null;
    }

    public boolean isCustomUpdate() {
        return false;
    }
    public void downloadUpdate() {}
    public void cancelDownloadingUpdate() {}
    public boolean isDownloadingUpdate() {
        return false;
    }
    public float getDownloadingUpdateProgress() {
        return 0.0f;
    }
    public void checkUpdate(boolean force, Runnable whenDone) {}
    public BetaUpdate getUpdate() {
        return null;
    }
    public File getDownloadedUpdateFile() {
        return null;
    }
}
