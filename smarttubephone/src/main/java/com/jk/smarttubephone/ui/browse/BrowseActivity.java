package com.jk.smarttubephone.ui.browse;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.ui.base.PhoneActivity;

public class BrowseActivity extends PhoneActivity {
    private static final String PREFS = "smarttube_phone";
    private static final String KEY_ASKED_NOTIFICATIONS = "asked_notifications";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        askNotificationPermissionOnce();
    }

    @Override
    public void onBackPressed() {
        Fragment fragment = getFragment();
        if (fragment instanceof BrowseFragment && ((BrowseFragment) fragment).onBackPressed()) {
            return; // closed the settings
        }

        super.onBackPressed();
    }

    @Override
    protected Fragment createFragment() {
        return new BrowseFragment();
    }

    /** The media notification (background playback controls) needs this on Android 13+. */
    private void askNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            return;
        }

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (prefs.getBoolean(KEY_ASKED_NOTIFICATIONS, false)) {
            return;
        }

        prefs.edit().putBoolean(KEY_ASKED_NOTIFICATIONS, true).apply();
        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1001);
    }
}
