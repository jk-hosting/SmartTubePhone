package com.jk.smarttubephone.cast;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;

import com.jk.smarttubephone.R;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.utils.MessageHelpers;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * The cast session with a TV running SmartTube (its remote control switched on): pairing, the
 * connection with automatic reconnects, commands, and what the TV reports back (video, position,
 * play state). One session at a time, for the whole app. Listeners are called on the main thread.
 */
public final class CastManager {
    private static final String TAG = CastManager.class.getSimpleName();
    static final String APP = "android-phone-19.40.36";
    private static final String REMOTE_NAME = "SmartTube Phone";
    /** Lounge play states, as SmartTube posts them. */
    public static final int TV_PLAYING = 1;
    public static final int TV_PAUSED = 2;
    public static final int TV_LOADING = 3;
    /** A video sent to the TV counts as on its way for this long, then as missed. */
    private static final long PENDING_MS = 20_000;
    private static final long VOLUME_STEP = 5;

    public interface Listener {
        void onCastChanged();
    }

    public interface PairCallback {
        void onPaired(LoungeClient.Screen screen);

        void onPairFailed(String message);
    }

    public interface DiscoveryCallback {
        /** SmartTube TVs on this Wi-Fi (empty when none answered). */
        void onFound(List<DialClient.Device> devices);
    }

    /** How long to listen for TVs on the Wi-Fi. */
    private static final int DISCOVERY_MS = 3_000;
    /** How long a TV found on Wi-Fi gets to register the pairing code with YouTube. */
    private static final long WIFI_PAIR_TIMEOUT_MS = 15_000;

    public enum State {IDLE, CONNECTING, CONNECTED, RECONNECTING}

    private static CastManager sInstance;
    private final Context mContext;
    private final CastStore mStore;
    private final Handler mMain = new Handler(Looper.getMainLooper());
    private final ExecutorService mForward = Executors.newSingleThreadExecutor();
    /** Wi-Fi search and linking: slow, so kept off the session's thread. */
    private final ExecutorService mDiscovery = Executors.newSingleThreadExecutor();
    private final List<Listener> mListeners = new CopyOnWriteArrayList<>();
    private volatile int mGeneration;
    private LoungeClient mClient;
    private LoungeClient.Screen mScreen;
    private State mState = State.IDLE;
    private Boolean mScreenOnline;

    // What the TV reports
    private String mTvVideoId;
    private int mTvState = -1;
    private long mTvPositionMs;
    private long mTvDurationMs;
    private long mTvUpdatedAt;
    private int mTvVolume = -1;

    // The last video sent from here (title and picture for the TV's video)
    private Video mSentVideo;
    private long mSentPositionMs;
    private long mSentAt;
    private boolean mSentArrived;

    private CastManager(Context context) {
        mContext = context.getApplicationContext();
        mStore = new CastStore(mContext);
    }

    public static CastManager instance(Context context) {
        if (sInstance == null) {
            sInstance = new CastManager(context);
        }
        return sInstance;
    }

    public void addListener(Listener listener) {
        if (!mListeners.contains(listener)) {
            mListeners.add(listener);
        }
    }

    public void removeListener(Listener listener) {
        mListeners.remove(listener);
    }

    // Paired TVs

    public List<LoungeClient.Screen> getScreens() {
        return mStore.getScreens();
    }

    public void forget(LoungeClient.Screen screen) {
        if (mScreen != null && mScreen.id.equals(screen.id)) {
            stop(false);
        }
        mStore.remove(screen.id);
        notifyChanged();
    }

    /** Looks up the TV showing this code and remembers it. */
    public void pair(final String code, final PairCallback callback) {
        mForward.execute(() -> {
            try {
                LoungeClient.Screen screen = LoungeClient.pair(code);
                mStore.save(screen);
                mMain.post(() -> callback.onPaired(screen));
            } catch (LoungeClient.LoungeException e) {
                Log.e(TAG, "Pairing failed: %s", e.getMessage());
                String message = e.code == 404 ? mContext.getString(R.string.stp_cast_code_wrong) :
                        mContext.getString(R.string.stp_cast_error, e.getMessage());
                mMain.post(() -> callback.onPairFailed(message));
            } catch (IOException | RuntimeException e) {
                Log.e(TAG, "Pairing failed: %s", e.getMessage());
                String message = mContext.getString(R.string.stp_cast_error, String.valueOf(e.getMessage()));
                mMain.post(() -> callback.onPairFailed(message));
            }
        });
    }

    // TVs on this Wi-Fi (DIAL)

