package com.jk.smarttubephone.ui.web;

import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.ui.base.PhoneActivity;

public class WebBrowserActivity extends PhoneActivity {
    @Override
    protected Fragment createFragment() {
        return new WebBrowserFragment();
    }

    @Override
    public void onBackPressed() {
        Fragment fragment = getFragment();
        if (fragment instanceof WebBrowserFragment && ((WebBrowserFragment) fragment).goBack()) {
            return;
        }
        super.onBackPressed();
    }
}
