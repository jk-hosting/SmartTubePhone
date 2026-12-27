package com.jk.smarttubephone.ui.widget;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;

/**
 * Forwards card taps to a shared presenter the way the TV focus model does: a card is "selected"
 * right before it's clicked, and paging requests wait while the presenter is still loading.
 */
public class PresenterVideoListener implements VideoGridView.Listener, RowsView.Listener {
    public interface Retry {
        void retry(Video lastItem);
    }

    private final VideoGroupPresenter mPresenter;
    private Retry mRetry;

    public PresenterVideoListener(VideoGroupPresenter presenter) {
        mPresenter = presenter;
    }

    public void setRetry(Retry retry) {
        mRetry = retry;
    }

    @Override
    public void onVideoClicked(Video video) {
        mPresenter.onVideoItemSelected(video);
        mPresenter.onVideoItemClicked(video);
    }

    @Override
    public void onVideoLongClicked(Video video) {
        mPresenter.onVideoItemSelected(video);
        mPresenter.onVideoItemLongClicked(video);
    }

    @Override
    public void onScrollEnd(Video lastItem) {
        if (lastItem == null) {
            return;
        }
        if (mPresenter.hasPendingActions()) {
            if (mRetry != null) {
                mRetry.retry(lastItem);
            }
            return;
        }
        mPresenter.onScrollEnd(lastItem);
    }
}
