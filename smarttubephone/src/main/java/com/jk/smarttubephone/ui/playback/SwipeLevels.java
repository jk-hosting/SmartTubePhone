package com.jk.smarttubephone.ui.playback;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.AudioManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;

/**
 * Fullscreen swipe controls: a drag up or down on the left side of the video sets the brightness,
 * on the right side the media volume, with the level in a pill at the top of the video.
 * The brightness is the player window's own and only applies in fullscreen: leaving fullscreen
 * goes back to the system brightness, coming back restores the one set here.
 */
class SwipeLevels {
    /** Share of the video's height a drag covers to go from 0 to 100%. */
    private static final float FULL_DRAG = 0.75f;
    /** Some screens turn the backlight off at 0. */
    private static final float MIN_WINDOW_BRIGHTNESS = 0.01f;
    private static final long HIDE_DELAY_MS = 600;

    private final AudioManager mAudio;
    private final LinearLayout mPill;
    private final ImageView mIcon;
    private final LevelBar mBar;
    private final TextView mPercent;
    private final Runnable mHide;
    private Window mWindow;
    private boolean mVolume;
    private float mLevel;
    private float mBrightness = -1; // 0..1 as shown, -1: the system's

    SwipeLevels(FrameLayout parent) {
        Context context = parent.getContext();
        mAudio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);

        mPill = new LinearLayout(context);
        mPill.setOrientation(LinearLayout.HORIZONTAL);
        mPill.setGravity(Gravity.CENTER_VERTICAL);
        mPill.setBackground(Ui.round(0xCC0E1116, Ui.dp(context, 20)));
        mPill.setPadding(Ui.dp(context, 12), Ui.dp(context, 8), Ui.dp(context, 14), Ui.dp(context, 8));
        mPill.setVisibility(View.GONE);

        mIcon = new ImageView(context);
        mIcon.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));
        mPill.addView(mIcon, new LinearLayout.LayoutParams(Ui.dp(context, 20), Ui.dp(context, 20)));

        mBar = new LevelBar(context);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(Ui.dp(context, 120), Ui.dp(context, 4));
        barLp.leftMargin = Ui.dp(context, 10);
        barLp.rightMargin = Ui.dp(context, 10);
        mPill.addView(mBar, barLp);

        mPercent = Ui.text(context, "", 13, 0xFFFFFFFF, true);
        mPercent.setGravity(Gravity.END);
        mPercent.setMinWidth(Ui.dp(context, 36)); // "100%" doesn't resize the pill
        mPill.addView(mPercent, Ui.wrap());

        FrameLayout.LayoutParams lp = Ui.frame(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = Ui.dp(context, 56);
        parent.addView(mPill, lp);

        mHide = () -> mPill.animate().alpha(0f).setDuration(200).withEndAction(() -> mPill.setVisibility(View.GONE)).start();
    }

    /** A volume drag begins. False when the volume can't be changed (fixed-volume devices). */
    boolean startVolume() {
        if (mAudio == null || mAudio.isVolumeFixed() || mAudio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) <= 0) {
            return false;
        }
        mVolume = true;
        mLevel = mAudio.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) mAudio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        showVolume();
        return true;
    }

    /** A brightness drag begins, from the level set before or else the system's. */
    boolean startBrightness(Window window) {
        if (window == null) {
            return false;
        }
        mWindow = window;
        mVolume = false;
        if (mBrightness < 0) {
            float current = window.getAttributes().screenBrightness;
            // Shown on a perceptual scale: the screen's level is the square of the one shown
            mBrightness = (float) Math.sqrt(current >= 0 ? current : systemBrightness(window.getContext()));
        }
        mLevel = mBrightness;
        showLevel(R.drawable.stp_ic_brightness, mLevel);
        return true;
    }

    /** @param delta how far the finger moved, as a share of the video's height (up is positive) */
    void change(float delta) {
        mLevel = Math.max(0f, Math.min(1f, mLevel + delta / FULL_DRAG));
        if (mVolume) {
            int index = Math.round(mLevel * mAudio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            if (index != mAudio.getStreamVolume(AudioManager.STREAM_MUSIC)) {
                try {
                    mAudio.setStreamVolume(AudioManager.STREAM_MUSIC, index, 0);
                } catch (SecurityException e) {
                    // Do Not Disturb: the volume stays as it is
                }
            }
            showVolume();
        } else {
            mBrightness = mLevel;
            applyBrightness(mWindow, true);
            showLevel(R.drawable.stp_ic_brightness, mLevel);
        }
    }

    void end() {
        mWindow = null;
        mPill.removeCallbacks(mHide);
        mPill.postDelayed(mHide, HIDE_DELAY_MS);
    }

    /** The brightness set here while in fullscreen, the system's otherwise. */
    void applyBrightness(Window window, boolean fullscreen) {
        if (window == null) {
            return;
        }
        WindowManager.LayoutParams lp = window.getAttributes();
        float value = fullscreen && mBrightness >= 0 ? Math.max(MIN_WINDOW_BRIGHTNESS, mBrightness * mBrightness) :
                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        if (lp.screenBrightness != value) {
            lp.screenBrightness = value;
            window.setAttributes(lp);
        }
    }

    /** The volume as it really is: the system can hold it back (hearing safety warning). */
    private void showVolume() {
        int max = mAudio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int index = mAudio.getStreamVolume(AudioManager.STREAM_MUSIC);
        showLevel(index > 0 ? R.drawable.stp_ic_volume : R.drawable.stp_ic_volume_off, index / (float) max);
    }

    private void showLevel(int icon, float fraction) {
        mIcon.setImageResource(icon);
        mBar.setFraction(fraction);
        mPercent.setText(mPercent.getContext().getString(R.string.stp_percent, Math.round(fraction * 100)));

        mPill.removeCallbacks(mHide);
        mPill.animate().cancel();
        mPill.setAlpha(1f);
        mPill.setVisibility(View.VISIBLE);
    }

    /** The system brightness, 0..1 on the same scale as a window's screenBrightness. */
    private static float systemBrightness(Context context) {
        ContentResolver resolver = context.getContentResolver();
        try {
            // Android 11+ keeps the exact level
            float value = Settings.System.getFloat(resolver, "screen_brightness_float");
            if (value >= 0f && value <= 1f) {
                return value;
            }
        } catch (Exception e) {
            // Missing or not readable: the integer setting below
        }
        try {
            // Usually 0..255, more on some phones (HyperOS)
            int max = 255;
            Resources system = Resources.getSystem();
            int id = system.getIdentifier("config_screenBrightnessSettingMaximum", "integer", "android");
            if (id != 0) {
                max = Math.max(1, system.getInteger(id));
            }
            return Math.min(1f, Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS) / (float) max);
        } catch (Exception e) {
            return 0.5f;
        }
    }

    /** Thin horizontal bar filled to the level. */
    private static class LevelBar extends View {
        private final Paint mTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float mFraction;

        LevelBar(Context context) {
            super(context);
            mTrack.setColor(0x4DFFFFFF);
            mFill.setColor(Ui.ACCENT);
        }

        void setFraction(float fraction) {
            if (fraction != mFraction) {
                mFraction = fraction;
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float width = getWidth();
            float height = getHeight();
            float radius = height / 2f;
            canvas.drawRoundRect(0, 0, width, height, radius, radius, mTrack);
            if (mFraction > 0) {
                canvas.drawRoundRect(0, 0, Math.max(height, width * mFraction), height, radius, radius, mFill);
            }
        }
    }
}
