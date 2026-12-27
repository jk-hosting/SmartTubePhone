package com.jk.smarttubephone.ui.signin;

import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.ui.base.PhoneActivity;

public class AddDeviceActivity extends PhoneActivity {
    @Override
    protected Fragment createFragment() {
        return new AddDeviceFragment();
    }
}