    /** Looks for SmartTube TVs on this Wi-Fi. Takes a few seconds; answers on the main thread. */
    public void discover(final DiscoveryCallback callback) {
        mDiscovery.execute(() -> {
            List<DialClient.Device> devices;
            try {
                devices = DialClient.discover(DISCOVERY_MS);
            } catch (IOException | RuntimeException e) {
                Log.e(TAG, "Wi-Fi search failed: %s", e.getMessage());
                devices = new ArrayList<>();
            }
            final List<DialClient.Device> found = devices;
            mMain.post(() -> callback.onFound(found));
        });
    }

    /** The linked TV a TV found on Wi-Fi is, or null when it isn't linked (or was forgotten). */
    public LoungeClient.Screen getScreenFor(DialClient.Device device) {
        String screenId = mStore.getDialScreenId(device.id);
        if (screenId == null) {
            return null;
        }
        for (LoungeClient.Screen screen : getScreens()) {
            if (screen.id.equals(screenId)) {
                return screen;
            }
        }
        return null;
    }

    /**
     * Links a TV found on Wi-Fi without a code: starts YouTube on it with a code made up here, which
     * the TV registers with YouTube, then looks the TV up with that code and remembers it.
     */
    public void pairOverWifi(final DialClient.Device device, final PairCallback callback) {
        mDiscovery.execute(() -> {
            String code = DialClient.newPairingCode();
            try {
                DialClient.launch(device, code);
            } catch (IOException | RuntimeException e) {
                Log.e(TAG, "Wi-Fi launch failed: %s", e.getMessage());
                String message = mContext.getString(R.string.stp_cast_wifi_unreachable, device.name);
                mMain.post(() -> callback.onPairFailed(message));
                return;
            }

            // The TV registers the code in the background: until then YouTube doesn't know it
            long deadline = SystemClock.elapsedRealtime() + WIFI_PAIR_TIMEOUT_MS;
            String failure;
            sleep(700);
            while (true) {
                try {
                    LoungeClient.Screen screen = LoungeClient.pairWithCode(code);
                    mStore.save(screen);
                    mStore.setDialScreenId(device.id, screen.id);
                    mMain.post(() -> callback.onPaired(screen));
                    return;
                } catch (LoungeClient.LoungeException e) {
                    if (e.code != 404 && e.code != 400) {
                        Log.e(TAG, "Wi-Fi pairing failed: %s", e.getMessage());
                        failure = mContext.getString(R.string.stp_cast_error, e.getMessage());
                        break;
                    }
                } catch (IOException | RuntimeException e) {
                    Log.e(TAG, "Wi-Fi pairing failed: %s", e.getMessage());
                    failure = mContext.getString(R.string.stp_cast_error, String.valueOf(e.getMessage()));
                    break;
                }
                if (SystemClock.elapsedRealtime() >= deadline) {
                    failure = mContext.getString(R.string.stp_cast_wifi_no_reply, device.name);
                    break;
                }
                sleep(1_000);
            }

            final String message = failure;
            mMain.post(() -> callback.onPairFailed(message));
        });
    }

    // Session

    /** Connects to the TV and plays the video there from this position (no video: just connect). */
    public void start(LoungeClient.Screen screen, Video video, long positionMs) {
        stopSession(mState != State.IDLE, false);

        final int generation = ++mGeneration;
        final LoungeClient client = new LoungeClient(mStore.getDeviceId(), REMOTE_NAME, APP);
        mClient = client;
        mScreen = screen;
        mScreenOnline = null;
        resetTv();
        mStore.setLast(screen.id);
        if (video != null) {
            markSent(video, positionMs);
        }
        setState(State.CONNECTING);

        mForward.execute(() -> {
            if (!bind(generation, client, false)) {
                mMain.post(() -> {
                    if (generation == mGeneration) {
                        MessageHelpers.showLongMessage(mContext, mContext.getString(R.string.stp_cast_connect_failed, screen.name));
                        stopSession(false, false);
                        setState(State.IDLE);
                    }
                });
                return;
            }

            mMain.post(() -> {
                if (generation == mGeneration) {
                    setState(State.CONNECTED);
                }
            });

            if (video != null) {
                sendNow(generation, client, "setPlaylist", playlistParams(video, positionMs));
            }

            Thread poller = new Thread(() -> pollLoop(generation, client), "CastPoll");
            poller.setDaemon(true);
            poller.start();
        });
    }

