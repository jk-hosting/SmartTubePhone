package com.jk.smarttubephone.ui.signin;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

/**
 * YouTube sign-in with the TV device-code flow: shows the code and opens the activation page,
 * which on a phone already carries the code. The presenter closes this screen once approved.
 */
public class SignInFragment extends Fragment implements SignInView {
    private SignInPresenter mPresenter;
    private CodeScreen mScreen;
    private String mFullSignInUrl;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mPresenter = SignInPresenter.instance(getContext());
        mPresenter.setView(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        mScreen = new CodeScreen(inflater.getContext(), getString(R.string.stp_sign_in_title), getString(R.string.stp_sign_in_steps));
        mScreen.addAction(getString(R.string.stp_open_sign_in_page), true, v -> {
            if (mFullSignInUrl != null) {
                Utils.openLinkExt(getContext(), mFullSignInUrl);
            }
        });
        mScreen.addAction(getString(R.string.stp_copy_code), false, v -> mScreen.copyCode());
        mScreen.addAction(getString(R.string.stp_done), false, v -> mPresenter.onActionClicked());
        return mScreen.root;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mPresenter.onViewInitialized();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mPresenter.onViewDestroyed();
    }

    @Override
    public void showCode(String userCode, String signInUrl) {
        showCode(userCode, signInUrl, null);
    }

    @Override
    public void showCode(String userCode, String signInUrl, String fullSignInUrl) {
        if (mScreen == null || TextUtils.isEmpty(userCode)) {
            return;
        }

        mFullSignInUrl = fullSignInUrl != null ? fullSignInUrl : signInUrl;
        mScreen.showCode(userCode, signInUrl);
    }

    @Override
    public void close() {
        if (getActivity() != null) {
            getActivity().finish();
        }
    }
}
