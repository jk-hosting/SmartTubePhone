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
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AddDevicePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.AddDeviceView;

/** Code to link another device's YouTube app (cast to this phone). */
public class AddDeviceFragment extends Fragment implements AddDeviceView {
    private AddDevicePresenter mPresenter;
    private CodeScreen mScreen;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mPresenter = AddDevicePresenter.instance(getContext());
        mPresenter.setView(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        mScreen = new CodeScreen(inflater.getContext(), getString(R.string.stp_link_device_title), getString(R.string.stp_link_device_steps));
        mScreen.addAction(getString(R.string.stp_copy_code), true, v -> mScreen.copyCode());
        mScreen.addAction(getString(R.string.stp_done), false, v -> close());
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
    public void showCode(String userCode) {
        if (mScreen != null && !TextUtils.isEmpty(userCode)) {
            mScreen.showCode(userCode, null);
        }
    }

    @Override
    public void close() {
        if (getActivity() != null) {
            getActivity().finish();
        }
    }
}
