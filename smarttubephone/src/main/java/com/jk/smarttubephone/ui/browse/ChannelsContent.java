package com.jk.smarttubephone.ui.browse;

import android.content.Context;
import android.view.View;


import com.jk.smarttubephone.ui.widget.VideoGridView;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.VideoActionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;

/**
 * The Channels section: every subscribed channel in a scrollable grid of tiles. A tap opens the
 * channel (its uploads), a long press shows the channel menu (unsubscribe etc.).
 * <p>
 * On the TV this section is a split view (channels in group position 0, the focused channel's
 * uploads in position 1). The phone only shows the channel list and opens a channel full screen.
 */
class ChannelsContent implements SectionContent {
    private static final String PREFS = "smarttube_phone";
    private static final String KEY_LAYOUT = "channels_layout"; // 0 list, 2..4 tiles across
    private static final int[] LAYOUTS = {0, 2, 3, 4};

    private final Context mContext;
    private final VideoGridView mGrid;
    private final VideoGroupPresenter mPresenter;

    ChannelsContent(Context context, VideoGroupPresenter presenter) {
        mContext = context;
        mPresenter = presenter;

        mGrid = new VideoGridView(context, new VideoGridView.Listener() {
            @Override
            public void onVideoClicked(Video video) {
                VideoActionPresenter.instance(mContext).apply(video);
            }

            @Override
            public void onVideoLongClicked(Video video) {
                mPresenter.onVideoItemLongClicked(video);
            }

            @Override
            public void onScrollEnd(Video lastItem) {
                if (lastItem == null) {
                    return;
                }
                if (mPresenter.hasPendingActions()) {
                    mGrid.retryScrollEndLater();
                    return;
                }
                mPresenter.onScrollEnd(lastItem);
            }
        });

        applyLayout(savedLayout());
    }

    @Override
    public int[] getViewOptions() {
        return LAYOUTS;
    }

    @Override
    public int getViewOption() {
        return savedLayout();
    }

    @Override
    public void setViewOption(int option) {
        saveLayout(option);
        applyLayout(option);
    }

    private void applyLayout(int layout) {
        mGrid.setChannelLayout(layout);
    }

    private int savedLayout() {
        int layout = mContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_LAYOUT, 4);
        for (int value : LAYOUTS) {
            if (value == layout) {
                return layout;
            }
        }
        return 4;
    }

    private void saveLayout(int layout) {
        mContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_LAYOUT, layout).apply();
    }

    @Override
    public View getView() {
        return mGrid;
    }

    @Override
    public void update(VideoGroup group) {
        int position = group.getPosition();
        int action = group.getAction();

        if (position == 0) {
            mGrid.apply(group);
        } else if (position != 1 && (action == VideoGroup.ACTION_SYNC || action == VideoGroup.ACTION_REMOVE || action == VideoGroup.ACTION_REMOVE_AUTHOR)) {
            mGrid.apply(group);
        }
        // Position 1 (the TV's uploads column) isn't shown here
    }

    @Override
    public void update(SettingsGroup group) {
        // NOP
    }

    @Override
    public void clear() {
        mGrid.clear();
    }

    @Override
    public boolean isEmpty() {
        return mGrid.isEmpty();
    }

    @Override
    public void setPosition(int index) {
        mGrid.scrollToIndex(index);
    }

    @Override
    public void selectItem(Video item) {
        mGrid.selectItem(item);
    }

    @Override
    public void scrollToTop() {
        mGrid.smoothScrollToPosition(0);
    }
}
