package com.jk.smarttubephone.ui.channel;

import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.ui.base.PhoneActivity;

public class ChannelUploadsActivity extends PhoneActivity {
    @Override
    protected Fragment createFragment() {
        return new ChannelUploadsFragment();
    }
}
