package com.jk.smarttubephone.ui.base;

import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.cast.CastManager;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.dialog.PhoneSettings;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

/**
 * Phone counterpart of the TV app's LeanbackActivity: hosts one screen fragment, keeps the
 * ViewManager's back stack in sync and closes the app on Back from the main screen.
 */
public abstract class PhoneActivity extends MotherActivity {
    private static final long DOUBLE_BACK_WINDOW_MS = 2_000;
    private long mLastBackMs;
    private long mLastVolumeMs;
    private static Toast sVolumeToast;
    private boolean mIsLeaving;
    private MiniPlayerBar mMiniPlayer;
    private final Runnable mOnFinish = () -> Utils.forceFinishTheApp(this);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(getRootColor());
        final FrameLayout content = new FrameLayout(this);
        content.setId(R.id.stp_content);
        root.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (showsMiniPlayer()) {
            mMiniPlayer = new MiniPlayerBar(this);
            // Keep the screen's content clear of the mini player while it shows
            MiniPlayerSpace space = new MiniPlayerSpace(content);
            mMiniPlayer.setOnShownListener(space::set);
            root.addView(mMiniPlayer, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.BOTTOM));
        }

        Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.stp_content);
        if (fragment == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.stp_content, createFragment())
                    .commitNow();
        }
    }

    protected abstract Fragment createFragment();

    /** While casting, the volume keys set the TV's volume. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event != null && (event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP || event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            final CastManager cast = CastManager.instance(this);
            if (cast.getState() == CastManager.State.CONNECTED) {
                long now = SystemClock.elapsedRealtime();
                if (event.getAction() == KeyEvent.ACTION_DOWN && now - mLastVolumeMs > 180) {
                    mLastVolumeMs = now;
                    cast.volumeStep(event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP ? 1 : -1);
                    // The TV reports its new volume shortly after
                    getWindow().getDecorView().postDelayed(() -> showTvVolume(cast), 600);
                }
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void showTvVolume(CastManager cast) {
        int volume = cast.getTvVolume();
        if (volume < 0 || isFinishing()) {
            return;
        }
        if (sVolumeToast != null) {
            sVolumeToast.cancel();
        }
        sVolumeToast = Toast.makeText(getApplicationContext(), getString(R.string.stp_cast_volume, volume), Toast.LENGTH_SHORT);
        sVolumeToast.show();
    }

    /** Screens that show the minimised player at the bottom. */
    protected boolean showsMiniPlayer() {
        return true;
    }

    /** This screen is closing on its own (back): not the user leaving the app. */
    protected boolean isLeaving() {
        return mIsLeaving;
    }

    @Override
    protected void initTheme() {
        // The TV colour schemes don't apply: every phone screen uses the manifest theme
    }

    protected int getRootColor() {
        return Ui.BG;
    }

    protected Fragment getFragment() {
        return getSupportFragmentManager().findFragmentById(R.id.stp_content);
    }

    protected View getRootView() {
        return findViewById(R.id.stp_content);
    }

    @Override
    public boolean onSearchRequested() {
        SearchPresenter.instance(this).startSearch(null);
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();

        mIsLeaving = false;
        getViewManager().addTop(this);

        if (mMiniPlayer != null) {
            mMiniPlayer.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (mMiniPlayer != null) {
            mMiniPlayer.stop();
        }
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();

        // Leaving the app with a minimised video: same rule as leaving the player itself
        if (mMiniPlayer != null && !getViewManager().isNewViewPending()) {
            mMiniPlayer.onAppLeft();
        }
    }

    /**
     * Back pressed (or a presenter closed the view). The main screen closes the app in one press,
     * or two when Settings → Phone asks for it; the TV exit shortcuts don't apply on the phone.
     * Other screens close and show the one before.
     */
    @Override
    public void finish() {
        if (getViewManager().hasParentView(this)) {
            finishReally();
        } else if (PhoneSettings.isBackTwiceToClose(this)) {
            doubleBack(this::finishTheApp);
        } else {
            finishTheApp();
        }
    }

    @Override
    public void finishReally() {
        mIsLeaving = true;
        // Opens the previous screen the ViewManager remembers
        getViewManager().startParentView(this);
        super.finishReally();

        Fragment fragment = getFragment();
        if (fragment instanceof OnFinishListener) {
            ((OnFinishListener) fragment).onFinish();
        }
    }

    /** Closes this screen without opening the previous one (e.g. the PiP window was closed). */
    protected void finishWithoutParent() {
        getViewManager().removeTop(this);
        super.finish();
    }

    /** Screens whose presenter wants to know the user really left (not just paused). */
    public interface OnFinishListener {
        void onFinish();
    }

    private void doubleBack(Runnable onExit) {
        long now = System.currentTimeMillis();
        if (now - mLastBackMs < DOUBLE_BACK_WINDOW_MS) {
            mLastBackMs = 0;
            onExit.run();
        } else {
            mLastBackMs = now;
            Toast.makeText(this, R.string.stp_press_back_again, Toast.LENGTH_SHORT).show();
        }
    }

    private void finishTheApp() {
        getViewManager().addOnFinish(mOnFinish);
        Utils.properlyFinishTheApp(this);
    }
}
