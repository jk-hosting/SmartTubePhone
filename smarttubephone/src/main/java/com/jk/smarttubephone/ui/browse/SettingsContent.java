package com.jk.smarttubephone.ui.browse;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.dialog.PhoneSettings;
import com.jk.smarttubephone.ui.widget.MaxWidthFrame;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;

/** The Settings section: one card of rows, each opening a settings dialog. */
class SettingsContent implements SectionContent {
    private final ScrollView mScroll;
    private final LinearLayout mColumn;
    private boolean mIsEmpty = true;

    SettingsContent(Context context) {
        mScroll = new ScrollView(context);
        mScroll.setClipToPadding(false);
        mColumn = new LinearLayout(context);
        mColumn.setOrientation(LinearLayout.VERTICAL);
        int side = Ui.dp(context, 16);
        mColumn.setPadding(side, Ui.dp(context, 8), side, Ui.dp(context, 32));
        // Tablets: a readable column in the middle instead of rows across the whole screen
        MaxWidthFrame frame = new MaxWidthFrame(context, Ui.dp(context, 720));
        frame.addView(mColumn, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mScroll.addView(frame, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
    }

    @Override
    public View getView() {
        return mScroll;
    }

    @Override
    public void update(VideoGroup group) {
        // NOP
    }

    @Override
    public void update(SettingsGroup group) {
        clear();

        if (group == null || group.isEmpty()) {
            return;
        }

        Context context = mScroll.getContext();

        TextView heading = Ui.lines(Ui.text(context, context.getString(R.string.header_settings), 22, Ui.TEXT, true), 1);
        heading.setPadding(Ui.dp(context, 4), Ui.dp(context, 4), 0, Ui.dp(context, 14));
        mColumn.addView(heading, Ui.matchWrap());

        LinearLayout card = Ui.card(context);
        Ui.roundClip(card, Ui.dp(context, 20));

        for (SettingsItem item : PhoneSettings.filterSettingsList(context, group.getItems())) {
            LinearLayout row = Ui.cardRow(card);

            if (item.imageResId > 0) {
                ImageView icon = new ImageView(context);
                icon.setImageResource(item.imageResId);
                icon.setImageTintList(ColorStateList.valueOf(Ui.ACCENT));
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(context, 24), Ui.dp(context, 24));
                lp.rightMargin = Ui.dp(context, 16);
                row.addView(icon, lp);
            }

            row.addView(Ui.labels(context, item.title, null), Ui.weight());

            ImageView chevron = new ImageView(context);
            chevron.setImageResource(R.drawable.stp_ic_chevron);
            chevron.setImageTintList(ColorStateList.valueOf(Ui.SUB));
            row.addView(chevron, new LinearLayout.LayoutParams(Ui.dp(context, 20), Ui.dp(context, 20)));

            final Runnable onClick = item.onClick;
            Ui.clickable(row, 0, v -> {
                if (onClick != null) {
                    onClick.run();
                }
            });
        }

        mColumn.addView(card, Ui.matchWrap());
        mIsEmpty = false;
    }

    @Override
    public void clear() {
        mColumn.removeAllViews();
        mIsEmpty = true;
    }

    @Override
    public boolean isEmpty() {
        return mIsEmpty;
    }

    @Override
    public void setPosition(int index) {
        // NOP
    }

    @Override
    public void selectItem(Video item) {
        // NOP
    }

    @Override
    public void scrollToTop() {
        mScroll.smoothScrollTo(0, 0);
    }
}
