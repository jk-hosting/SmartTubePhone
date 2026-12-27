package com.jk.smarttubephone.ui.browse;

import android.view.View;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;

/** What a browse section shows: a grid, rows, the channels split view or settings. */
interface SectionContent {
    View getView();

    void update(VideoGroup group);

    void update(SettingsGroup group);

    void clear();

    boolean isEmpty();

    void setPosition(int index);

    void selectItem(Video item);

    void scrollToTop();

    /** Choices for the section's view menu: 0 = list, n = n wide. Null: no menu. */
    default int[] getViewOptions() {
        return null;
    }

    default int getViewOption() {
        return 0;
    }

    default void setViewOption(int option) {
        // NOP
    }
}
