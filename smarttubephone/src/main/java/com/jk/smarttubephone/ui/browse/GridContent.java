package com.jk.smarttubephone.ui.browse;

import android.content.Context;
import android.view.View;

import com.jk.smarttubephone.ui.widget.PresenterVideoListener;
import com.jk.smarttubephone.ui.widget.VideoGridView;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;

/** Grid sections: Subscriptions, History, Shorts, playlists... */
class GridContent implements SectionContent {
    private static final String PREFS = "smarttube_phone";
    private static final int[] OPTIONS = {1, 2, 3};
    private final VideoGridView mGrid;
    private final Context mContext;
    private final String mKey;
    private final boolean mAdjustable;
    private final boolean mShorts;
    private int mPendingIndex = -1;
    private Video mPendingItem;

    GridContent(Context context, VideoGroupPresenter presenter, boolean shorts, int sectionId, boolean adjustable) {
        mContext = context;
        mShorts = shorts;
        mAdjustable = adjustable;
        mKey = "view_columns_" + sectionId;
        PresenterVideoListener listener = new PresenterVideoListener(presenter);
        mGrid = new VideoGridView(context, listener);
        listener.setRetry(lastItem -> mGrid.retryScrollEndLater());
        mGrid.setShorts(shorts);
        if (adjustable) {
            mGrid.setColumns(getViewOption());
        }
    }

    @Override
    public int[] getViewOptions() {
        return mAdjustable ? OPTIONS : null;
    }

    @Override
    public int getViewOption() {
        int columns = mContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(mKey, mShorts ? 2 : 1);
        return Math.max(1, Math.min(3, columns));
    }

    @Override
    public void setViewOption(int option) {
        mContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(mKey, option).apply();
        mGrid.setColumns(option);
    }

    @Override
    public View getView() {
        return mGrid;
    }

    @Override
    public void update(VideoGroup group) {
        mGrid.apply(group);
        restorePosition();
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
        mPendingIndex = index;
        mPendingItem = null;
        restorePosition();
    }

    @Override
    public void selectItem(Video item) {
        mPendingItem = item;
        mPendingIndex = -1;
        restorePosition();
    }

    @Override
    public void scrollToTop() {
        mGrid.smoothScrollToPosition(0);
    }

    private void restorePosition() {
        if (mPendingIndex != -1 && mPendingIndex < mGrid.getVideoAdapter().size()) {
            mGrid.scrollToIndex(mPendingIndex);
            mPendingIndex = -1;
        }
        if (mPendingItem != null && mGrid.selectItem(mPendingItem)) {
            mPendingItem = null;
        }
    }
}
