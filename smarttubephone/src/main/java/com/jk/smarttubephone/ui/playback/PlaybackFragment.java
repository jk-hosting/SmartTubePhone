package com.jk.smarttubephone.ui.playback;

import android.app.Activity;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.OrientationEventListener;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.ControlDispatcher;
import com.google.android.exoplayer2.DefaultControlDispatcher;
import com.google.android.exoplayer2.DefaultRenderersFactory;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.google.android.exoplayer2.ext.mediasession.MediaSessionConnector;
import com.google.android.exoplayer2.trackselection.AdaptiveTrackSelection;
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector;
import com.google.android.exoplayer2.ui.AspectRatioFrameLayout;
import com.google.android.exoplayer2.ui.SubtitleView;
import com.google.android.exoplayer2.util.Util;
import com.google.android.exoplayer2.video.VideoListener;
import com.jk.smarttubephone.R;
import com.jk.smarttubephone.cast.CastManager;
import com.jk.smarttubephone.cast.CastSheet;
import com.jk.smarttubephone.cast.LoungeClient;
import com.jk.smarttubephone.service.PlaybackService;
import com.jk.smarttubephone.ui.base.PhoneActivity;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.dialog.PhoneSettings;
import com.jk.smarttubephone.ui.widget.ChatListView;
import com.jk.smarttubephone.ui.widget.Images;
import com.jk.smarttubephone.ui.widget.RowsView;
import com.jk.smarttubephone.ui.widget.VideoAdapter;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerUI;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.ChatReceiver;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ExoPlayerController;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.DebugInfoManager;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.ExoPlayerInitializer;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.SubtitleManager;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.renderer.CustomOverridesRenderersFactory;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.versions.selector.RestoreTrackSelector;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The phone player. Owns the ExoPlayer instance (built by the shared initializer), forwards
 * engine calls to the shared ExoPlayerController and renders the player UI the controllers drive:
 * touch controls, gestures, the info/suggestions panel and fullscreen/PiP layouts.
 */
public class PlaybackFragment extends Fragment implements PlaybackView, PhoneActivity.OnFinishListener {
    private static final String TAG = PlaybackFragment.class.getSimpleName();
    private static final int PROGRESS_INTERVAL_MS = 250;
    private static final String SELECTED_VIDEO_ID = "SelectedVideoId";

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Map<Integer, Integer> mButtonStates = new HashMap<>();
    private PlaybackPresenter mPresenter;
    private ExoPlayerController mExoPlayerController;
    private ExoPlayerInitializer mPlayerInitializer;
    private SimpleExoPlayer mPlayer;
    private MediaSessionCompat mMediaSession;
    private MediaSessionConnector mMediaSessionConnector;
    private SubtitleManager mSubtitleManager;
    private DebugInfoManager mDebugInfoManager;
    private StoryboardManager mStoryboard;
    private boolean mIsEngineBlocked;
    private boolean mUsingMiniSurface;
    private boolean mAwaitingFrame;
    private String mSelectedVideoId;
    private Boolean mIsControlsShownPreviously;

    // Views
    private FrameLayout mRoot;
    private FrameLayout mColumn;
    private android.widget.ScrollView mInfoScroll;
    private FrameLayout mPlayerBox;
    private FrameLayout mPanelHolder;
    private FrameLayout mSheet;
    private AspectRatioFrameLayout mSurfaceRoot;
    private View mSurfaceView;
    private ImageView mPoster;
    private SubtitleView mSubtitles;
    private ChatListView mChatOverlay;
    private FrameLayout mDebugBox;
    private View mGestureLayer;
    private PlayerOverlay mOverlay;
    private SwipeLevels mLevels;
    private CastPanel mCastPanel;
    private CastManager mCast;
    private String mShownVideoId;
    private String mSyncedTvVideoId;
    private final CastManager.Listener mCastListener = this::onCastChanged;
    private ProgressBar mSpinner;
    private LinearLayout mSeekPreview;
    private ImageView mSeekPreviewImage;
    private TextView mSeekPreviewText;
    private TextView mSeekLeft;
    private TextView mSeekRight;
    private RowsView mPanel;
    private InfoHeader mInfo;