    /**
     * Ends the session.
     *
     * @param stopTv also stop the video on the TV (otherwise it plays on)
     */
    public void stop(boolean stopTv) {
        if (mState == State.IDLE) {
            return;
        }
        stopSession(true, stopTv);
        setState(State.IDLE);
    }

    /**
     * @param terminate tell the server the remote is leaving (otherwise the session just times out)
     * @param stopTv    stop the video on the TV first
     */
    private void stopSession(boolean terminate, boolean stopTv) {
        mGeneration++;
        final LoungeClient client = mClient;
        mClient = null;
        if (client == null) {
            return;
        }
        if (terminate) {
            // After the commands already queued; the generation check no longer applies to these
            mForward.execute(() -> {
                if (stopTv && client.isConnected()) {
                    try {
                        client.send("stopVideo", null);
                    } catch (IOException | RuntimeException e) {
                        Log.e(TAG, "stopVideo failed: %s", e.getMessage());
                    }
                }
                client.disconnect();
            });
        } else {
            client.abort();
        }
    }

    /** Opens a session (refreshing the TV's token when needed). Runs on the forward thread. */
    private boolean bind(int generation, LoungeClient client, boolean refreshFirst) {
        LoungeClient.Screen screen = mScreen;
        if (generation != mGeneration || screen == null) {
            return false;
        }

        try {
            boolean expired = screen.expiration > 0 && screen.expiration < System.currentTimeMillis() + 60_000;
            if (refreshFirst || expired || screen.token == null) {
                if (LoungeClient.refreshToken(screen)) {
                    mStore.save(screen);
                }
            }
            List<JSONArray> events = client.connect(screen);
            postEvents(generation, events);
            return true;
        } catch (LoungeClient.LoungeException e) {
            Log.e(TAG, "Bind failed: %s", e.getMessage());
            if (e.isAuthError() && !refreshFirst) {
                return bind(generation, client, true);
            }
            return false;
        } catch (IOException | RuntimeException e) {
            Log.e(TAG, "Bind failed: %s", e.getMessage());
            return false;
        }
    }

    private void pollLoop(int generation, LoungeClient client) {
        int failures = 0;

        while (generation == mGeneration) {
            long started = SystemClock.elapsedRealtime();
            try {
                client.poll((name, event) -> postEvent(generation, name, event));
                failures = 0;
                if (SystemClock.elapsedRealtime() - started < 1_000) {
                    sleep(1_000); // an empty reply: don't hammer the server
                }
            } catch (IOException | RuntimeException e) {
                if (generation != mGeneration) {
                    return;
                }
                failures++;
                Log.e(TAG, "Poll failed (%s): %s", failures, e.getMessage());

                boolean sessionLost = e instanceof LoungeClient.LoungeException &&
                        (((LoungeClient.LoungeException) e).isSessionLost() || ((LoungeClient.LoungeException) e).isAuthError());

                if (failures >= 2) {
                    mMain.post(() -> {
                        if (generation == mGeneration && mState == State.CONNECTED) {
                            setState(State.RECONNECTING);
                        }
                    });
                }

                if (failures > 1) {
                    sleep(Math.min(30_000, 1_000L << Math.min(failures, 5)));
                }

                if (sessionLost || failures >= 3) {
                    final boolean auth = e instanceof LoungeClient.LoungeException && ((LoungeClient.LoungeException) e).isAuthError();
                    boolean bound = rebindOnForward(generation, client, auth);
                    if (bound) {
                        failures = 0;
                        mMain.post(() -> {
                            if (generation == mGeneration) {
                                setState(State.CONNECTED);
                            }
                        });
                    }
                }
            }
        }
    }

    private boolean rebindOnForward(int generation, LoungeClient client, boolean refresh) {
        try {
            Future<Boolean> result = mForward.submit(() -> bind(generation, client, refresh));
            return result.get();
        } catch (Exception e) {
            return false;
        }
    }

    // Commands

    /** Plays a video on the TV (from the start, or where the TV left it). */
    public void castVideo(Video video, long positionMs) {
        if (!isActive() || video == null || video.videoId == null) {
            return;
        }
        markSent(video, positionMs);
        command("setPlaylist", playlistParams(video, positionMs));
        notifyChanged();
    }

    public void play() {
        snapshotPosition();
        mTvState = TV_PLAYING;
        command("play", null);
        notifyChanged();
    }

    public void pause() {
        snapshotPosition();
        mTvState = TV_PAUSED;
        command("pause", null);
        notifyChanged();
    }

    public void togglePlayback() {
        if (isTvPlaying()) {
            pause();
        } else {
            play();
        }
    }

