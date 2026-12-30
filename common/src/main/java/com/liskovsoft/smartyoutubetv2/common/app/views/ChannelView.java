package com.liskovsoft.smartyoutubetv2.common.app.views;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;

public interface ChannelView {
    void update(VideoGroup videoGroup);
    void setPosition(int index);
    void showProgressBar(boolean show);
    void clear();
    /**
     * Nothing to show: the channel doesn't exist or can't be loaded. The progress bar is hidden already.
     * @param notFound YouTube has no such channel, so there's no point in trying again
     */
    default void showLoadError(boolean notFound, Runnable onRetry) {
        // NOP
    }
}
