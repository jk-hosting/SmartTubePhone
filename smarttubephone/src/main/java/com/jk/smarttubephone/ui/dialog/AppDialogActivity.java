package com.jk.smarttubephone.ui.dialog;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.playback.PlaybackActivity;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;

/**
 * Hosts every settings screen and menu of the app as a bottom sheet over whatever is behind it.
 */
public class AppDialogActivity extends MotherActivity {
    private static final String TAG = AppDialogActivity.class.getSimpleName();
    private AppDialogFragment mFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setId(R.id.stp_content);
        setContentView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        matchPlayerSystemBars();

        Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.stp_content);
        if (fragment instanceof AppDialogFragment) {
            mFragment = (AppDialogFragment) fragment;
        } else {
            mFragment = new AppDialogFragment();
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.stp_content, mFragment)
                    .commitNow();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);

        if (hasFocus) {
            matchPlayerSystemBars();
        }
    }

    /**
     * Over the fullscreen player the status and navigation bars stay hidden, as the player has them.
     * Otherwise they popped in while the sheet showed and out again when it closed.
     */
    private void matchPlayerSystemBars() {
        Context player = PlaybackPresenter.instance(this).getContext();
        if (!(player instanceof PlaybackActivity) || ((Activity) player).isFinishing()
                || ViewManager.instance(this).getTopView() != PlaybackView.class) {
            return; // not over the player (a minimised player keeps its old flags)
        }

        int flags = ((Activity) player).getWindow().getDecorView().getSystemUiVisibility();
        if ((flags & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) == 0) {
            return; // the player isn't fullscreen: the bars show anyway
        }

        View decor = getWindow().getDecorView();
        if (decor.getSystemUiVisibility() != flags) {
            decor.setSystemUiVisibility(flags);
        }
    }

    @Override
    protected void initTheme() {
        // Keep the manifest theme (the TV colour schemes don't apply)
    }

    @Override
    public void finish() {
        Log.d(TAG, "Dialog finish");

        if (mFragment != null) {
            if (isBackPressed() && mFragment.canGoBack()) {
                mFragment.goBack();
                resetBackState();
                return;
            }

            mFragment.onFinish();
        }

        // noHistory isn't reliable combined with singleInstance
        finishReally();
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();

        // Let the player go to PiP/background like it would without the dialog on top
        if (ViewManager.instance(this).getTopView() == PlaybackView.class
                && PlaybackPresenter.instance(this).getContext() instanceof PlaybackActivity) {
            ((PlaybackActivity) PlaybackPresenter.instance(this).getContext()).onUserLeaveHint();
        }

        finish();
    }
}
