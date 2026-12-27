package com.jk.smarttubephone.ui.playback;

import android.annotation.TargetApi;
import android.app.PictureInPictureParams;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.util.Rational;
import android.view.MotionEvent;

import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.cast.CastManager;
import com.jk.smarttubephone.service.PlaybackService;
import com.jk.smarttubephone.ui.base.PhoneActivity;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerEngine;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

/**
 * Hosts the player. Leaving the app (HOME) follows the "background playback" setting like the TV app:
 * picture-in-picture or sound only. Inside the app the player minimises into the mini player.
 */
public class PlaybackActivity extends PhoneActivity {
    private static final String TAG = PlaybackActivity.class.getSimpleName();
    private PlaybackFragment mPlaybackFragment;
    private boolean mIsStopped;
    private boolean mIsInPip;
    private boolean mWasInPip;
    private boolean mIsMinimizing;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Fragment fragment = getFragment();
        if (fragment instanceof PlaybackFragment) {
            mPlaybackFragment = (PlaybackFragment) fragment;
        }
    }

    @Override
    protected Fragment createFragment() {
        return new PlaybackFragment();
    }

    @Override
    protected int getRootColor() {
        return 0xFF000000;
    }

    @Override
    protected boolean showsMiniPlayer() {
        return false;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (mPlaybackFragment != null) {
            mPlaybackFragment.onDispatchTouchEvent(event);
        }

        return super.dispatchTouchEvent(event);
    }

    @Override
    public void onBackPressed() {
        // Close the suggestions sheet / leave fullscreen first
        if (mPlaybackFragment != null && mPlaybackFragment.onBackPressed()) {
            return;
        }

        super.onBackPressed();
    }

    // For N devices that support it, not "officially"
    @TargetApi(24)
    @SuppressWarnings("deprecation")
    private void enterPipMode() {
        // NOTE: When exiting PIP mode onPause is called immediately after onResume

        if (Helpers.isPictureInPictureSupported(this) && wannaEnterToPip()) {
            Log.d(TAG, "Entering PIP mode...");

            try {
                if (Build.VERSION.SDK_INT >= 26) {
                    enterPictureInPictureMode(createPipParams());
                } else {
                    enterPictureInPictureMode();
                }
            } catch (Exception e) {
                // Device doesn't support picture-in-picture mode or the activity isn't visible
                Log.e(TAG, e.getMessage());
            }
        }
    }

    @TargetApi(26)
    private PictureInPictureParams createPipParams() {
        PictureInPictureParams.Builder params = new PictureInPictureParams.Builder();

        float aspect = mPlaybackFragment != null ? mPlaybackFragment.getVideoAspect() : 16f / 9f;
        // The system accepts ratios between 1:2.39 and 2.39:1
        aspect = Math.max(1 / 2.38f, Math.min(2.38f, aspect));
        params.setAspectRatio(new Rational(Math.round(aspect * 1000), 1000));

        if (Build.VERSION.SDK_INT >= 31) {
            params.setSeamlessResizeEnabled(true);
        }

        return params.build();
    }

    /**
     * BACK pressed, or the app closes the player (video ended, unplayable...).
     * <p>
     * On the phone, PiP is only used when leaving the app (HOME). Inside the app the player
     * minimises into the mini player instead: entering PiP while switching screens in the same
     * task made the window vanish while the sound carried on.
     */
    @Override
    public void finish() {
        Log.d(TAG, "Finishing activity...");

        if (mPlaybackFragment == null || isInPipMode()) {
            super.finish();
            return;
        }

        if (isBackPressed()) {
            if (backMinimizes()) {
                minimize();
            } else {
                super.finish();
            }
            return;
        }

        finishReally();
    }

    /** Down arrow / swipe down: the video keeps playing in the mini player over the app. */
    public void minimize() {
        if (mPlaybackFragment == null || isFinishing() || isInPipMode()) {
            return;
        }

        mIsMinimizing = true;
        mPlaybackFragment.blockEngine(true); // keep playing while hidden
        getViewManager().blockTop(null); // returning to the app shows the screen underneath + mini player
        getViewManager().startParentView(this);
    }

    /** Stops and closes the player without opening another screen (mini player X, PiP closed...). */
    public void closeQuietly() {
        if (mPlaybackFragment != null) {
            mPlaybackFragment.setPlayWhenReady(false);
            mPlaybackFragment.blockEngine(false);
            mPlaybackFragment.onFinish(); // saves the position, releases the player
        }
        PlaybackService.hide();

        if (getViewManager().getBlockedTop() == getClass()) {
            getViewManager().blockTop(null);
        }
        if (!isFinishing()) {
            finishWithoutParent();
        }
    }

    /** "Background playback" set to work on BACK too: back minimises instead of closing. */
    private boolean backMinimizes() {
        return getPlayerData().getBackgroundMode() != PlayerData.BACKGROUND_MODE_DEFAULT &&
                getGeneralData().getBackgroundPlaybackShortcut() != GeneralData.BACKGROUND_PLAYBACK_SHORTCUT_HOME;
    }

    @Override
    protected void onPause() {
        boolean hasDialogBug = AppDialogPresenter.instance(this).isDialogShown() && Build.VERSION.SDK_INT <= 23;
        boolean isScreenOff = getPlayerData().getBackgroundMode() != PlayerData.BACKGROUND_MODE_DEFAULT && Utils.isHardScreenOff(this);

        if (mPlaybackFragment != null && (hasDialogBug || isScreenOff)) {
            mPlaybackFragment.blockEngine(true);
        }

        // Run the code before the contained fragment
        super.onPause();
    }

    @Override
    protected void onStart() {
        super.onStart();
        mIsStopped = false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        mIsMinimizing = false;
        if (!isInPipMode()) {
            mWasInPip = false; // back to full screen
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        mIsStopped = true;
        checkPipDismissed();
        // Some devices report the PiP change a bit after onStop
        getWindow().getDecorView().postDelayed(this::checkPipDismissed, 700);
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode, Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);

        mIsInPip = isInPictureInPictureMode;
        if (isInPictureInPictureMode) {
            mWasInPip = true;
        }

        if (mPlaybackFragment != null) {
            mPlaybackFragment.onPIPChanged(isInPictureInPictureMode);
        }

        if (!isInPictureInPictureMode) {
            checkPipDismissed();
        }
    }

    /** Out of PiP and not visible: the user closed the PiP window (expanding it resumes us instead). */
    private void checkPipDismissed() {
        if (mWasInPip && mIsStopped && !isInPipMode() && !isFinishing()) {
            mWasInPip = false;
            onPipDismissed();
        }
    }

    /** The user closed the PiP window: stop the sound instead of playing on invisibly. */
    private void onPipDismissed() {
        if (mPlaybackFragment == null || getPlayerData().getBackgroundMode() == PlayerData.BACKGROUND_MODE_SOUND) {
            return;
        }

        Log.d(TAG, "PIP window closed by the user");
        closeQuietly();
    }

    /**
     * HOME pressed (also forwarded by a dialog shown over the player).
     */
    @Override
    public void onUserLeaveHint() {
        // Check that user not open dialog/search activity instead of really leaving the activity
        // Activity may be overlapped by the dialog, back is pressed or new view started
        if (mPlaybackFragment == null || mIsMinimizing || isLeaving() || isBackPressed() || isFinishing() || getViewManager().isNewViewPending() ||
                getGeneralData().getBackgroundPlaybackShortcut() == GeneralData.BACKGROUND_PLAYBACK_SHORTCUT_BACK) {
            return;
        }

        if (CastManager.instance(this).isActive()) {
            return; // the video plays on the TV: nothing to keep going here
        }

        switch (getPlayerData().getBackgroundMode()) {
            case PlayerData.BACKGROUND_MODE_PIP:
                enterPipMode();
                if (doNotDestroy()) {
                    mPlaybackFragment.blockEngine(true);
                    // Ensure to opening this activity when the user will return to the app
                    getViewManager().blockTop(this);
                }
                break;
            case PlayerData.BACKGROUND_MODE_PLAY_BEHIND: // no "play behind" on phones: keep the sound
            case PlayerData.BACKGROUND_MODE_SOUND:
                if (doNotDestroy() || getPlayerData().getBackgroundMode() == PlayerData.BACKGROUND_MODE_PLAY_BEHIND) {
                    // Ensure to continue a playback
                    mPlaybackFragment.blockEngine(true);
                    getViewManager().blockTop(this);
                }
                break;
        }
    }

    public boolean isInPipMode() {
        if (Build.VERSION.SDK_INT < 24) {
            return false;
        }

        return isInPictureInPictureMode();
    }

    public PlaybackView getPlaybackView() {
        return mPlaybackFragment;
    }

    private boolean isEngineBlocked() {
        return mPlaybackFragment != null && mPlaybackFragment.isEngineBlocked();
    }

    @TargetApi(24)
    private boolean wannaEnterToPip() {
        boolean isPip = getPlayerData().getBackgroundMode() == PlayerData.BACKGROUND_MODE_PIP || isEngineBlocked();
        return isPip && !isInPictureInPictureMode() && getPlayerData().getBackgroundMode() != PlayerData.BACKGROUND_MODE_SOUND;
    }

    private boolean doNotDestroy() {
        sIsInPipMode = isInPipMode();
        boolean isBackground = getPlayerData().getBackgroundMode() == PlayerEngine.BACKGROUND_MODE_SOUND || isEngineBlocked();
        return sIsInPipMode || isBackground;
    }
}
