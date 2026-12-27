package com.jk.smarttubephone.ui.base;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.exoplayer2.ui.AspectRatioFrameLayout;
import com.jk.smarttubephone.R;
import com.jk.smarttubephone.cast.CastManager;
import com.jk.smarttubephone.cast.CastSheet;
import com.jk.smarttubephone.cast.LoungeClient;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.playback.PlaybackActivity;
import com.jk.smarttubephone.ui.playback.PlaybackFragment;
import com.jk.smarttubephone.ui.widget.Images;
import com.jk.smarttubephone.ui.widget.MaxWidthFrame;
import com.jk.smarttubephone.ui.widget.ProgressLine;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;

/**
 * The minimised player: a card at the bottom of every screen while a video plays on in the
 * background. Shows the live video (the player lends us its output), title, play/pause and close.
 * Tap it to go back to the full player.
 * <p>
 * While casting, the card is the TV's: its video, play state and progress, and play/pause acts on
 * the TV. With no player open, tap opens the TV's video here (with the remote controls), long
 * press opens the cast menu and close stops casting.
 */
public class MiniPlayerBar extends FrameLayout {
    public interface OnShownListener {
        /**
         * Space the bar takes at the bottom of the screen (0 when hidden). {@code spansWidth}: the
         * card fills the width of the screen (phones held upright). Otherwise it's a compact card in
         * the corner (tablets, phones held sideways) and the screen can run on beside it.
         */
        void onShown(int space, boolean spansWidth);
    }

    private static final long REFRESH_MS = 500;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final LinearLayout mCard;
    private final AspectRatioFrameLayout mVideoFrame;
    private final TextureView mTexture;
    private final ImageView mThumb;
    private final TextView mTitle;
    private final TextView mAuthor;
    private final ImageView mPlayPause;
    private final ProgressLine mProgress;
    private final MaxWidthFrame mCapped;
    private OnShownListener mListener;
    private PlaybackFragment mAttachedTo;
    private String mShownKey;
    private boolean mShown;
    private boolean mPlaying;
    private boolean mRunning;
    private int mReportedSpace = -1;
    private boolean mReportedSpansWidth;

    private final Runnable mRefresh = new Runnable() {
        @Override
        public void run() {
            refresh();
            if (mRunning) {
                mHandler.postDelayed(this, REFRESH_MS);
            }
        }
    };

