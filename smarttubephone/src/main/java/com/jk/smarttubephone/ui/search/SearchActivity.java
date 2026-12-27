package com.jk.smarttubephone.ui.search;

import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.ui.base.PhoneActivity;

public class SearchActivity extends PhoneActivity {
    @Override
    protected Fragment createFragment() {
        return new SearchFragment();
    }
}
