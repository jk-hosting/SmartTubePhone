package com.jk.smarttubephone.ui.browse;

import android.content.Context;
import android.view.View;

import com.jk.smarttubephone.ui.widget.PresenterVideoListener;
import com.jk.smarttubephone.ui.widget.RowsView;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;

/** Row sections: Home, Trending, Music, Gaming, News... */
class RowsContent implements SectionContent {
    private final RowsView mRows;

    RowsContent(Context context, VideoGroupPresenter presenter) {
        PresenterVideoListener listener = new PresenterVideoListener(presenter);
        mRows = new RowsView(context, listener);
        listener.setRetry(mRows::retryRowEnd);
    }

    @Override
    public View getView() {
        return mRows;
    }

    @Override
    public void update(VideoGroup group) {
        mRows.apply(group);
    }

    @Override
    public void update(SettingsGroup group) {
        // NOP
    }

    @Override
    public void clear() {
        mRows.clear();
    }

    @Override
    public boolean isEmpty() {
        return mRows.isEmpty();
    }

    @Override
    public void setPosition(int index) {
        mRows.scrollToRow(index);
    }

    @Override
    public void selectItem(Video item) {
        mRows.scrollRowToItem(item);
    }

    @Override
    public void scrollToTop() {
        mRows.smoothScrollTo(0, 0);
    }
}
