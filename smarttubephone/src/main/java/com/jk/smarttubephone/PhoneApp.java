package com.jk.smarttubephone;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.multidex.MultiDexApplication;

import com.jk.smarttubephone.service.PlaybackService;
import com.jk.smarttubephone.ui.browse.BrowseActivity;
import com.jk.smarttubephone.ui.channel.ChannelActivity;
import com.jk.smarttubephone.ui.channel.ChannelUploadsActivity;
import com.jk.smarttubephone.ui.dialog.AppDialogActivity;
import com.jk.smarttubephone.ui.dialog.PhoneSettings;
import com.jk.smarttubephone.ui.playback.PlaybackActivity;
import com.jk.smarttubephone.ui.search.SearchActivity;
import com.jk.smarttubephone.ui.signin.AddDeviceActivity;
import com.jk.smarttubephone.ui.signin.SignInActivity;
import com.jk.smarttubephone.ui.web.WebBrowserActivity;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.views.AddDeviceView;
import com.liskovsoft.smartyoutubetv2.common.app.views.AppDialogView;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView;
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView;
import com.liskovsoft.smartyoutubetv2.common.app.views.SplashView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.app.views.WebBrowserView;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.ExoMediaSourceFactory;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.NetworkData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.utils.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity;

import org.conscrypt.Conscrypt;

import java.lang.Thread.UncaughtExceptionHandler;
import java.security.Provider;
import java.security.Security;

public class PhoneApp extends MultiDexApplication {
    private static final String PREFS = "smarttube_phone";
    private static final String KEY_DEFAULTS_APPLIED = "defaults_applied_v1";

    static {
        // Same as the TV app: better for streams (less buffering)
        System.setProperty("http.keepAlive", "false");
    }

    @Override
    public void onCreate() {
        super.onCreate();

        // Must run before any prefs are read (see the TV app's MainApplication)
        Provider conscryptProvider = null;
        try {
            conscryptProvider = Conscrypt.newProvider();
        } catch (Throwable e) {
            // UnsatisfiedLinkError
        }

        if (conscryptProvider != null && NetworkData.instance(this).isConscryptEnabled()) {
            try {
                Security.insertProviderAt(conscryptProvider, 1);
            } catch (Throwable e) {
                // UnsatisfiedLinkError
            }
        }

        MotherActivity.enablePhoneUi(true);
        PhoneSettings.applyPopupMessages(this);

        setupGlobalExceptionHandler();
        setupViewManager();
        // Same as the TV app: lets live streams that only have a SABR URL find their live point
        ExoMediaSourceFactory.installSabrLiveHead();
        applyPhoneDefaults();
        createNotificationChannel();
    }

    private void setupViewManager() {
        ViewManager viewManager = ViewManager.instance(this);

        viewManager.setRoot(BrowseActivity.class);
        viewManager.register(SplashView.class, SplashActivity.class); // root, no parent
        viewManager.register(BrowseView.class, BrowseActivity.class); // root, no parent
        viewManager.register(PlaybackView.class, PlaybackActivity.class, BrowseActivity.class);
        viewManager.register(AppDialogView.class, AppDialogActivity.class, BrowseActivity.class);
        viewManager.register(SearchView.class, SearchActivity.class, BrowseActivity.class);
        viewManager.register(SignInView.class, SignInActivity.class, BrowseActivity.class);
        viewManager.register(AddDeviceView.class, AddDeviceActivity.class, BrowseActivity.class);
        viewManager.register(ChannelView.class, ChannelActivity.class, BrowseActivity.class);
        viewManager.register(ChannelUploadsView.class, ChannelUploadsActivity.class, BrowseActivity.class);
        viewManager.register(WebBrowserView.class, WebBrowserActivity.class, BrowseActivity.class);
    }

    /**
     * One-time defaults that suit a phone better than the TV ones. The user can change them later.
     */
    private void applyPhoneDefaults() {
        SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_DEFAULTS_APPLIED, false)) {
            return;
        }

        // The TV screensaver keeps the screen on for a minute after each touch, then dims it.
        // A phone has its own screen timeout, so let that one rule outside the player.
        GeneralData.instance(this).setScreensaverTimeoutMs(GeneralData.SCREENSAVER_TIMEOUT_NEVER);

        // Like other phone players: going home turns the video into a picture-in-picture window
        PlayerData.instance(this).setBackgroundMode(PlayerData.BACKGROUND_MODE_PIP);

        prefs.edit().putBoolean(KEY_DEFAULTS_APPLIED, true).apply();
    }

    private void createNotificationChannel() {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            NotificationChannel channel = new NotificationChannel(PlaybackService.CHANNEL_ID,
                    getString(R.string.stp_playback_channel), NotificationManager.IMPORTANCE_LOW);
            channel.setShowBadge(false);
            manager.createNotificationChannel(channel);
        }
    }

    private void setupGlobalExceptionHandler() {
        UncaughtExceptionHandler defaultHandler = Thread.getDefaultUncaughtExceptionHandler();

        if (defaultHandler == null) {
            return;
        }

        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            if (shouldIgnore(e)) {
                MessageHelpers.showLongMessage(this, e.getMessage());
                return;
            }

            defaultHandler.uncaughtException(t, e);
        });
    }

    private boolean shouldIgnore(Throwable e) {
        return Helpers.containsAny(e.getMessage(),
                "KatnissVoiceInteractionService", "ListenableFuture", "Missing android.support.FILE_PROVIDER_PATHS meta-data")
                || e.getClass().getName().startsWith("org.chromium");
    }
}
