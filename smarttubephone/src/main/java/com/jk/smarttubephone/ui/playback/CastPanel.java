package com.jk.smarttubephone.ui.playback;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.cast.CastManager;
import com.jk.smarttubephone.cast.CastSheet;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.widget.Images;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;

/**
 * Takes the place of the video while it plays on a TV: the video's picture, where it plays, and
 * remote controls (play/pause, seek, previous/next) that act on the TV.
 */
class CastPanel extends FrameLayout {
    interface Callbacks {
        void onMinimize();

        void onCastButton();
    }

    private static final long REFRESH_MS = 500;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final CastManager mCast;
    private final ImageView mPoster;
    private final TextView mStatus;
    private final ImageView mPlayPause;
    private final ProgressBar mLoading;
    private final TextView mTime;
    private final SeekBarView mSeekBar;
    private String mPosterVideoId;
    private boolean mScrubbing;
    private boolean mRunning;

    private final Runnable mRefresh = new Runnable() {
        @Override
        public void run() {
            update();
            if (mRunning) {
                mHandler.postDelayed(this, REFRESH_MS);
            }
        }
    };

    CastPanel(Context context, Callbacks callbacks) {
        super(context);
        mCast = CastManager.instance(context);
        setBackgroundColor(0xFF000000);
        setClickable(true); // the player's gestures don't apply while casting

        mPoster = new ImageView(context);
        mPoster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mPoster.setAlpha(0.45f);
        addView(mPoster, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View shade = new View(context);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x99000000, 0x33000000, 0xCC000000}));
        addView(shade, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Top: minimise, where it plays, cast menu
        LinearLayout top = new LinearLayout(context);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(context, 6), Ui.dp(context, 4), Ui.dp(context, 6), 0);
        ImageView minimize = button(context, R.drawable.stp_ic_down, 44, R.string.stp_cd_minimize);
        minimize.setOnClickListener(v -> callbacks.onMinimize());
        top.addView(minimize);
        mStatus = Ui.lines(Ui.text(context, "", 14, 0xFFFFFFFF, true), 2);
        mStatus.setPadding(Ui.dp(context, 4), 0, Ui.dp(context, 8), 0);
        mStatus.setShadowLayer(4, 0, 0, 0x99000000);
        top.addView(mStatus, Ui.weight());
        ImageView cast = button(context, R.drawable.stp_ic_cast_connected, 44, R.string.stp_cd_cast);
        cast.setImageTintList(ColorStateList.valueOf(Ui.ACCENT));
        cast.setOnClickListener(v -> callbacks.onCastButton());
        top.addView(cast);
        addView(top, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        // Centre: TV transport
        LinearLayout center = new LinearLayout(context);
        center.setOrientation(LinearLayout.HORIZONTAL);
        center.setGravity(Gravity.CENTER);
        ImageView previous = button(context, R.drawable.stp_ic_prev, 48, R.string.stp_cd_previous);
        previous.setOnClickListener(v -> mCast.previous());
        ImageView back = button(context, R.drawable.stp_ic_rewind, 48, R.string.stp_cd_seek_back);
        back.setOnClickListener(v -> mCast.seekBy(-seekStep()));
        ImageView forward = button(context, R.drawable.stp_ic_forward, 48, R.string.stp_cd_seek_forward);
        forward.setOnClickListener(v -> mCast.seekBy(seekStep()));
        ImageView next = button(context, R.drawable.stp_ic_next, 48, R.string.stp_cd_next);
        next.setOnClickListener(v -> mCast.next());

        FrameLayout playBox = new FrameLayout(context);
        mPlayPause = button(context, R.drawable.stp_ic_play, 64, R.string.stp_cd_play_pause);
        mPlayPause.setBackground(Ui.circle(0x59000000));
        int pad = Ui.dp(context, 15);
        mPlayPause.setPadding(pad, pad, pad, pad);
        mPlayPause.setOnClickListener(v -> {
            mCast.togglePlayback();
            update();
        });
        playBox.addView(mPlayPause, new FrameLayout.LayoutParams(Ui.dp(context, 64), Ui.dp(context, 64)));
        mLoading = Ui.spinner(context);
        mLoading.setVisibility(GONE);
        playBox.addView(mLoading, Ui.frame(Ui.dp(context, 64), Ui.dp(context, 64), Gravity.CENTER));

        center.addView(previous);
        LinearLayout.LayoutParams sideLp = new LinearLayout.LayoutParams(Ui.dp(context, 48), Ui.dp(context, 48));
        sideLp.leftMargin = Ui.dp(context, 10);
        center.addView(back, sideLp);
        LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(Ui.dp(context, 64), Ui.dp(context, 64));
        playLp.leftMargin = Ui.dp(context, 18);
        playLp.rightMargin = Ui.dp(context, 18);
        center.addView(playBox, playLp);
        LinearLayout.LayoutParams forwardLp = new LinearLayout.LayoutParams(Ui.dp(context, 48), Ui.dp(context, 48));
        forwardLp.rightMargin = Ui.dp(context, 10);
        center.addView(forward, forwardLp);
        center.addView(next);
        addView(center, Ui.frame(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        // Bottom: time and seek bar
        LinearLayout bottom = new LinearLayout(context);
        bottom.setOrientation(LinearLayout.VERTICAL);
        mTime = Ui.text(context, "", 13, 0xFFFFFFFF, true);
        mTime.setShadowLayer(4, 0, 0, 0x99000000);
        mTime.setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 14), 0);
        bottom.addView(mTime, Ui.matchWrap());
        mSeekBar = new SeekBarView(context);
        mSeekBar.setListener(new SeekBarView.Listener() {
            @Override
            public void onScrubStart(long positionMs) {
                mScrubbing = true;
                showTime(positionMs);
            }

            @Override
            public void onScrubMove(long positionMs) {
                showTime(positionMs);
            }

            @Override
            public void onScrubStop(long positionMs, boolean canceled) {
                mScrubbing = false;
                if (!canceled) {
                    mCast.seekTo(positionMs);
                }
                update();
            }
        });
        bottom.addView(mSeekBar, Ui.matchWrap());
        addView(bottom, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    }

    private static ImageView button(Context context, int icon, int sizeDp, int description) {
        ImageView view = Ui.iconButton(context, icon, sizeDp, 0);
        view.setContentDescription(context.getString(description));
        view.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));
        return view;
    }

    /** Shown or hidden with the cast session; refreshes the time while shown. */
    void setRunning(boolean running) {
        mRunning = running;
        mHandler.removeCallbacks(mRefresh);
        if (running) {
            mHandler.post(mRefresh);
        }
    }

    void update() {
        Context context = getContext();
        mStatus.setText(CastSheet.statusText(context, mCast));

        String videoId = mCast.getTvVideoId();
        if (!TextUtils.equals(videoId, mPosterVideoId)) {
            mPosterVideoId = videoId;
            Video video = mCast.getTvVideo();
            String url = video != null && video.getCardImageUrl() != null ? video.getCardImageUrl() :
                    videoId != null ? "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg" : null;
            if (url != null) {
                Images.load(mPoster, url, true);
            } else {
                Images.clear(mPoster);
            }
        }

        boolean loading = mCast.getState() != CastManager.State.CONNECTED || mCast.isTvLoading();
        mLoading.setVisibility(loading ? VISIBLE : GONE);
        mPlayPause.setImageResource(mCast.isTvPlaying() ? R.drawable.stp_ic_pause : R.drawable.stp_ic_play);
        mPlayPause.setAlpha(loading ? 0.3f : 1f);

        if (!mScrubbing) {
            long duration = mCast.getTvDurationMs();
            long position = mCast.getTvPositionMs();
            mSeekBar.setProgress(position, 0, duration);
            mSeekBar.setVisibility(duration > 0 ? VISIBLE : INVISIBLE);
            showTime(position);
        }
    }

    private void showTime(long positionMs) {
        long duration = mCast.getTvDurationMs();
        mTime.setText(duration > 0 ? PlaybackFragment.formatTime(positionMs) + " / " + PlaybackFragment.formatTime(duration) : "");
    }

    private long seekStep() {
        return PlayerData.instance(getContext()).getSeekIncrementMs();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        mHandler.removeCallbacks(mRefresh);
    }
}