    // State
    private float mVideoAspect = 16f / 9f;
    private float mAspectOverride;
    private float mPixelRatio = 1f;
    private boolean mPortraitFullscreen;
    private boolean mManualFullscreen; // tablets
    private boolean mSheetShown;
    private boolean mIsInPip;
    private boolean mControlsVisible;
    private String mSeekPreviewTitle;
    private ChatReceiver mChatReceiver;
    private OrientationEventListener mOrientationListener;
    private final Runnable mProgressTask = this::updateProgress;
    private final Runnable mHideSeekIndicator = () -> {
        if (mSeekLeft != null) {
            mSeekLeft.setVisibility(View.GONE);
            mSeekRight.setVisibility(View.GONE);
        }
    };

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null);

        mSelectedVideoId = savedInstanceState != null ? savedInstanceState.getString(SELECTED_VIDEO_ID) : null;

        if (getContext() == null) {
            throw new IllegalStateException("Can't create PlaybackFragment: the context is null");
        }

        mPlayerInitializer = new ExoPlayerInitializer(getContext());
        mPresenter = PlaybackPresenter.instance(getContext());
        mPresenter.setView(this);
        mExoPlayerController = new ExoPlayerController(getContext(), mPresenter);
        mStoryboard = new StoryboardManager(getContext());
        mPixelRatio = PlayerTweaksData.instance(getContext()).getPixelRatio();
        mCast = CastManager.instance(getContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context context = inflater.getContext();

        mRoot = new FrameLayout(context);
        mRoot.setBackgroundColor(0xFF000000);

        // Positions are set by applyLayout(): video on top (phone, tablet portrait), video + info on the
        // left and suggestions on the right (wide tablet), or video only (fullscreen). The video box is
        // never re-parented, so its surface survives layout changes.
        mColumn = new FrameLayout(context);
        mColumn.setBackgroundColor(Ui.BG);
        mRoot.addView(mColumn, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        createPlayerBox(context);
        mColumn.addView(mPlayerBox, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));

        mInfoScroll = new android.widget.ScrollView(context);
        mInfoScroll.setVisibility(View.GONE);
        mInfoScroll.setClipToPadding(false);
        mInfoScroll.setPadding(0, 0, 0, Ui.dp(context, 24));
        mColumn.addView(mInfoScroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.TOP | Gravity.START));

        mPanelHolder = new FrameLayout(context);
        mColumn.addView(mPanelHolder, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.TOP | Gravity.START));

        mInfo = new InfoHeader(context);
        setupInfoActions();

        mPanel = new RowsView(context, new RowsView.Listener() {
            @Override
            public void onScrollEnd(Video lastItem) {
                mPresenter.onScrollEnd(lastItem);
            }

            @Override
            public void onVideoClicked(Video video) {
                mPresenter.onSuggestionItemClicked(video);
            }

            @Override
            public void onVideoLongClicked(Video video) {
                mPresenter.onSuggestionItemLongClicked(video);
            }
        });
        mPanel.setHeader(mInfo);
        mPanelHolder.addView(mPanel, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Suggestions sheet for fullscreen
        mSheet = new FrameLayout(context);
        mSheet.setBackgroundColor(0xF20E1116);
        mSheet.setVisibility(View.GONE);
        mSheet.setClickable(true);
        FrameLayout.LayoutParams sheetLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        mRoot.addView(mSheet, sheetLp);
        ImageView closeSheet = Ui.iconButton(context, R.drawable.stp_ic_down, 48, Ui.CARD);
        closeSheet.setContentDescription(context.getString(R.string.stp_cd_close));
        closeSheet.setOnClickListener(v -> showSheet(false));
        FrameLayout.LayoutParams closeLp = Ui.frame(Ui.dp(context, 48), Ui.dp(context, 48), Gravity.TOP | Gravity.END);
        closeLp.setMargins(0, Ui.dp(context, 12), Ui.dp(context, 16), 0);
        mSheet.addView(closeSheet, closeLp);

        applyLayout();

        return mRoot;
    }

    private void createPlayerBox(Context context) {
        mPlayerBox = new FrameLayout(context);
        mPlayerBox.setBackgroundColor(0xFF000000);

        mSurfaceRoot = new AspectRatioFrameLayout(context);
        mPlayerBox.addView(mSurfaceRoot, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
        mSurfaceView = createSurfaceView(context, useTextureView(context));
        mSurfaceRoot.addView(mSurfaceView, 0, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));

        mPoster = new ImageView(context);
        mPoster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mPoster.setVisibility(View.GONE);
        mPlayerBox.addView(mPoster, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mSubtitles = new SubtitleView(context);
        mPlayerBox.addView(mSubtitles, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mChatOverlay = new ChatListView(context, true);
        mChatOverlay.setVisibility(View.GONE);
        mPlayerBox.addView(mChatOverlay, Ui.frame(Ui.dp(context, 300), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END));

        mDebugBox = new FrameLayout(context);
        mDebugBox.setVisibility(View.GONE);
        mPlayerBox.addView(mDebugBox, Ui.frame(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));

        mGestureLayer = new View(context);
        mPlayerBox.addView(mGestureLayer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setupGestures(context);

        mSeekLeft = seekIndicator(context, Gravity.START | Gravity.CENTER_VERTICAL);
        mSeekRight = seekIndicator(context, Gravity.END | Gravity.CENTER_VERTICAL);

        mOverlay = new PlayerOverlay(context);
        mOverlay.setVisibility(View.GONE);
        mPlayerBox.addView(mOverlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setupOverlayActions();

        mLevels = new SwipeLevels(mPlayerBox);

        mSpinner = Ui.spinner(context);
        mSpinner.setVisibility(View.GONE);
        mPlayerBox.addView(mSpinner, Ui.frame(Ui.dp(context, 48), Ui.dp(context, 48), Gravity.CENTER));

        mSeekPreview = new LinearLayout(context);
        mSeekPreview.setOrientation(LinearLayout.VERTICAL);
        mSeekPreview.setGravity(Gravity.CENTER_HORIZONTAL);
        mSeekPreview.setBackground(Ui.round(0xCC0E1116, Ui.dp(context, 12)));
        mSeekPreview.setPadding(Ui.dp(context, 4), Ui.dp(context, 4), Ui.dp(context, 4), Ui.dp(context, 6));
        mSeekPreviewImage = new ImageView(context);
        mSeekPreviewImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Ui.roundClip(mSeekPreviewImage, Ui.dp(context, 9));
        mSeekPreview.addView(mSeekPreviewImage, new LinearLayout.LayoutParams(Ui.dp(context, 160), Ui.dp(context, 90)));
        mSeekPreviewText = Ui.lines(Ui.text(context, "", 13, 0xFFFFFFFF, true), 2);
        mSeekPreviewText.setGravity(Gravity.CENTER_HORIZONTAL);
        mSeekPreviewText.setMaxWidth(Ui.dp(context, 200));
        mSeekPreviewText.setPadding(Ui.dp(context, 4), Ui.dp(context, 4), Ui.dp(context, 4), 0);
        mSeekPreview.addView(mSeekPreviewText, Ui.wrap());
        mSeekPreview.setVisibility(View.GONE);
        mPlayerBox.addView(mSeekPreview, Ui.frame(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START));

        // Playing on a TV: remote controls in place of the video
        mCastPanel = new CastPanel(context, new CastPanel.Callbacks() {
            @Override
            public void onMinimize() {
                onMinimizeClicked();
            }

            @Override
            public void onCastButton() {
                showCastSheet();
            }
        });
        mCastPanel.setVisibility(View.GONE);
        mPlayerBox.addView(mCastPanel, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private TextView seekIndicator(Context context, int gravity) {
        TextView view = Ui.text(context, "", 15, 0xFFFFFFFF, true);
        view.setGravity(Gravity.CENTER);
        view.setBackground(Ui.circle(0x66000000));
        view.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = Ui.frame(Ui.dp(context, 96), Ui.dp(context, 96), gravity);
        lp.leftMargin = Ui.dp(context, 32);
        lp.rightMargin = Ui.dp(context, 32);
        mPlayerBox.addView(view, lp);
        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mPresenter.onViewInitialized();

        if (mSelectedVideoId != null) {
            mPresenter.openVideo(mSelectedVideoId);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Restore the video if the activity gets recreated
        outState.putString(SELECTED_VIDEO_ID, getVideo() != null ? getVideo().videoId : null);
    }

    // NOTE: depending on the SDK, Start/Stop may be delayed or skipped (PIP/dialogs)

    @Override
    public void onStart() {
        super.onStart();

        showControlsInt(false);

        if (Util.SDK_INT > 23) {
            initializePlayer();
        }

        takeBackSurface();

        mCast.addListener(mCastListener);
        onCastChanged();
    }

    @Override
    public void onStop() {
        super.onStop();

        mCast.removeListener(mCastListener);
        if (mCastPanel != null) {
            mCastPanel.setRunning(false);
        }

        if (Util.SDK_INT > 23) {
            maybeReleasePlayer();
        }

        if (mPlayer != null && isEngineBlocked()) {
            updateNotification(false); // playing on in the background (the service is already running)
        } else if (isCurrentView()) {
            PlaybackService.hide();
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (Util.SDK_INT <= 23 || mPlayer == null) {
            initializePlayer();
        }

        // NOTE: don't move this anywhere else, multiple components rely on it
        mPresenter.onViewResumed();

        showHideWidgets(true);
        blockEngine(false);
        takeBackSurface();
        applyLayout();
        startProgressUpdates();
    }

    /** The mini player shows the video while this screen is hidden. */
    public void attachMiniSurface(TextureView view) {
        if (mPlayer != null && view != null) {
            mUsingMiniSurface = true;
            mPlayer.setVideoTextureView(view);
            watchFirstFrame();
        }
    }

    public void detachMiniSurface(TextureView view) {
        if (mPlayer != null && view != null) {
            mPlayer.clearVideoTextureView(view);
        }
    }

    /** Back on this screen: the video goes to its own view again. */
    private void takeBackSurface() {
        if (mUsingMiniSurface && mPlayer != null) {
            mUsingMiniSurface = false;
            attachSurface();
            watchFirstFrame();
        }
    }

    /**
     * After the video moves to another view, a frame should show up shortly. Some decoders restart
     * instead of switching and then wait for the next keyframe (frozen picture): nudge them with a
     * seek to the current position.
     */
    private void watchFirstFrame() {
        mAwaitingFrame = true;
        mHandler.removeCallbacks(mFrameCheck);
        mHandler.postDelayed(mFrameCheck, 1_500);
    }

    private final Runnable mFrameCheck = () -> {
        if (mAwaitingFrame && mPlayer != null && mPlayer.getVideoFormat() != null &&
                mPlayer.getPlayWhenReady() && mPlayer.getPlaybackState() == Player.STATE_READY) {
            Log.d(TAG, "No frame after a surface change: refreshing the decoder");
            mPlayer.seekTo(mPlayer.getCurrentPosition());
        }
        mAwaitingFrame = false;
    };

    @Override
    public void onPause() {
        super.onPause();

        mPresenter.onViewPaused();

        if (Util.SDK_INT <= 23) {
            maybeReleasePlayer();
        }

        showHideWidgets(false);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        Log.d(TAG, "Destroying PlaybackFragment...");

        mHandler.removeCallbacksAndMessages(null);
        stopOrientationListener();
        boolean current = isCurrentView();
        releasePlayer();
        if (current) {
            PlaybackService.hide();
        }
        mStoryboard.release();

        if (mPresenter.getView() == this) {
            mPresenter.onViewDestroyed();
        }
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyLayout();
    }

    // Called by the activity

    public void onDispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            mPresenter.onKeyDown(-1); // reset the UI auto hide timer
        }
    }

    @Override
    public void onFinish() {
        if (Util.SDK_INT > 23) {
            maybeReleasePlayer();
        }

        PlaybackService.hide();
        mPresenter.onFinish();
    }

    public void onPIPChanged(boolean isInPIP) {
        mIsInPip = isInPIP;
        if (isInPIP) {
            showControlsInt(false);
            showSheet(false);
        }
        applyLayout();
    }

    /** Back inside the player: close the sheet or leave fullscreen before leaving the player. */
    public boolean onBackPressed() {
        if (mSheetShown) {
            showSheet(false);
            return true;
        }
        if (mPortraitFullscreen) {
            mPortraitFullscreen = false;
            applyLayout();
            return true;
        }
        if (!mIsInPip && (isLargeScreen() ? mManualFullscreen : isLandscape())) {
            exitFullscreen();
            return true;
        }
        return false;
    }

    public float getVideoAspect() {
        return mVideoAspect;
    }

    // Engine lifecycle (ported from the TV fragment)

    @Override
    public void restartEngine() {
        if (isDetached() || getContext() == null) {
            Log.e(TAG, "Can't restart engine. Seems that player activity is being destroyed.");
            return;
        }

        releasePlayer();
        initializePlayer();
    }

    @Override
    public void reloadPlayback() {
        if (mPlayer != null) {
            mPresenter.onEngineReleased();
            mPresenter.onEngineInitialized();
        }
    }

    /** Releases the engine unless it's kept for background playback. */
    public void maybeReleasePlayer() {
        if (isEngineBlocked()) {
            Log.d(TAG, "releasePlayer: Playback activity is blocked. Exiting...");
            return;
        }

        releasePlayer();
    }

    private void releasePlayer() {
        if (mPlayer != null) {
            Log.d(TAG, "releasePlayer: Start releasing player engine...");
            if (isCurrentView()) {
                mPresenter.onEngineReleased(); // not when an older copy of the player goes away
            }
            destroyPlayerObjects();
        }
    }

    /** False for a player screen that's no longer the one the presenter drives. */
    private boolean isCurrentView() {
        return mPresenter.getView() == null || mPresenter.getView() == this;
    }

    private void initializePlayer() {
        if (mPlayer != null || getContext() == null) {
            return;
        }

        createPlayerObjects();

        mPresenter.setView(this);
        mPresenter.onEngineInitialized();
    }

    private void createPlayerObjects() {
        DefaultTrackSelector trackSelector = new RestoreTrackSelector(new AdaptiveTrackSelection.Factory());
        mExoPlayerController.setTrackSelector(trackSelector);

        DefaultRenderersFactory renderersFactory = new CustomOverridesRenderersFactory(getContext());
        mPlayer = mPlayerInitializer.createPlayer(getContext(), renderersFactory, trackSelector);

        mExoPlayerController.setPlayer(mPlayer);
        mExoPlayerController.setPlayerView(new com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.PlayerView() {
            @Override
            public void setQualityInfo(String info) {
                // Quality label is shown in the quality dialog
            }

            @Override
            public void setVideo(Video video) {
                // NOP
            }
        });

        attachSurface();
        mPlayer.addVideoListener(mVideoListener);
        mPlayer.addListener(mPlayerListener);

        createMediaSession();
    }

    private void destroyPlayerObjects() {
        if (mMediaSessionConnector != null) {
            mMediaSessionConnector.setPlayer(null);
            mMediaSessionConnector.setControlDispatcher(null);
            mMediaSessionConnector.setMediaMetadataProvider(null);
            mMediaSessionConnector.setQueueNavigator(null);
            mMediaSessionConnector = null;
        }
        if (mMediaSession != null) {
            mMediaSession.setActive(false);
            mMediaSession.release();
            mMediaSession = null;
        }
        if (mDebugInfoManager != null) {
            mDebugInfoManager.show(false);
            mDebugInfoManager = null;
        }
        if (mPlayer != null) {
            mPlayer.removeVideoListener(mVideoListener);
            mPlayer.removeListener(mPlayerListener);
            if (mSubtitleManager != null && mPlayer.getTextComponent() != null) {
                mPlayer.getTextComponent().removeTextOutput(mSubtitleManager);
            }
        }
        mPlayerInitializer.release();
        mExoPlayerController.release(); // releases the player too
        mPlayer = null;
        mSubtitleManager = null;
    }

    private void attachSurface() {
        if (mPlayer == null || mSurfaceView == null) {
            return;
        }
        if (mSurfaceView instanceof TextureView) {
            mPlayer.setVideoTextureView((TextureView) mSurfaceView);
        } else {
            mPlayer.setVideoSurfaceView((SurfaceView) mSurfaceView);
        }
    }

    private boolean useTextureView(Context context) {
        return PlayerTweaksData.instance(context).isTextureViewEnabled() || PlayerData.instance(context).getRotationAngle() != 0;
    }

    private View createSurfaceView(Context context, boolean texture) {
        return texture ? new TextureView(context) : new SurfaceView(context);
    }

    /** Rotation and mirroring need a TextureView; switch to one on demand. */
    private boolean ensureTextureView() {
        if (mSurfaceView instanceof TextureView || getContext() == null) {
            return false;
        }
        mSurfaceRoot.removeView(mSurfaceView);
        mSurfaceView = createSurfaceView(getContext(), true);
        mSurfaceRoot.addView(mSurfaceView, 0, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
        restartEngine();
        return true;
    }

    private void createMediaSession() {
        if (getContext() == null) {
            return;
        }

        boolean disableNotifications = PlayerTweaksData.instance(getContext()).isPlaybackNotificationsDisabled();
        mMediaSession = new MediaSessionCompat(getContext().getApplicationContext(), getContext().getPackageName());
        mMediaSession.setActive(!disableNotifications);
        mMediaSessionConnector = new MediaSessionConnector(mMediaSession);

        try {
            mMediaSessionConnector.setPlayer(mPlayer);
        } catch (NoSuchMethodError e) {
            return;
        }

        mMediaSessionConnector.setMediaMetadataProvider(player -> {
            Video video = getVideo();
            if (video == null) {
                return null;
            }

            MediaMetadataCompat.Builder builder = new MediaMetadataCompat.Builder();
            builder.putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, video.videoId);
            builder.putString(MediaMetadataCompat.METADATA_KEY_TITLE, video.getTitleFull());
            builder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, video.getTitleFull());
            builder.putString(MediaMetadataCompat.METADATA_KEY_ARTIST, video.getAuthor());
            builder.putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, Helpers.toString(video.getSecondTitleFull()));
            builder.putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI, video.getCardImageUrl());
            builder.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, getDurationMs());
            Bitmap art = PlaybackService.getArt();
            if (art != null) {
                builder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, art);
            }
            return builder.build();
        });

        mMediaSessionConnector.setQueueNavigator(new MediaSessionConnector.QueueNavigator() {
            @Override
            public long getSupportedQueueNavigatorActions(Player player) {
                return PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS | PlaybackStateCompat.ACTION_SKIP_TO_NEXT;
            }

            @Override
            public void onTimelineChanged(Player player) {
            }

            @Override
            public void onCurrentWindowIndexChanged(Player player) {
            }

            @Override
            public long getActiveQueueItemId(@Nullable Player player) {
                return 0;
            }

            @Override
            public void onSkipToPrevious(Player player, ControlDispatcher controlDispatcher) {
                mPresenter.onPreviousClicked();
            }

            @Override
            public void onSkipToQueueItem(Player player, ControlDispatcher controlDispatcher, long id) {
            }

            @Override
            public void onSkipToNext(Player player, ControlDispatcher controlDispatcher) {
                mPresenter.onNextClicked();
            }

            @Override
            public boolean onCommand(Player player, ControlDispatcher controlDispatcher, String command, Bundle extras, android.os.ResultReceiver cb) {
                return false;
            }
        });

        mMediaSessionConnector.setControlDispatcher(new DefaultControlDispatcher() {
            @Override
            public boolean dispatchSetPlayWhenReady(Player player, boolean playWhenReady) {
                if (isCasting()) {
                    mCast.togglePlayback(); // the phone's player stays paused, so toggle the TV
                    return true;
                }
                return super.dispatchSetPlayWhenReady(player, playWhenReady);
            }

            @Override
            public boolean dispatchSeekTo(Player player, int windowIndex, long positionMs) {
                if (isCasting()) {
                    mCast.seekTo(positionMs);
                    return true;
                }
                return super.dispatchSeekTo(player, windowIndex, positionMs);
            }
        });
    }

    private final VideoListener mVideoListener = new VideoListener() {
        @Override
        public void onVideoSizeChanged(int width, int height, int unappliedRotationDegrees, float pixelWidthHeightRatio) {
            if (width <= 0 || height <= 0) {
                return;
            }
            float aspect = width * pixelWidthHeightRatio / height;
            if (unappliedRotationDegrees == 90 || unappliedRotationDegrees == 270) {
                aspect = 1 / aspect;
            }
            mVideoAspect = aspect;
            mSurfaceRoot.setAspectRatio(calculateAspectRatio());
            applyLayout();
        }

        @Override
        public void onRenderedFirstFrame() {
            mAwaitingFrame = false;
            mPoster.setVisibility(View.GONE);
        }
    };

    private final Player.EventListener mPlayerListener = new Player.EventListener() {
        @Override
        public void onPlayerStateChanged(boolean playWhenReady, int playbackState) {
            if (playWhenReady && isCasting()) {
                // Something started the phone's player (a new video loading...): the TV plays it
                mHandler.post(() -> {
                    if (mPlayer != null && isCasting()) {
                        mPlayer.setPlayWhenReady(false);
                    }
                });
            }
            boolean playing = playWhenReady && playbackState == Player.STATE_READY;
            mOverlay.setPlaying(playWhenReady && playbackState != Player.STATE_ENDED);
            boolean buffering = playbackState == Player.STATE_BUFFERING && playWhenReady;
            showSpinner(buffering);
            updateNotification(isResumed() && playing);
            keepScreenOn(playWhenReady && (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING));
            if (isResumed()) {
                startProgressUpdates();
            }
        }
    };

    // UI events

    @Override
    public void setVideo(Video video) {
        mExoPlayerController.setVideo(video);

        if (video == null || mOverlay == null) {
            return;
        }

        // Casting: a video opened here (a suggestion, the next one...) plays on the TV
        String previousId = mShownVideoId;
        mShownVideoId = video.videoId;
        if (isCasting() && video.videoId != null && !video.videoId.equals(previousId) &&
                !video.videoId.equals(mCast.getTvVideoId())) {
            mCast.castVideo(video, 0);
        }

        String title = video.getTitleFull() != null ? video.getTitleFull() : "…";
        mOverlay.title.setText(title);
        mInfo.title.setText(title);
        mInfo.subtitle.setText(createSubtitle(video));
        mInfo.setChannel(video.getAuthor(), video.subscriberCount);
        mInfo.setLikeText(video.likeCount);
        mInfo.setDislikeText(video.dislikeCount);
        mOverlay.liveBadge.setVisibility(video.isLive ? View.VISIBLE : View.GONE);
        loadNotificationArt(video);
        updateNotification(isResumed() && isPlaying());
    }

    private CharSequence createSubtitle(Video video) {
        CharSequence result = video.getSecondTitleFull();
        if (result == null) {
            return null;
        }
        if (video.isLive && getContext() != null) {
            result = TextUtils.concat(result, "  " + Video.TERTIARY_TEXT_DELIM + "  ", getString(R.string.badge_live));
        }
        return result;
    }

    @Override
    public Video getVideo() {
        return mExoPlayerController != null ? mExoPlayerController.getVideo() : null;
    }

    @Override
    public void finish() {
        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    @Override
    public void finishReally() {
        if (getActivity() instanceof PlaybackActivity) {
            ((PlaybackActivity) getActivity()).finishReally();
        }
    }

    @Override
    public void showBackground(String url) {
        if (mPoster == null) {
            return;
        }
        if (url == null) {
            mPoster.setVisibility(View.GONE);
            return;
        }
        mPoster.setVisibility(View.VISIBLE);
        Images.load(mPoster, url, true);
    }

    @Override
    public void showBackgroundColor(int colorResId) {
        if (mPoster != null) {
            Images.clear(mPoster);
            mPoster.setImageDrawable(null);
            mPoster.setVisibility(View.GONE);
        }
    }

    @Override
    public void resetPlayerState() {
        mExoPlayerController.resetPlayerState();
        showBackgroundColor(0);
        setChatReceiver(null);
        setSeekBarSegments(null);
        setSeekPreviewTitle(null);
    }

    @Override
    public boolean isEmbed() {
        return false;
    }

    @Override
    public boolean isEmbedMuted() {
        return false;
    }

    @Override
    public void setTitle(String title) {
        if (mOverlay != null) {
            mOverlay.title.setText(title);
            mInfo.title.setText(title);
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        if (mSpinner == null) {
            return;
        }
        // The player handles its own loading and buffering states
        if (mExoPlayerController.isLoading() || mExoPlayerController.isBuffering()) {
            return;
        }
        showSpinner(show);
    }

    /** The spinner takes the place of the play button while loading. */
    private void showSpinner(boolean show) {
        if (mSpinner == null) {
            return;
        }
        mSpinner.setVisibility(show ? View.VISIBLE : View.GONE);
        mOverlay.playPause.setVisibility(show ? View.INVISIBLE : View.VISIBLE);
    }

    @Override
    public void setSeekBarSegments(List<SeekBarSegment> segments) {
        if (mOverlay != null) {
            mOverlay.seekBar.setSegments(segments);
        }
    }

    @Override
    public void updateEndingTime() {
        // No ending time clock on the phone
    }

    @Override
    public void setChatReceiver(ChatReceiver chatReceiver) {
        if (mChatReceiver != null && mChatReceiver != chatReceiver) {
            mChatReceiver.setCallback(null);
        }

        mChatReceiver = chatReceiver;

        if (mChatOverlay == null) {
            return;
        }

        mChatOverlay.clear();
        mInfo.chat.clear();

        if (chatReceiver != null) {
            chatReceiver.setCallback(chatItem -> mHandler.post(() -> {
                if (mChatOverlay != null) {
                    mChatOverlay.add(chatItem);
                    mInfo.chat.add(chatItem);
                }
            }));
        }

        applyChatVisibility();
    }

    @Override
    public void loadStoryboard() {
        mStoryboard.init(getVideo());
    }

    @Override
    public void setSeekPreviewTitle(String title) {
        mSeekPreviewTitle = title;
    }

    @Override
    public void setNextTitle(Video nextVideo) {
        if (mOverlay != null) {
            mOverlay.next.setContentDescription(nextVideo != null ? nextVideo.getTitle() : null);
        }
    }

    @Override
    public void showDebugInfo(boolean show) {
        if (mDebugInfoManager == null && mPlayer != null && mDebugBox != null) {
            mDebugInfoManager = new DebugInfoManager(mDebugBox, mPlayer, mPlayerInitializer, mExoPlayerController);
        }
        if (mDebugInfoManager != null) {
            mDebugInfoManager.show(show);
        }
    }

    @Override
    public void showSubtitles(boolean show) {
        if (mSubtitleManager == null && mPlayer != null && mSubtitles != null) {
            mSubtitleManager = new SubtitleManager(mSubtitles);
            if (mPlayer.getTextComponent() != null) {
                mPlayer.getTextComponent().addTextOutput(mSubtitleManager);
            }
        }
        if (mSubtitleManager != null) {
            mSubtitleManager.show(show);
        }
    }

    // Overlay

    @Override
    public void showOverlay(boolean show) {
        if (forbidShowOverlay(show)) {
            return;
        }

        if (!show) {
            showSheet(false);
        }

        showControlsInt(show);
    }

    @Override
    public boolean isOverlayShown() {
        return mControlsVisible || mSheetShown;
    }

    @Override
    public void showSuggestions(boolean show) {
        if (forbidShowOverlay(show)) {
            return;
        }

        if (isFullscreen()) {
            showSheet(show && !isSuggestionsEmpty());
            if (!show) {
                showControlsInt(false);
            }
        } else {
            showControlsInt(show);
        }
    }

    @Override
    public boolean isSuggestionsShown() {
        return mSheetShown;
    }

    @Override
    public void showControls(boolean show) {
        if (forbidShowOverlay(show)) {
            return;
        }

        showSheet(false);
        showControlsInt(show);
    }

    @Override
    public boolean isControlsShown() {
        return mControlsVisible && !mSheetShown;
    }

    private void showControlsInt(boolean show) {
        if (mOverlay == null) {
            return;
        }

        if (mIsInPip) {
            show = false;
        }

        if (show != mControlsVisible) {
            mControlsVisible = show;
            if (show) {
                mOverlay.setAlpha(0f);
                mOverlay.setVisibility(View.VISIBLE);
                mOverlay.animate().alpha(1f).setDuration(150).setListener(null).start();
                updateProgress();
            } else {
                mOverlay.animate().alpha(0f).setDuration(200).withEndAction(() -> {
                    if (!mControlsVisible && mOverlay != null) {
                        mOverlay.setVisibility(View.GONE);
                    }
                }).start();
                mSeekPreview.setVisibility(View.GONE);
            }
        }

        // Throttle: the presenter is told only about real changes
        if (mIsControlsShownPreviously == null || mIsControlsShownPreviously != show) {
            mIsControlsShownPreviously = show;
            mPresenter.onControlsShown(show);
        }

        applySystemBars();
    }

    private boolean forbidShowOverlay(boolean show) {
        boolean showUiInPip = show && isInPIPMode();
        boolean hideUiSeeking = !show && mOverlay != null && mOverlay.seekBar.isScrubbing();
        return showUiInPip || hideUiSeeking;
    }

    // Buttons

    @Override
    public int getButtonState(int buttonId) {
        Integer state = mButtonStates.get(buttonId);
        return state != null ? state : PlayerUI.BUTTON_OFF;
    }

    @Override
    public void setButtonState(int buttonId, int buttonState) {
        mButtonStates.put(buttonId, buttonState);

        if (mInfo == null) {
            return;
        }

        boolean on = buttonState == PlayerUI.BUTTON_ON;

        if (buttonId == R.id.action_thumbs_up) {
            com.jk.smarttubephone.ui.Ui.styleChip(mInfo.like, on);
        } else if (buttonId == R.id.action_thumbs_down) {
            com.jk.smarttubephone.ui.Ui.styleChip(mInfo.dislike, on);
        } else if (buttonId == R.id.action_subscribe) {
            mInfo.setSubscribed(on);
        } else if (buttonId == R.id.action_chat) {
            com.jk.smarttubephone.ui.Ui.styleChip(mInfo.comments, on);
        } else if (buttonId == R.id.action_playlist_add) {
            com.jk.smarttubephone.ui.Ui.styleChip(mInfo.save, on);
        } else if (buttonId == R.id.lb_control_closed_captioning) {
            mOverlay.setButtonOn(mOverlay.captions, on);
        }
    }

    @Override
    public void setChannelIcon(String iconUrl) {
        if (mInfo != null) {
            mInfo.setChannelIcon(iconUrl);
        }
    }

    private void click(int buttonId) {
        mPresenter.onButtonClicked(buttonId, getButtonState(buttonId));
    }

    private void longClick(int buttonId) {
        mPresenter.onButtonLongClicked(buttonId, getButtonState(buttonId));
    }

    private void setupOverlayActions() {
        mOverlay.minimize.setOnClickListener(v -> onMinimizeClicked());
        mOverlay.cast.setOnClickListener(v -> showCastSheet());
        mOverlay.captions.setOnClickListener(v -> click(R.id.lb_control_closed_captioning));
        mOverlay.captions.setOnLongClickListener(v -> {
            longClick(R.id.lb_control_closed_captioning);
            return true;
        });
        mOverlay.quality.setOnClickListener(v -> click(R.id.lb_control_high_quality));
        mOverlay.more.setOnClickListener(v -> showPlayerMenu());
        mOverlay.previous.setOnClickListener(v -> mPresenter.onPreviousClicked());
        mOverlay.next.setOnClickListener(v -> mPresenter.onNextClicked());
        mOverlay.playPause.setOnClickListener(v -> togglePlayback());
        mOverlay.fullscreen.setOnClickListener(v -> toggleFullscreen());
        mOverlay.upNext.setOnClickListener(v -> showSheet(true));

        mOverlay.seekBar.setListener(new SeekBarView.Listener() {
            @Override
            public void onScrubStart(long positionMs) {
                mPresenter.onKeyDown(-1);
                showSeekPreview(positionMs);
            }

            // The bar's positions start at the live stream's rewind limit (see getTimelineOffsetMs)
            @Override
            public void onScrubMove(long positionMs) {
                mPresenter.onSeekPositionChanged(positionMs + getTimelineOffsetMs());
                showSeekPreview(positionMs);
            }

            @Override
            public void onScrubStop(long positionMs, boolean canceled) {
                mSeekPreview.setVisibility(View.GONE);
                if (!canceled && !isSeekBlocked()) {
                    setPositionMs(positionMs + getTimelineOffsetMs());
                }
                mPresenter.onKeyDown(-1);
            }
        });
    }

    private void setupInfoActions() {
        mInfo.title.setOnClickListener(v -> click(R.id.action_info));
        mInfo.channelRow.setOnClickListener(v -> click(R.id.action_channel));
        mInfo.subscribe.setOnClickListener(v -> click(R.id.action_subscribe));
        mInfo.subscribe.setOnLongClickListener(v -> {
            longClick(R.id.action_subscribe);
            return true;
        });
        mInfo.like.setOnClickListener(v -> click(R.id.action_thumbs_up));
        mInfo.dislike.setOnClickListener(v -> click(R.id.action_thumbs_down));
        mInfo.comments.setOnClickListener(v -> click(R.id.action_chat));
        mInfo.comments.setOnLongClickListener(v -> {
            longClick(R.id.action_chat);
            return true;
        });
        mInfo.share.setOnClickListener(v -> click(R.id.action_share));
        mInfo.save.setOnClickListener(v -> click(R.id.action_playlist_add));
        mInfo.queue.setOnClickListener(v -> click(R.id.action_playback_queue));
        mInfo.more.setOnClickListener(v -> showPlayerMenu());
    }

    /** Every player action, as a list in the dialog sheet. */
    private void showPlayerMenu() {
        Context context = getContext();
        if (context == null) {
            return;
        }

        final AppDialogPresenter dialog = AppDialogPresenter.instance(context);
        List<OptionItem> items = new ArrayList<>();

        addMenuItem(items, dialog, getString(R.string.action_high_quality), R.id.lb_control_high_quality, false, true);
        addMenuItem(items, dialog, getString(R.string.action_subtitles), R.id.lb_control_closed_captioning, false, true);
        addMenuItem(items, dialog, getString(R.string.stp_subtitle_settings), R.id.lb_control_closed_captioning, true, true);
        addMenuItem(items, dialog, getString(R.string.action_video_speed), R.id.action_video_speed, false, true);
        addMenuItem(items, dialog, getString(R.string.action_repeat_mode), R.id.action_repeat, true, true);
        addMenuItem(items, dialog, getString(R.string.open_chat), R.id.action_chat, false, true);
        addMenuItem(items, dialog, getString(R.string.action_video_info), R.id.action_info, false, true);
        addMenuItem(items, dialog, getString(R.string.action_playlist_add), R.id.action_playlist_add, false, true);
        addMenuItem(items, dialog, getString(R.string.action_playback_queue), R.id.action_playback_queue, false, true);
        addMenuItem(items, dialog, getString(R.string.open_channel), R.id.action_channel, false, false);
        addMenuItem(items, dialog, getString(R.string.stp_channel_notifications), R.id.action_subscribe, true, true);
        addMenuItem(items, dialog, getString(R.string.share_link), R.id.action_share, false, false);
        addMenuItem(items, dialog, getString(R.string.stp_sponsorblock), R.id.action_content_block, false, false);
        addMenuItem(items, dialog, getString(R.string.stp_sponsorblock_settings), R.id.action_content_block, true, true);
        addMenuItem(items, dialog, getString(R.string.video_aspect), R.id.action_video_zoom, false, true);
        addMenuItem(items, dialog, getString(R.string.video_rotate), R.id.action_rotate, false, false);
        addMenuItem(items, dialog, getString(R.string.video_flip), R.id.action_flip, false, false);
        addMenuItem(items, dialog, getString(R.string.action_sound_off), R.id.action_sound_off, false, false);
        addMenuItem(items, dialog, getString(R.string.seek_interval), R.id.action_seek_interval, false, true);
        addMenuItem(items, dialog, getString(R.string.screen_dimming), R.id.action_screen_dimming, false, false);
        final boolean swipeLevels = PhoneSettings.isSwipeLevels(context);
        String swipeTitle = getString(R.string.stp_swipe_levels);
        items.add(UiOptionItem.from(swipeLevels ? "✓  " + swipeTitle : swipeTitle, option -> {
            dialog.closeDialog();
            PhoneSettings.setSwipeLevels(context, !swipeLevels);
            applyLayout();
        }));
        addMenuItem(items, dialog, getString(R.string.action_video_stats), R.id.action_video_stats, false, false);
        addMenuItem(items, dialog, getString(R.string.action_pip), R.id.action_pip, false, false);
        addMenuItem(items, dialog, getString(R.string.action_search), R.id.action_search, false, false);

        dialog.appendStringsCategory(getString(R.string.stp_player_menu), items);
        dialog.showDialog(getString(R.string.stp_player_menu));
    }

    private void addMenuItem(List<OptionItem> items, final AppDialogPresenter dialog, String title, final int buttonId, final boolean longPress, final boolean opensDialog) {
        boolean on = getButtonState(buttonId) == PlayerUI.BUTTON_ON && !longPress;
        items.add(UiOptionItem.from(on ? "✓  " + title : title, option -> {
            if (!opensDialog) {
                dialog.closeDialog();
            }
            if (longPress) {
                longClick(buttonId);
            } else {
                click(buttonId);
            }
        }));
    }

    // Gestures

    private void setupGestures(final Context context) {
        final PlayerGestures gestures = new PlayerGestures(context, new PlayerGestures.Listener() {
            @Override
            public void onSingleTap() {
                if (mSheetShown) {
                    showSheet(false);
                    return;
                }
                showControlsInt(!mControlsVisible);
            }

            @Override
            public void onDoubleTap(float x, float width) {
                if (x < width * 0.38f) {
                    seekBy(-1);
                } else if (x > width * 0.62f) {
                    seekBy(1);
                } else {
                    togglePlayback();
                }
            }

            @Override
            public void onSwipeUp() {
                if (isFullscreen()) {
                    showSheet(true);
                }
            }

            @Override
            public void onSwipeDown() {
                if (mSheetShown) {
                    showSheet(false);
                } else if (mPortraitFullscreen) {
                    mPortraitFullscreen = false;
                    applyLayout();
                } else if (isFullscreen()) {
                    exitFullscreen();
                } else {
                    minimize();
                }
            }

            @Override
            public boolean onLevelStart(boolean right) {
                // Fullscreen only: the small player keeps its swipes as they are
                Activity activity = getActivity();
                if (activity == null || !isFullscreen() || mIsInPip || mSheetShown || isCasting() || !PhoneSettings.isSwipeLevels(context)) {
                    return false;
                }
                if (!(right ? mLevels.startVolume() : mLevels.startBrightness(activity.getWindow()))) {
                    return false;
                }
                showControlsInt(false);
                return true;
            }

            @Override
            public void onLevelChange(float delta) {
                mLevels.change(delta);
            }

            @Override
            public void onLevelEnd() {
                mLevels.end();
            }
        });
        mGestureLayer.setOnTouchListener((v, event) -> gestures.onTouchEvent(event, v.getWidth(), v.getHeight()));
    }

    private void seekBy(int direction) {
        if (getContext() == null || mPlayer == null || isSeekBlocked()) {
            return;
        }
        long step = PlayerData.instance(getContext()).getSeekIncrementMs();
        long duration = getDurationMs();
        long position = getPositionMs() + direction * step;
        if (duration > 0) {
            position = Math.min(position, duration - 500);
        }
        // Not before the live stream's rewind limit (0 for other videos)
        setPositionMs(Math.max(getTimelineOffsetMs(), position));

        TextView indicator = direction < 0 ? mSeekLeft : mSeekRight;
        indicator.setText((direction < 0 ? "−" : "+") + getString(R.string.stp_seconds, (int) (step / 1000)));
        indicator.setVisibility(View.VISIBLE);
        indicator.setAlpha(1f);
        mHandler.removeCallbacks(mHideSeekIndicator);
        mHandler.postDelayed(mHideSeekIndicator, 650);
        mPresenter.onKeyDown(-1);
    }

    /** The down arrow: leave fullscreen first, then minimise. */
    private void onMinimizeClicked() {
        if (isFullscreen() && !mPortraitFullscreen) {
            exitFullscreen();
        } else if (mPortraitFullscreen) {
            mPortraitFullscreen = false;
            applyLayout();
        } else {
            minimize();
        }
    }

    private void minimize() {
        if (getActivity() instanceof PlaybackActivity) {
            ((PlaybackActivity) getActivity()).minimize();
        }
    }

    public void togglePlayback() {
        if (isCasting()) {
            mCast.togglePlayback();
            return;
        }
        boolean play = !getPlayWhenReady();
        setPlayWhenReady(play);
        if (play) {
            mPresenter.onPlayClicked();
        } else {
            mPresenter.onPauseClicked();
        }
        mPresenter.onKeyDown(-1);
    }

    // Casting

    private boolean isCasting() {
        return mCast != null && mCast.isActive();
    }

    private void showCastSheet() {
        if (getActivity() == null) {
            return;
        }
        CastSheet.show(getActivity(), new CastSheet.Host() {
            @Override
            public void onCastTo(LoungeClient.Screen screen) {
                Video video = getVideo();
                long position = video != null && !video.isLive ? getPositionMs() : 0;
                mExoPlayerController.setPlayWhenReady(false);
                mCast.start(screen, video, position);
            }

            @Override
            public void onStopCasting() {
                stopCastingHere();
            }
        });
    }

    /** Stop the TV and carry on here from where it was. */
    private void stopCastingHere() {
        String tvVideoId = mCast.getTvVideoId();
        long position = mCast.getTvPositionMs();
        Video video = getVideo();
        mCast.stop(true);

        if (tvVideoId != null && (video == null || !tvVideoId.equals(video.videoId))) {
            mPresenter.openVideo(tvVideoId, false, position, false);
            return;
        }
        if (position > 0 && video != null && !video.isLive) {
            setPositionMs(position);
        }
        setPlayWhenReady(true);
        mPresenter.onPlayClicked();
    }

    private void onCastChanged() {
        if (mCastPanel == null || mOverlay == null) {
            return;
        }

        boolean casting = isCasting();
        mOverlay.setCasting(casting);

        if (casting) {
            if (mCastPanel.getVisibility() != View.VISIBLE) {
                mCastPanel.setVisibility(View.VISIBLE);
                showControlsInt(false);
                showSpinner(false);
            }
            mCastPanel.setRunning(isResumed() || isVisible());
            mCastPanel.update();

            if (mPlayer != null && mPlayer.getPlayWhenReady()) {
                mPlayer.setPlayWhenReady(false);
            }

            // The TV moved on (autoplay, its own remote): show that video here too
            String tvVideoId = mCast.getTvVideoId();
            Video video = getVideo();
            if (tvVideoId != null && !mCast.hasPendingVideo() && video != null && video.videoId != null &&
                    !tvVideoId.equals(video.videoId) && !tvVideoId.equals(mSyncedTvVideoId)) {
                mSyncedTvVideoId = tvVideoId;
                mPresenter.openVideo(tvVideoId);
            }
        } else if (mCastPanel.getVisibility() == View.VISIBLE) {
            mCastPanel.setRunning(false);
            mCastPanel.setVisibility(View.GONE);
            mSyncedTvVideoId = null;
        }
    }

    // Seek preview

    private void showSeekPreview(long positionMs) {
        if (mSeekPreview == null) {
            return;
        }

        String time = formatTime(positionMs);
        mSeekPreviewText.setText(mSeekPreviewTitle != null ? mSeekPreviewTitle + "\n" + time : time);
        mSeekPreviewImage.setVisibility(mStoryboard.isReady() ? View.VISIBLE : View.GONE);

        if (mStoryboard.isReady()) {
            mStoryboard.load(positionMs + getTimelineOffsetMs(), bitmap -> {
                if (mSeekPreviewImage != null) {
                    mSeekPreviewImage.setImageBitmap(bitmap);
                }
            });
        }

        mSeekPreview.setVisibility(View.VISIBLE);
        mSeekPreview.post(() -> {
            if (mSeekPreview == null) {
                return;
            }
            float x = mOverlay.seekBar.positionToX(positionMs) + mOverlay.seekBar.getLeft();
            float half = mSeekPreview.getWidth() / 2f;
            float left = Math.max(Ui.dp(mSeekPreview.getContext(), 8), Math.min(mPlayerBox.getWidth() - mSeekPreview.getWidth() - Ui.dp(mSeekPreview.getContext(), 8), x - half));
            mSeekPreview.setTranslationX(left);
            int bottomOffset = mPlayerBox.getHeight() - getSeekBarTop() + Ui.dp(mSeekPreview.getContext(), 4);
            mSeekPreview.setTranslationY(-bottomOffset);
        });
    }

    private int getSeekBarTop() {
        int[] barLoc = new int[2];
        int[] boxLoc = new int[2];
        mOverlay.seekBar.getLocationInWindow(barLoc);
        mPlayerBox.getLocationInWindow(boxLoc);
        return barLoc[1] - boxLoc[1];
    }

    static String formatTime(long timeMs) {
        long totalSeconds = Math.max(0, timeMs) / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return hours > 0 ?
                String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds) :
                String.format(java.util.Locale.US, "%d:%02d", minutes, seconds);
    }

    // Progress

    private void startProgressUpdates() {
        mHandler.removeCallbacks(mProgressTask);
        mHandler.post(mProgressTask);
    }

    private void updateProgress() {
        mHandler.removeCallbacks(mProgressTask);

        if (mOverlay == null || mPlayer == null) {
            return;
        }

        long duration = getDurationMs();
        long position = getPositionMs();
        long buffered = mPlayer.getBufferedPosition();

        boolean seekBlocked = isSeekBlocked();
        if (seekBlocked) {
            // No rewind: a full bar that can't be moved
            duration = position;
            buffered = position;
        } else {
            long offset = getTimelineOffsetMs();
            if (offset > 0) {
                position = Math.max(position - offset, 0);
                buffered = Math.max(buffered - offset, 0);
                duration = duration > 0 ? Math.max(duration - offset, position) : duration;
            }
        }
        mOverlay.seekBar.setEnabled(!seekBlocked);

        if (!mOverlay.seekBar.isScrubbing()) {
            mOverlay.seekBar.setProgress(position, buffered, duration);
        }

        Video video = getVideo();
        boolean live = video != null && video.isLive;
        String positionText = formatTime(Math.max(position, 0));
        mOverlay.time.setText(duration > 0 && !live ? positionText + " / " + formatTime(duration) : positionText);

        if (isResumed() && (mControlsVisible || isPlaying())) {
            mHandler.postDelayed(mProgressTask, PROGRESS_INTERVAL_MS);
        }
    }

    // Layout: portrait with the panel below, fullscreen, PiP

    private boolean isLandscape() {
        // The real window size: a stale resources configuration can't get this wrong
        int[] size = windowSize();
        if (size != null) {
            return size[0] > size[1];
        }
        return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    /** Width and height of the app window right now, or null when not attached. */
    @Nullable
    private int[] windowSize() {
        Activity activity = getActivity();
        if (activity == null) {
            return null;
        }
        android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getMetrics(metrics);
        if (metrics.widthPixels <= 0 || metrics.heightPixels <= 0) {
            return null;
        }
        return new int[]{metrics.widthPixels, metrics.heightPixels};
    }

    private boolean isFullscreen() {
        if (mIsInPip || mPortraitFullscreen) {
            return true;
        }
        // Phones go fullscreen in landscape. Tablets have room for the info and suggestions in
        // landscape too, so there fullscreen is the button's choice.
        return isLargeScreen() ? mManualFullscreen : isLandscape();
    }

    /** Tablet-sized window: the shorter side is at least 600dp. */
    private boolean isLargeScreen() {
        int[] size = windowSize();
        if (size == null) {
            return false;
        }
        float density = getResources().getDisplayMetrics().density;
        return Math.min(size[0], size[1]) / density >= 600;
    }

    /** Wide enough for the video and the suggestions side by side. */
    private boolean isWideLayout() {
        int[] size = windowSize();
        if (size == null || !isLargeScreen()) {
            return false;
        }
        float density = getResources().getDisplayMetrics().density;
        return size[0] > size[1] && size[0] / density >= 840;
    }

    /** Height of the video box for a given width, so the whole video shows without bars. */
    private int videoBoxHeight(int width, int windowHeight, float maxShare) {
        float aspect = mVideoAspect > 0 ? mVideoAspect : 16f / 9f;
        int height = Math.round(width / Math.max(aspect, 0.5f));
        height = Math.max(height, Math.round(width * 9f / 16f));
        return Math.min(height, Math.round(windowHeight * maxShare));
    }

    /** Info header under the video (wide layout) or on top of the suggestions (other layouts). */
    private void placeInfo(boolean inScroll) {
        if (inScroll) {
            if (mInfo.getParent() != mInfoScroll) {
                mPanel.setHeader(null);
                if (mInfo.getParent() instanceof ViewGroup) {
                    ((ViewGroup) mInfo.getParent()).removeView(mInfo);
                }
                mInfoScroll.addView(mInfo, new android.widget.ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        } else if (mInfo.getParent() == mInfoScroll || mInfo.getParent() == null) {
            mInfoScroll.removeView(mInfo);
            mPanel.setHeader(mInfo);
        }
    }

    private void applyLayout() {
        if (mPlayerBox == null || getContext() == null) {
            return;
        }

        boolean fullscreen = isFullscreen();
        boolean wide = !fullscreen && isWideLayout();
        int[] size = windowSize();
        int width = size != null ? size[0] : getResources().getDisplayMetrics().widthPixels;
        int windowHeight = size != null ? size[1] : getResources().getDisplayMetrics().heightPixels;

        FrameLayout.LayoutParams boxLp = (FrameLayout.LayoutParams) mPlayerBox.getLayoutParams();
        FrameLayout.LayoutParams panelLp = (FrameLayout.LayoutParams) mPanelHolder.getLayoutParams();
        FrameLayout.LayoutParams infoLp = (FrameLayout.LayoutParams) mInfoScroll.getLayoutParams();

        if (fullscreen) {
            boxLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            boxLp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            mPanelHolder.setVisibility(View.GONE);
            mInfoScroll.setVisibility(View.GONE);
            mColumn.setBackgroundColor(0xFF000000);
            placeInfo(false);
            moveContent(mSheet);
        } else if (wide) {
            int side = Math.max(Ui.dp(getContext(), 360), Math.min(Ui.dp(getContext(), 460), Math.round(width * 0.34f)));
            int left = width - side;
            int boxHeight = videoBoxHeight(left, windowHeight, 0.72f);

            boxLp.width = left;
            boxLp.height = boxHeight;
            infoLp.width = left;
            infoLp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            infoLp.topMargin = boxHeight;
            panelLp.width = side;
            panelLp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            panelLp.topMargin = 0;
            panelLp.gravity = Gravity.TOP | Gravity.END;

            mInfoScroll.setVisibility(View.VISIBLE);
            mPanelHolder.setVisibility(View.VISIBLE);
            mColumn.setBackgroundColor(Ui.BG);
            placeInfo(true);
            moveContent(mPanelHolder);
            showSheet(false);
        } else {
            int boxHeight = videoBoxHeight(width, windowHeight, 0.62f);

            boxLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            boxLp.height = boxHeight;
            panelLp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            panelLp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            panelLp.topMargin = boxHeight;
            panelLp.gravity = Gravity.TOP | Gravity.START;

            mInfoScroll.setVisibility(View.GONE);
            mPanelHolder.setVisibility(View.VISIBLE);
            mColumn.setBackgroundColor(Ui.BG);
            placeInfo(false);
            moveContent(mPanelHolder);
            showSheet(false);
        }

        mPlayerBox.setLayoutParams(boxLp);
        mPanelHolder.setLayoutParams(panelLp);
        mInfoScroll.setLayoutParams(infoLp);
        mOverlay.setFullscreen(fullscreen, isLandscape());
        applyChatVisibility();
        applySystemBars();
        if (getActivity() != null) {
            mLevels.applyBrightness(getActivity().getWindow(), fullscreen && !mIsInPip && PhoneSettings.isSwipeLevels(getContext()));
        }
    }

    private void moveContent(ViewGroup target) {
        if (mPanel.getParent() == target) {
            return;
        }
        if (mPanel.getParent() instanceof ViewGroup) {
            ((ViewGroup) mPanel.getParent()).removeView(mPanel);
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        if (target == mSheet && getContext() != null) {
            lp.topMargin = Ui.dp(getContext(), 8);
        }
        target.addView(mPanel, 0, lp);
    }

    private void showSheet(boolean show) {
        if (mSheet == null || show == mSheetShown) {
            return;
        }
        if (show && !isFullscreen()) {
            return;
        }
        mSheetShown = show;
        if (show) {
            showControlsInt(false);
            mSheet.setVisibility(View.VISIBLE);
            mSheet.setTranslationY(mRoot.getHeight() * 0.3f);
            mSheet.setAlpha(0f);
            mSheet.animate().translationY(0).alpha(1f).setDuration(220).withEndAction(null).start();
        } else {
            mSheet.animate().alpha(0f).setDuration(160).withEndAction(() -> {
                if (!mSheetShown && mSheet != null) {
                    mSheet.setVisibility(View.GONE);
                }
            }).start();
        }
    }

    private void applyChatVisibility() {
        if (mChatOverlay == null) {
            return;
        }
        boolean hasChat = mChatReceiver != null;
        boolean fullscreen = isFullscreen();
        mChatOverlay.setVisibility(hasChat && fullscreen && !mIsInPip ? View.VISIBLE : View.GONE);
        mInfo.chatBox.setVisibility(hasChat && !fullscreen ? View.VISIBLE : View.GONE);
    }

    private void applySystemBars() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        Window window = activity.getWindow();
        View decor = window.getDecorView();
        int flags;
        if (isFullscreen() && !mIsInPip) {
            flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        } else {
            flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        }
        if (decor.getSystemUiVisibility() != flags) {
            decor.setSystemUiVisibility(flags);
        }
    }

    // Fullscreen / orientation

    private void toggleFullscreen() {
        if (isLargeScreen() && !mIsInPip) {
            // Tablets: fullscreen whatever way the screen faces
            mPortraitFullscreen = false;
            mManualFullscreen = !mManualFullscreen;
            applyLayout();
            return;
        }

        if (isFullscreen()) {
            if (mPortraitFullscreen) {
                mPortraitFullscreen = false;
                applyLayout();
            } else {
                exitFullscreen();
            }
        } else if (mVideoAspect < 1f) {
            // Vertical video: fill the screen without turning it
            mPortraitFullscreen = true;
            applyLayout();
        } else {
            requestOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, true);
        }
    }

    private void exitFullscreen() {
        if (isLargeScreen()) {
            mManualFullscreen = false;
            mPortraitFullscreen = false;
            applyLayout();
            return;
        }
        requestOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, false);
    }

    /**
     * Turns the screen for the fullscreen button. With auto-rotate on, the lock is released once the
     * phone is actually held that way, so turning the phone keeps working afterwards.
     */
    private void requestOrientation(int orientation, final boolean landscape) {
        final Activity activity = getActivity();
        if (activity == null) {
            return;
        }

        activity.setRequestedOrientation(orientation);
        stopOrientationListener();

        boolean autoRotate = Settings.System.getInt(activity.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        if (!autoRotate) {
            return; // keep the lock: the user turns the screen with the button only
        }

        mOrientationListener = new OrientationEventListener(activity) {
            @Override
            public void onOrientationChanged(int degrees) {
                if (degrees == ORIENTATION_UNKNOWN) {
                    return;
                }
                boolean heldLandscape = (degrees > 60 && degrees < 120) || (degrees > 240 && degrees < 300);
                boolean heldPortrait = degrees < 30 || degrees > 330;
                if ((landscape && heldLandscape) || (!landscape && heldPortrait)) {
                    activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                    stopOrientationListener();
                }
            }
        };
        if (mOrientationListener.canDetectOrientation()) {
            mOrientationListener.enable();
        }
    }

    private void stopOrientationListener() {
        if (mOrientationListener != null) {
            mOrientationListener.disable();
            mOrientationListener = null;
        }
    }

    private void keepScreenOn(boolean keep) {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        if (keep) {
            activity.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            activity.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    // Notification

    private void loadNotificationArt(Video video) {
        Context context = getContext();
        if (context == null || video == null || video.getCardImageUrl() == null) {
            return;
        }
        Glide.with(context.getApplicationContext())
                .asBitmap()
                .load(video.getCardImageUrl())
                .into(new CustomTarget<Bitmap>(512, 288) {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        PlaybackService.setArt(resource);
                        if (mMediaSessionConnector != null) {
                            mMediaSessionConnector.invalidateMediaSessionMetadata();
                        }
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {
                        // NOP
                    }
                });
    }

    private void updateNotification(boolean canStart) {
        Context context = getContext();
        Video video = getVideo();
        if (context == null || video == null || mMediaSession == null) {
            return;
        }
        PlaybackService.show(context, mMediaSession.getSessionToken(), video.getTitleFull(), video.getAuthor(),
                getPlayWhenReady(), canStart);
    }

    // PIP mode fix: hide UI widgets while paused (PiP shows only the video)
    private void showHideWidgets(boolean show) {
        if (mOverlay != null && !show) {
            showControlsInt(false);
        }
        if (mChatOverlay != null) {
            applyChatVisibility();
        }
    }

    // Suggestions

    @Override
    public void updateSuggestions(VideoGroup group) {
        if (mPanel == null || group == null || group.isEmpty()) {
            return;
        }

        int action = group.getAction();

        if (action == VideoGroup.ACTION_SYNC) {
            RowsView.Row row = mPanel.findRow(group.getId());
            if (row != null) {
                row.adapter.sync(group);
            }
            return;
        }

        if (action == VideoGroup.ACTION_REPLACE && mPanel.replaceGroup(group)) {
            return;
        }

        mPanel.addGroup(group);
    }

    @Override
    public void removeSuggestions(VideoGroup group) {
        if (mPanel == null || group == null) {
            return;
        }

        RowsView.Row row = mPanel.findRow(group.getId());
        if (row != null) {
            row.adapter.remove(group);
            if (row.adapter.isEmpty()) {
                mPanel.removeRow(row.id);
            }
        }
    }

    @Override
    public int getSuggestionsIndex(VideoGroup group) {
        if (mPanel == null || group == null) {
            return -1;
        }
        return mPanel.indexOfRow(group.getId());
    }

    @Override
    public VideoGroup getSuggestionsByIndex(int index) {
        if (getVideo() == null || !getVideo().hasVideo() || mPanel == null) {
            return null;
        }

        List<RowsView.Row> rows = mPanel.getRows();
        if (index < 0 || index >= rows.size()) {
            return null;
        }

        VideoAdapter adapter = rows.get(index).adapter;
        return VideoGroup.from(new ArrayList<>(adapter.getAll()));
    }

    @Override
    public void focusSuggestedItem(int index) {
        if (mPanel == null || mPanel.getRows().isEmpty()) {
            return;
        }
        RowsView.Row row = mPanel.getRows().get(0);
        Video video = row.adapter.get(index);
        if (video != null) {
            mPanel.scrollRowToItem(video);
        }
    }

    @Override
    public void focusSuggestedItem(Video video) {
        if (mPanel != null) {
            mPanel.scrollRowToItem(video);
        }
    }

    @Override
    public void resetSuggestedPosition() {
        // NOP: suggestions sit under the video, nothing to move back to
    }

    @Override
    public boolean isSuggestionsEmpty() {
        return mPanel == null || mPanel.isEmpty();
    }

    @Override
    public void clearSuggestions() {
        if (mPanel != null) {
            mPanel.clear();
        }
    }

    // Engine

    @Override
    public void openSabr(MediaItemFormatInfo formatInfo) {
        mExoPlayerController.openSabr(formatInfo);
    }

    @Override
    public boolean refreshSabr(MediaItemFormatInfo formatInfo) {
        return mExoPlayerController != null && mExoPlayerController.refreshSabr(formatInfo);
    }

    @Override
    public void openDash(MediaItemFormatInfo formatInfo) {
        mExoPlayerController.openDash(formatInfo);
    }

    @Override
    public void openDash(InputStream dashManifest) {
        mExoPlayerController.openDash(dashManifest);
    }

    @Override
    public void openDashUrl(String dashManifestUrl) {
        mExoPlayerController.openDashUrl(dashManifestUrl);
    }

    @Override
    public void openHlsUrl(String hlsPlaylistUrl) {
        mExoPlayerController.openHlsUrl(hlsPlaylistUrl);
    }

    @Override
    public void openUrlList(List<String> urlList) {
        mExoPlayerController.openUrlList(urlList);
    }

    @Override
    public void openMerged(MediaItemFormatInfo formatInfo, String hlsPlaylistUrl) {
        mExoPlayerController.openMerged(formatInfo, hlsPlaylistUrl);
    }

    @Override
    public void openMerged(InputStream dashManifest, String hlsPlaylistUrl) {
        mExoPlayerController.openMerged(dashManifest, hlsPlaylistUrl);
    }

    @Override
    public int getProtocol() {
        return mExoPlayerController != null ? mExoPlayerController.getProtocol() : PROTOCOL_NONE;
    }

    @Override
    public long getPositionMs() {
        return mExoPlayerController.getPositionMs();
    }

    @Override
    public void setPositionMs(long positionMs) {
        mExoPlayerController.setPositionMs(positionMs);
    }

    @Override
    public long getDurationMs() {
        // The controller works out the length of live streams itself (as SmartTube's TV player uses it)
        return mExoPlayerController.getDurationMs();
    }

    @Override
    public long getBufferedPositionMs() {
        return mExoPlayerController != null ? mExoPlayerController.getBufferedPositionMs() : -1;
    }

    /**
     * SABR live streams: the player timeline is the whole stream, but YouTube only lets you rewind
     * so far. The seek bar starts at this point of the timeline (0 for everything else).
     */
    private long getTimelineOffsetMs() {
        return mExoPlayerController != null && !mExoPlayerController.isSeekBlocked() ? mExoPlayerController.getLiveStartMs() : 0;
    }

    /** A live stream that can't be rewound: it always plays at the live point. */
    private boolean isSeekBlocked() {
        return mExoPlayerController != null && mExoPlayerController.isSeekBlocked();
    }

    @Override
    public void setPlayWhenReady(boolean play) {
        if (play && isCasting()) {
            return; // the video plays on the TV
        }
        mExoPlayerController.setPlayWhenReady(play);
    }

    @Override
    public boolean getPlayWhenReady() {
        return mExoPlayerController.getPlayWhenReady();
    }

    @Override
    public boolean isPlaying() {
        return mExoPlayerController.isPlaying();
    }

    @Override
    public boolean isLoading() {
        return mExoPlayerController.isLoading();
    }

    @Override
    public Throwable getUnthrownError() {
        return mExoPlayerController.getUnthrownError();
    }

    @Override
    public List<FormatItem> getVideoFormats() {
        return mExoPlayerController.getVideoFormats();
    }

    @Override
    public List<FormatItem> getAudioFormats() {
        return mExoPlayerController.getAudioFormats();
    }

    @Override
    public List<FormatItem> getSubtitleFormats() {
        return mExoPlayerController.getSubtitleFormats();
    }

    @Override
    public void setFormat(FormatItem option) {
        mExoPlayerController.selectFormat(option);
    }

    @Override
    public FormatItem getVideoFormat() {
        return mExoPlayerController.getVideoFormat();
    }

    @Override
    public FormatItem getAudioFormat() {
        return mExoPlayerController.getAudioFormat();
    }

    @Override
    public FormatItem getSubtitleFormat() {
        return mExoPlayerController.getSubtitleFormat();
    }

    @Override
    public boolean isEngineInitialized() {
        return mPlayer != null;
    }

    @Override
    public void blockEngine(boolean block) {
        mIsEngineBlocked = block;
    }

    @Override
    public boolean isEngineBlocked() {
        return mIsEngineBlocked;
    }

    @Override
    public boolean isInPIPMode() {
        Activity activity = getActivity();
        return activity instanceof PlaybackActivity && ((PlaybackActivity) activity).isInPipMode();
    }

    @Override
    public boolean containsMedia() {
        return mExoPlayerController.containsMedia();
    }

    @Override
    public void setSpeed(float speed) {
        mExoPlayerController.setSpeed(speed);
        setButtonState(R.id.action_video_speed, speed != 1.0f ? PlayerUI.BUTTON_ON : PlayerUI.BUTTON_OFF);
    }

    @Override
    public float getSpeed() {
        return mExoPlayerController.getSpeed();
    }

    @Override
    public void setPitch(float pitch) {
        mExoPlayerController.setPitch(pitch);
    }

    @Override
    public float getPitch() {
        return mExoPlayerController.getPitch();
    }

    @Override
    public void setVolume(float volume) {
        mExoPlayerController.setVolume(volume);
    }

    @Override
    public float getVolume() {
        return mExoPlayerController.getVolume();
    }

    @Override
    public void setResizeMode(int mode) {
        if (mSurfaceRoot != null) {
            mSurfaceRoot.setResizeMode(mode);
        }
    }

    @Override
    public int getResizeMode() {
        return mSurfaceRoot != null ? mSurfaceRoot.getResizeMode() : AspectRatioFrameLayout.RESIZE_MODE_FIT;
    }

    /**
     * Only the user's own zoom (Video zoom in the player menu) applies. The TV app also shrinks the
     * video and moves it to one side while a settings panel covers the other side of the screen
     * (see {@link #setVideoGravity}). Here settings open as a sheet over the middle of the screen,
     * so the video stays as it is: shrinking it left it small in a corner (in a black frame in
     * fullscreen) and it jumped back when the sheet closed.
     */
    @Override
    public void setZoomPercents(int percents) {
        if (mSurfaceRoot != null && getContext() != null) {
            mSurfaceRoot.setZoom(PlayerData.instance(getContext()).getZoomPercents());
        }
    }

    @Override
    public void setAspectRatio(float ratio) {
        mAspectOverride = ratio;
        if (mSurfaceRoot != null) {
            mSurfaceRoot.setAspectRatio(calculateAspectRatio());
        }
    }

    @Override
    public void setRotationAngle(int angle) {
        if (mSurfaceRoot == null || Helpers.floatEquals(mSurfaceRoot.getRotation(), angle)) {
            return;
        }
        ensureTextureView();
        mSurfaceRoot.setRotation(angle);
    }

    @Override
    public void setVideoFlipEnabled(boolean enabled) {
        float scaleX = enabled ? -1f : 1f;
        if (mSurfaceRoot == null || Helpers.floatEquals(mSurfaceRoot.getScaleX(), scaleX)) {
            return;
        }
        ensureTextureView();
        mSurfaceRoot.setScaleX(scaleX);
    }

    /** The video stays centred: only the TV app moves it aside for its settings panel (see {@link #setZoomPercents}). */
    @Override
    public void setVideoGravity(int gravity) {
        // Nothing to do
    }

    private float calculateAspectRatio() {
        return (mAspectOverride == 0 ? mVideoAspect : mAspectOverride) * mPixelRatio;
    }
}