    public MiniPlayerBar(Context context) {
        super(context);
        setVisibility(GONE);
        setClipToPadding(false);
        setPadding(Ui.dp(context, 12), 0, Ui.dp(context, 12), Ui.dp(context, 12));

        mCard = new LinearLayout(context);
        mCard.setOrientation(LinearLayout.HORIZONTAL);
        mCard.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = Ui.round(Ui.CARD_HI, Ui.dp(context, 20));
        bg.setStroke(Math.max(1, Ui.dp(context, 1)), Ui.LINE);
        mCard.setBackground(bg);
        mCard.setElevation(Ui.dp(context, 10));
        mCard.setPadding(Ui.dp(context, 8), Ui.dp(context, 8), Ui.dp(context, 4), Ui.dp(context, 8));
        mCard.setForeground(Ui.ripple(Ui.dp(context, 20)));
        mCard.setClickable(true);
        mCard.setOnClickListener(v -> openPlayer());
        mCard.setOnLongClickListener(v -> openCastSheet());

        // Video
        FrameLayout videoBox = new FrameLayout(context);
        videoBox.setBackgroundColor(0xFF000000);
        Ui.roundClip(videoBox, Ui.dp(context, 12));

        mThumb = new ImageView(context);
        mThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        videoBox.addView(mThumb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mVideoFrame = new AspectRatioFrameLayout(context);
        mTexture = new TextureView(context);
        mVideoFrame.addView(mTexture, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        videoBox.addView(mVideoFrame, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));

        mCard.addView(videoBox, new LinearLayout.LayoutParams(Ui.dp(context, 112), Ui.dp(context, 63)));

        // Texts
        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(Ui.dp(context, 12), 0, Ui.dp(context, 4), 0);
        mTitle = Ui.lines(Ui.text(context, "", 14, Ui.TEXT, true), 2);
        mAuthor = Ui.lines(Ui.text(context, "", 12, Ui.SUB, false), 1);
        mAuthor.setPadding(0, Ui.dp(context, 2), 0, 0);
        texts.addView(mTitle, Ui.matchWrap());
        texts.addView(mAuthor, Ui.matchWrap());
        mCard.addView(texts, Ui.weight());

        // Buttons
        mPlayPause = Ui.iconButton(context, R.drawable.stp_ic_pause, 44, 0);
        mPlayPause.setContentDescription(context.getString(R.string.stp_cd_play_pause));
        mPlayPause.setOnClickListener(v -> togglePlayback());
        mCard.addView(mPlayPause, new LinearLayout.LayoutParams(Ui.dp(context, 44), Ui.dp(context, 44)));

        ImageView close = Ui.iconButton(context, R.drawable.stp_ic_close, 44, 0);
        close.setContentDescription(context.getString(R.string.stp_cd_close));
        close.setOnClickListener(v -> closePlayer());
        mCard.addView(close, new LinearLayout.LayoutParams(Ui.dp(context, 44), Ui.dp(context, 44)));

        FrameLayout cardFrame = new FrameLayout(context);
        cardFrame.setClipToPadding(false);
        cardFrame.addView(mCard, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Thin progress line along the bottom edge of the card
        mProgress = new ProgressLine(context);
        FrameLayout.LayoutParams progressLp = Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 2), Gravity.BOTTOM);
        progressLp.leftMargin = Ui.dp(context, 20);
        progressLp.rightMargin = Ui.dp(context, 20);
        progressLp.bottomMargin = Ui.dp(context, 1);
        mProgress.setElevation(Ui.dp(context, 11));
        cardFrame.addView(mProgress, progressLp);

        // Tablets: a compact card in the corner instead of a bar across the screen
        mCapped = new MaxWidthFrame(context, Ui.dp(context, 480));
        mCapped.setClipToPadding(false);
        mCapped.setClipChildren(false);
        mCapped.addView(cardFrame, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(mCapped, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END));

        addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> reportSpace());
    }

    public void setOnShownListener(OnShownListener listener) {
        mListener = listener;
    }

    /** Host screen resumed. */
    public void start() {
        mRunning = true;
        mHandler.removeCallbacks(mRefresh);
        mHandler.post(mRefresh);
    }

    /** Host screen paused: hand the video back. */
    public void stop() {
        mRunning = false;
        mHandler.removeCallbacks(mRefresh);
        detach();
    }

    /** The user left the app from a screen with the mini player showing. */
    public void onAppLeft() {
        PlaybackFragment player = findMinimizedPlayer();
        if (player != null && PlayerData.instance(getContext()).getBackgroundMode() == PlayerData.BACKGROUND_MODE_DEFAULT) {
            // No background playback: pause, like leaving the full player does
            player.setPlayWhenReady(false);
        }
    }

    private void refresh() {
        PlaybackFragment player = findMinimizedPlayer();
        CastManager cast = CastManager.instance(getContext());
        boolean casting = cast.isActive();

        if (player == null && !casting) {
            setShown(false);
            detach();
            return;
        }

        if (player != null && !casting) {
            if (mAttachedTo != player) {
                detach();
                player.attachMiniSurface(mTexture);
                mAttachedTo = player;
            }
            mVideoFrame.setVisibility(VISIBLE);
            float aspect = player.getVideoAspect();
            mVideoFrame.setAspectRatio(aspect > 0 ? aspect : 16f / 9f);
        } else {
            detach(); // the TV plays it: show the picture instead
            mVideoFrame.setVisibility(INVISIBLE);
        }

        Video video = player != null ? player.getVideo() : null;

        if (casting) {
            String name = cast.getScreenName() != null ? cast.getScreenName() : "TV";
            String tvVideoId = cast.getTvVideoId();
            Video shown = cast.getTvVideo();
            if (shown == null && video != null && tvVideoId != null && tvVideoId.equals(video.videoId)) {
                shown = video;
            }
            String key = "cast:" + name + ":" + tvVideoId + ":" + (shown != null);
            if (!TextUtils.equals(mShownKey, key)) {
                mShownKey = key;
                mTitle.setText(shown != null ? title(shown) : getContext().getString(R.string.stp_cast_tv_video, name));
                mAuthor.setText(getContext().getString(R.string.stp_cast_on_tv, name));
                mAuthor.setVisibility(VISIBLE);
                String thumb = shown != null && shown.getCardImageUrl() != null ? shown.getCardImageUrl() :
                        tvVideoId != null ? "https://i.ytimg.com/vi/" + tvVideoId + "/mqdefault.jpg" : null;
                if (thumb != null) {
                    Images.load(mThumb, thumb, false);
                } else {
                    Images.clear(mThumb);
                }
            }
        } else if (video != null && !TextUtils.equals(mShownKey, video.videoId)) {
            mShownKey = video.videoId;
            mTitle.setText(title(video));
            CharSequence author = video.getAuthor();
            mAuthor.setText(author);
            mAuthor.setVisibility(TextUtils.isEmpty(author) ? GONE : VISIBLE);
            Images.load(mThumb, video.getCardImageUrl(), false);
        }

        boolean playing = casting ? cast.isTvPlaying() : player.getPlayWhenReady();
        if (playing != mPlaying || !mShown) {
            mPlaying = playing;
            mPlayPause.setImageResource(playing ? R.drawable.stp_ic_pause : R.drawable.stp_ic_play);
        }

        if (casting) {
            long duration = cast.getTvDurationMs();
            mProgress.setPercent(duration > 0 ? cast.getTvPositionMs() * 100f / duration : 0);
        } else {
            long duration = player.getDurationMs();
            mProgress.setPercent(duration > 0 && video != null && !video.isLive ? player.getPositionMs() * 100f / duration : 0);
        }

        setShown(true);
    }

    private static CharSequence title(Video video) {
        return video.getTitleFull() != null ? video.getTitleFull() : video.getTitle();
    }

    /** The player that's hidden but still playing (minimised), if any. */
    private PlaybackFragment findMinimizedPlayer() {
        Context context = getContext();
        PlaybackView view = PlaybackPresenter.instance(context).getView();

        if (!(view instanceof PlaybackFragment)) {
            return null;
        }

        PlaybackFragment player = (PlaybackFragment) view;
        Activity activity = player.getActivity();

        if (activity == null || activity.isFinishing() || !player.isEngineInitialized() || !player.isEngineBlocked() ||
                player.getVideo() == null || player.isInPIPMode() || player.isResumed()) {
            return null;
        }

        return player;
    }

    private void setShown(boolean shown) {
        if (mShown == shown) {
            return;
        }

        mShown = shown;

        if (shown) {
            setVisibility(VISIBLE);
            setAlpha(0f);
            setTranslationY(Ui.dp(getContext(), 24));
            animate().alpha(1f).translationY(0).setDuration(180).withEndAction(null).start();
        } else {
            mShownKey = null;
            setVisibility(GONE);
        }

        reportSpace();
    }

    private void reportSpace() {
        int space = mShown ? getHeight() : 0;
        if (mShown && space == 0) {
            return; // not laid out yet
        }
        // The card is capped in width: narrower than the room it has means it sits in the corner
        boolean spansWidth = mCapped.getWidth() >= getWidth() - getPaddingLeft() - getPaddingRight();
        if ((space != mReportedSpace || spansWidth != mReportedSpansWidth) && mListener != null) {
            mReportedSpace = space;
            mReportedSpansWidth = spansWidth;
            mListener.onShown(space, spansWidth);
        }
    }

    private void detach() {
        if (mAttachedTo != null) {
            mAttachedTo.detachMiniSurface(mTexture);
            mAttachedTo = null;
        }
    }

    private void openPlayer() {
        CastManager cast = CastManager.instance(getContext());
        if (findMinimizedPlayer() == null && cast.isActive()) {
            // Casting with no player open: open the TV's video here, with the remote controls
            Video video = cast.getTvVideo();
            String videoId = cast.getTvVideoId();
            if (video != null) {
                PlaybackPresenter.instance(getContext()).openVideo(video);
            } else if (videoId != null) {
                PlaybackPresenter.instance(getContext()).openVideo(videoId);
            } else {
                openCastSheet();
            }
            return;
        }
        ViewManager.instance(getContext()).startView(PlaybackView.class);
    }

    private boolean openCastSheet() {
        final CastManager cast = CastManager.instance(getContext());
        if (!cast.isActive() || !(getContext() instanceof Activity)) {
            return false;
        }
        CastSheet.show((Activity) getContext(), new CastSheet.Host() {
            @Override
            public void onCastTo(LoungeClient.Screen screen) {
                // Move the TV's video to the other TV
                Video video = cast.getTvVideo();
                String videoId = cast.getTvVideoId();
                if (video == null && videoId != null) {
                    video = Video.from(videoId);
                }
                cast.start(screen, video, cast.getTvPositionMs());
            }

            @Override
            public void onStopCasting() {
                cast.stop(true);
            }
        });
        return true;
    }

    private void togglePlayback() {
        CastManager cast = CastManager.instance(getContext());
        if (cast.isActive()) {
            cast.togglePlayback();
            refresh();
            return;
        }
        PlaybackFragment player = findMinimizedPlayer();
        if (player != null) {
            player.togglePlayback();
            refresh();
        }
    }

    /** Closes the minimised player; with none (casting only), stops casting. */
    private void closePlayer() {
        PlaybackFragment player = findMinimizedPlayer();
        detach();
        if (player != null && player.getActivity() instanceof PlaybackActivity) {
            setShown(false);
            ((PlaybackActivity) player.getActivity()).closeQuietly();
            return;
        }
        CastManager cast = CastManager.instance(getContext());
        if (cast.isActive()) {
            cast.stop(true);
        }
        setShown(false);
    }
}
