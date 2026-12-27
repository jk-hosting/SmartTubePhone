package com.jk.smarttubephone.service;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.IBinder;
import android.support.v4.media.session.MediaSessionCompat;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.playback.PlaybackActivity;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;

/**
 * Media notification + foreground service, so audio keeps playing when the player goes to the
 * background (background mode "sound" or PiP) and HyperOS doesn't kill it.
 */
public class PlaybackService extends Service {
    public static final String CHANNEL_ID = "playback";
    private static final int NOTIFICATION_ID = 7342;
    private static final String ACTION_PLAY_PAUSE = "com.jk.smarttubephone.PLAY_PAUSE";
    private static final String ACTION_NEXT = "com.jk.smarttubephone.NEXT";
    private static final String ACTION_PREVIOUS = "com.jk.smarttubephone.PREVIOUS";
    private static final String ACTION_CLOSE = "com.jk.smarttubephone.CLOSE";

    private static PlaybackService sInstance;
    private static MediaSessionCompat.Token sToken;
    private static CharSequence sTitle;
    private static CharSequence sText;
    private static Bitmap sArt;
    private static boolean sPlaying;

    /** Shows or refreshes the notification. Only starts the service from the foreground. */
    public static void show(Context context, MediaSessionCompat.Token token, CharSequence title, CharSequence text, boolean playing, boolean canStart) {
        sToken = token;
        sTitle = title;
        sText = text;
        sPlaying = playing;

        if (sInstance != null) {
            sInstance.refresh();
            return;
        }

        if (!canStart) {
            return;
        }

        try {
            ContextCompat.startForegroundService(context, new Intent(context, PlaybackService.class));
        } catch (Exception e) {
            // ForegroundServiceStartNotAllowedException and friends: the app isn't in the foreground
            e.printStackTrace();
        }
    }

    public static void setArt(Bitmap art) {
        sArt = art;
        if (sInstance != null) {
            sInstance.refresh();
        }
    }

    public static void hide() {
        PlaybackService instance = sInstance;
        sInstance = null; // don't refresh a stopping service
        if (instance != null) {
            instance.stopForeground(true);
            instance.stopSelf();
        }
    }

    public static Bitmap getArt() {
        return sArt;
    }

    public static boolean isRunning() {
        return sInstance != null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        sInstance = this;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // App swiped away from recents: stop playing in the background
        // (don't finish views here: that would start the parent screen)
        PlaybackView view = PlaybackPresenter.instance(this).getView();
        if (view != null && !view.isInPIPMode()) {
            view.setPlayWhenReady(false);
            view.blockEngine(false);
        }
        hide();
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Must call startForeground() promptly after startForegroundService()
        sInstance = this;
        startInForeground();

        String action = intent != null ? intent.getAction() : null;

        if (action != null) {
            PlaybackPresenter presenter = PlaybackPresenter.instance(this);
            PlaybackView view = presenter.getView();

            switch (action) {
                case ACTION_PLAY_PAUSE:
                    if (view != null) {
                        boolean play = !view.getPlayWhenReady();
                        view.setPlayWhenReady(play);
                        sPlaying = play;
                        refresh();
                    }
                    break;
                case ACTION_NEXT:
                    presenter.onNextClicked();
                    break;
                case ACTION_PREVIOUS:
                    presenter.onPreviousClicked();
                    break;
                case ACTION_CLOSE:
                    // Swiped away while paused: close a player that's hidden (minimised or in the
                    // background) without bringing the app forward
                    if (!ViewManager.instance(this).isPlayerInForeground() &&
                            presenter.getContext() instanceof PlaybackActivity) {
                        ((PlaybackActivity) presenter.getContext()).closeQuietly();
                    }
                    hide();
                    break;
            }
        }

        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (sInstance == this) {
            sInstance = null;
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startInForeground() {
        Notification notification = build();
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        } catch (Exception e) {
            e.printStackTrace();
            stopSelf();
        }
    }

    private void refresh() {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            try {
                manager.notify(NOTIFICATION_ID, build());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private Notification build() {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.stp_ic_play)
                .setContentTitle(sTitle)
                .setContentText(sText)
                .setLargeIcon(sArt)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setOngoing(sPlaying)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setContentIntent(openPlayerIntent())
                .setDeleteIntent(actionIntent(ACTION_CLOSE, 4))
                .addAction(R.drawable.stp_ic_prev, "Previous", actionIntent(ACTION_PREVIOUS, 1))
                .addAction(sPlaying ? R.drawable.stp_ic_pause : R.drawable.stp_ic_play, sPlaying ? "Pause" : "Play", actionIntent(ACTION_PLAY_PAUSE, 2))
                .addAction(R.drawable.stp_ic_next, "Next", actionIntent(ACTION_NEXT, 3));

        androidx.media.app.NotificationCompat.MediaStyle style = new androidx.media.app.NotificationCompat.MediaStyle()
                .setShowActionsInCompactView(0, 1, 2);
        if (sToken != null) {
            style.setMediaSession(sToken);
        }
        builder.setStyle(style);

        return builder.build();
    }

    private PendingIntent actionIntent(String action, int requestCode) {
        Intent intent = new Intent(this, PlaybackService.class);
        intent.setAction(action);
        return PendingIntent.getService(this, requestCode, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private PendingIntent openPlayerIntent() {
        Intent intent = new Intent(this, PlaybackActivity.class);
        // Bring the running player forward in the app's task (never a second player)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
