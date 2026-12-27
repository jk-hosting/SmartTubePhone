package com.jk.smarttubephone.ui.playback;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;

/**
 * Player controls drawn over the video: top bar, centre transport buttons, time, seek bar.
 * Doesn't consume taps on empty space, so the gesture layer underneath still sees them.
 */
class PlayerOverlay extends FrameLayout {
    final ImageView minimize;
    final TextView title;
    final ImageView cast;
    final ImageView captions;
    final ImageView quality;
    final ImageView more;
    final ImageView previous;
    final ImageView playPause;
    final ImageView next;
    final TextView time;
    final TextView liveBadge;
    final ImageView upNext;
    final ImageView fullscreen;
    final SeekBarView seekBar;
    private final LinearLayout mTopBar;
    private final LinearLayout mCenter;
    private final LinearLayout mBottom;
    private boolean mPlaying;

    PlayerOverlay(Context context) {
        super(context);

        View topShade = new View(context);
        topShade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xB3000000, 0x00000000}));
        addView(topShade, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 96), Gravity.TOP));

        View bottomShade = new View(context);
        bottomShade.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0xCC000000, 0x00000000}));
        addView(bottomShade, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 120), Gravity.BOTTOM));

        View dim = new View(context);
        dim.setBackgroundColor(0x33000000);
        addView(dim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Top bar
        mTopBar = new LinearLayout(context);
        mTopBar.setOrientation(LinearLayout.HORIZONTAL);
        mTopBar.setGravity(Gravity.CENTER_VERTICAL);
        mTopBar.setPadding(Ui.dp(context, 6), Ui.dp(context, 4), Ui.dp(context, 6), 0);

        minimize = button(context, R.drawable.stp_ic_down, 44, R.string.stp_cd_minimize);
        mTopBar.addView(minimize);

        title = Ui.lines(Ui.text(context, "", 16, 0xFFFFFFFF, true), 1);
        title.setPadding(Ui.dp(context, 4), 0, Ui.dp(context, 8), 0);
        mTopBar.addView(title, Ui.weight());

        cast = button(context, R.drawable.stp_ic_cast, 44, R.string.stp_cd_cast);
        mTopBar.addView(cast);
        captions = button(context, R.drawable.stp_ic_cc, 44, R.string.stp_cd_captions);
        mTopBar.addView(captions);
        quality = button(context, R.drawable.stp_ic_settings, 44, R.string.stp_cd_quality);
        mTopBar.addView(quality);
        more = button(context, R.drawable.stp_ic_more, 44, R.string.stp_cd_more);
        mTopBar.addView(more);

        addView(mTopBar, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        // Centre transport
        mCenter = new LinearLayout(context);
        mCenter.setOrientation(LinearLayout.HORIZONTAL);
        mCenter.setGravity(Gravity.CENTER);
        previous = button(context, R.drawable.stp_ic_prev, 52, R.string.stp_cd_previous);
        playPause = button(context, R.drawable.stp_ic_play, 68, R.string.stp_cd_play_pause);
        playPause.setBackground(Ui.circle(0x59000000));
        int pad = Ui.dp(context, 16);
        playPause.setPadding(pad, pad, pad, pad);
        next = button(context, R.drawable.stp_ic_next, 52, R.string.stp_cd_next);
        mCenter.addView(previous);
        LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(Ui.dp(context, 68), Ui.dp(context, 68));
        playLp.leftMargin = Ui.dp(context, 36);
        playLp.rightMargin = Ui.dp(context, 36);
        mCenter.addView(playPause, playLp);
        mCenter.addView(next);
        addView(mCenter, Ui.frame(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        // Bottom: time row + seek bar
        mBottom = new LinearLayout(context);
        mBottom.setOrientation(LinearLayout.VERTICAL);

        LinearLayout timeRow = new LinearLayout(context);
        timeRow.setOrientation(LinearLayout.HORIZONTAL);
        timeRow.setGravity(Gravity.CENTER_VERTICAL);
        timeRow.setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 6), 0);

        liveBadge = Ui.text(context, context.getString(R.string.badge_live), 11, 0xFFFFFFFF, true);
        liveBadge.setBackground(Ui.round(Ui.LIVE, Ui.dp(context, 4)));
        liveBadge.setPadding(Ui.dp(context, 6), Ui.dp(context, 1), Ui.dp(context, 6), Ui.dp(context, 1));
        liveBadge.setVisibility(GONE);
        LinearLayout.LayoutParams liveLp = Ui.wrap();
        liveLp.rightMargin = Ui.dp(context, 8);
        timeRow.addView(liveBadge, liveLp);

        time = Ui.text(context, "0:00 / 0:00", 13, 0xFFFFFFFF, true);
        time.setShadowLayer(4, 0, 0, 0x99000000);
        timeRow.addView(time, Ui.weight());

        upNext = button(context, R.drawable.stp_ic_list, 44, R.string.stp_cd_up_next);
        timeRow.addView(upNext);
        fullscreen = button(context, R.drawable.stp_ic_fullscreen, 44, R.string.stp_cd_fullscreen);
        timeRow.addView(fullscreen);

        mBottom.addView(timeRow, Ui.matchWrap());

        seekBar = new SeekBarView(context);
        mBottom.addView(seekBar, Ui.matchWrap());

        addView(mBottom, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    }

    private static ImageView button(Context context, int icon, int sizeDp, int description) {
        ImageView view = Ui.iconButton(context, icon, sizeDp, 0);
        view.setContentDescription(context.getString(description));
        view.setImageTintList(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
        return view;
    }

    void setPlaying(boolean playing) {
        if (mPlaying != playing) {
            mPlaying = playing;
            playPause.setImageResource(playing ? R.drawable.stp_ic_pause : R.drawable.stp_ic_play);
        }
    }

    boolean isPlaying() {
        return mPlaying;
    }

    void setFullscreen(boolean fullscreen, boolean landscape) {
        this.fullscreen.setImageResource(fullscreen ? R.drawable.stp_ic_fullscreen_exit : R.drawable.stp_ic_fullscreen);
        title.setVisibility(fullscreen ? VISIBLE : INVISIBLE);
        upNext.setVisibility(fullscreen ? VISIBLE : GONE);
        Context context = getContext();
        int side = fullscreen ? Ui.dp(context, 18) : Ui.dp(context, 6);
        mTopBar.setPadding(side, Ui.dp(context, fullscreen ? 10 : 4), side, 0);
        mBottom.setPadding(fullscreen ? Ui.dp(context, 12) : 0, 0, fullscreen ? Ui.dp(context, 12) : 0, Ui.dp(context, fullscreen ? 14 : 0));
        float scale = landscape ? 1.1f : 1f;
        mCenter.setScaleX(scale);
        mCenter.setScaleY(scale);
    }

    void setCasting(boolean casting) {
        cast.setImageResource(casting ? R.drawable.stp_ic_cast_connected : R.drawable.stp_ic_cast);
        setButtonOn(cast, casting);
    }

    void setButtonOn(ImageView button, boolean on) {
        button.setImageTintList(android.content.res.ColorStateList.valueOf(on ? Ui.ACCENT : 0xFFFFFFFF));
    }
}