    public void seekTo(long positionMs) {
        positionMs = Math.max(0, positionMs);
        if (mTvDurationMs > 0) {
            positionMs = Math.min(positionMs, mTvDurationMs - 1_000);
        }
        mTvPositionMs = positionMs;
        mTvUpdatedAt = SystemClock.elapsedRealtime();
        Map<String, String> params = new LinkedHashMap<>();
        params.put("newTime", String.valueOf(positionMs / 1000));
        command("seekTo", params);
        notifyChanged();
    }

    public void seekBy(long deltaMs) {
        seekTo(getTvPositionMs() + deltaMs);
    }

    public void next() {
        command("next", null);
    }

    public void previous() {
        command("previous", null);
    }

    /** TV volume up (1) or down (-1) by a step. */
    public void volumeStep(int direction) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("delta", String.valueOf(direction * VOLUME_STEP));
        command("setVolume", params);
    }

    private void command(final String name, final Map<String, String> params) {
        final LoungeClient client = mClient;
        final int generation = mGeneration;
        if (client == null) {
            return;
        }
        mForward.execute(() -> sendNow(generation, client, name, params));
    }

    /** Runs on the forward thread. Rebinds once when the session turns out to be gone. */
    private void sendNow(int generation, LoungeClient client, String name, Map<String, String> params) {
        if (generation != mGeneration) {
            return;
        }
        try {
            client.send(name, params);
        } catch (LoungeClient.LoungeException e) {
            Log.e(TAG, "Command %s failed: %s", name, e.getMessage());
            if ((e.isSessionLost() || e.isAuthError()) && bind(generation, client, e.isAuthError())) {
                try {
                    client.send(name, params);
                    return;
                } catch (IOException e2) {
                    Log.e(TAG, "Command %s failed again: %s", name, e2.getMessage());
                }
            }
            reportCommandFailure(generation);
        } catch (IOException | RuntimeException e) {
            Log.e(TAG, "Command %s failed: %s", name, e.getMessage());
            reportCommandFailure(generation);
        }
    }

    private void reportCommandFailure(int generation) {
        mMain.post(() -> {
            if (generation == mGeneration && mScreen != null) {
                MessageHelpers.showMessage(mContext, mContext.getString(R.string.stp_cast_command_failed, mScreen.name));
            }
        });
    }

    private static Map<String, String> playlistParams(Video video, long positionMs) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("videoId", video.videoId);
        params.put("currentTime", String.valueOf(Math.max(0, positionMs) / 1000));
        // A YouTube playlist plays on as a playlist; otherwise the server makes a queue
        if (video.playlistId != null && video.playlistId.startsWith("PL")) {
            params.put("listId", video.playlistId);
            if (video.playlistIndex >= 0) {
                params.put("currentIndex", String.valueOf(video.playlistIndex));
            }
        }
        return params;
    }

    // Events from the TV and the server

    private void postEvents(int generation, List<JSONArray> events) {
        for (JSONArray event : events) {
            postEvent(generation, event.optString(0, ""), event);
        }
    }

    private void postEvent(int generation, String name, JSONArray event) {
        if ("noop".equals(name) || "c".equals(name) || "S".equals(name)) {
            return;
        }
        mMain.post(() -> {
            if (generation == mGeneration) {
                onEvent(name, event);
            }
        });
    }

    private void onEvent(String name, JSONArray event) {
        JSONObject args = event.optJSONObject(1);

        switch (name) {
            case "loungeStatus":
                if (args != null) {
                    Boolean online = isScreenListed(args.optString("devices", null));
                    boolean cameBack = Boolean.FALSE.equals(mScreenOnline) && Boolean.TRUE.equals(online);
                    mScreenOnline = online;
                    if (cameBack && mSentVideo != null && !mSentArrived) {
                        castVideo(mSentVideo, mSentPositionMs); // the TV wasn't listening when it was sent
                    }
                }
                break;
            case "loungeScreenDisconnected":
                mScreenOnline = false;
                break;
            case "nowPlaying":
                if (args != null) {
                    String videoId = args.optString("videoId", "");
                    mTvVideoId = videoId.isEmpty() ? null : videoId;
                    if (mTvVideoId != null && mSentVideo != null && mTvVideoId.equals(mSentVideo.videoId)) {
                        mSentAt = 0; // arrived
                        mSentArrived = true;
                    }
                    readState(args);
                }
                break;
            case "onStateChange":
                if (args != null) {
                    readState(args);
                }
                break;
            case "onVolumeChanged":
                if (args != null) {
                    mTvVolume = parseInt(args.optString("volume", null), mTvVolume);
                }
                break;
            default:
                return; // nothing the UI shows
        }

        notifyChanged();
    }

    private void readState(JSONObject args) {
        mTvState = parseInt(args.optString("state", null), mTvState);
        long duration = parseSeconds(args.optString("duration", null));
        if (duration > 0) {
            mTvDurationMs = duration;
        }
        long position = parseSeconds(args.optString("currentTime", null));
        if (position >= 0) {
            mTvPositionMs = position;
            mTvUpdatedAt = SystemClock.elapsedRealtime();
        }
    }

    /** True when the TV is in the lounge, null when the list can't be read. */
    private static Boolean isScreenListed(String devicesJson) {
        if (devicesJson == null) {
            return null;
        }
        try {
            JSONArray devices = new JSONArray(devicesJson);
            for (int i = 0; i < devices.length(); i++) {
                JSONObject device = devices.optJSONObject(i);
                if (device != null && "LOUNGE_SCREEN".equals(device.optString("type"))) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return null;
        }
    }

    // State for the UI

    public State getState() {
        return mState;
    }

    /** Connecting, connected or reconnecting. */
    public boolean isActive() {
        return mState != State.IDLE;
    }

    public LoungeClient.Screen getScreen() {
        return mScreen;
    }

    public String getScreenName() {
        return mScreen != null ? mScreen.name : null;
    }

    /** False when the TV isn't listening (SmartTube closed, or its remote control off). */
    public boolean isScreenOffline() {
        return Boolean.FALSE.equals(mScreenOnline);
    }

    /** The video on the TV: what it reports, or what was just sent to it. */
    public String getTvVideoId() {
        if (hasPendingVideo()) {
            return mSentVideo.videoId;
        }
        return mTvVideoId;
    }

    /** The video sent from here, when it's the one on the TV (for its title and picture). */
    public Video getTvVideo() {
        String videoId = getTvVideoId();
        return mSentVideo != null && videoId != null && videoId.equals(mSentVideo.videoId) ? mSentVideo : null;
    }

    /** A video was sent and the TV hasn't reported it yet. */
    public boolean hasPendingVideo() {
        return mSentVideo != null && mSentAt > 0 && SystemClock.elapsedRealtime() - mSentAt < PENDING_MS;
    }

    public boolean isTvPlaying() {
        return mTvState == TV_PLAYING;
    }

    public boolean isTvLoading() {
        return hasPendingVideo() || mTvState == TV_LOADING;
    }

    public long getTvPositionMs() {
        long position = mTvPositionMs;
        if (mTvState == TV_PLAYING && mTvUpdatedAt > 0) {
            position += SystemClock.elapsedRealtime() - mTvUpdatedAt;
        }
        if (mTvDurationMs > 0) {
            position = Math.min(position, mTvDurationMs);
        }
        return Math.max(0, position);
    }

    public long getTvDurationMs() {
        return mTvDurationMs;
    }

    public int getTvVolume() {
        return mTvVolume;
    }

    // Helpers

    private void markSent(Video video, long positionMs) {
        mSentVideo = video;
        mSentPositionMs = positionMs;
        mSentAt = SystemClock.elapsedRealtime();
        mSentArrived = false;
        if (!TextUtils.equals(video.videoId, mTvVideoId)) {
            mTvPositionMs = 0;
            mTvDurationMs = 0;
            mTvUpdatedAt = 0;
            mTvState = TV_LOADING;
        }
    }

    private void resetTv() {
        mTvVideoId = null;
        mTvState = -1;
        mTvPositionMs = 0;
        mTvDurationMs = 0;
        mTvUpdatedAt = 0;
        mTvVolume = -1;
        mSentVideo = null;
        mSentPositionMs = 0;
        mSentAt = 0;
        mSentArrived = false;
    }

    private void snapshotPosition() {
        mTvPositionMs = getTvPositionMs();
        mTvUpdatedAt = SystemClock.elapsedRealtime();
    }

    private void setState(State state) {
        if (mState != state) {
            mState = state;
            if (state == State.IDLE) {
                mScreen = null;
                mScreenOnline = null;
                resetTv();
            }
            notifyChanged();
        }
    }

    private void notifyChanged() {
        for (Listener listener : mListeners) {
            listener.onCastChanged();
        }
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value != null ? (int) Float.parseFloat(value) : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static long parseSeconds(String value) {
        try {
            return value != null && !value.isEmpty() ? (long) (Float.parseFloat(value) * 1000) : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
