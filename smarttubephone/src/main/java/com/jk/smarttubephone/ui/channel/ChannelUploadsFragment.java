package com.jk.smarttubephone.ui.channel;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.base.PhoneActivity;
import com.jk.smarttubephone.ui.widget.PresenterVideoListener;
import com.jk.smarttubephone.ui.widget.StatusLayer;
import com.jk.smarttubephone.ui.widget.VideoGridView;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelUploadsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;

/** A plain grid of one channel's uploads, or a playlist's videos. */
public class ChannelUploadsFragment extends Fragment implements ChannelUploadsView, PhoneActivity.OnFinishListener {
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private ChannelUploadsPresenter mPresenter;
    private ScreenHeader mHeader;
    private VideoGridView mGrid;
    private StatusLayer mStatus;
    private boolean mIsFragmentCreated;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null);

        mIsFragmentCreated = true;
        mPresenter = ChannelUploadsPresenter.instance(getContext());
        mPresenter.setView(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context context = inflater.getContext();

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        mHeader = new ScreenHeader(context);
        root.addView(mHeader, Ui.matchWrap());

        FrameLayout content = new FrameLayout(context);
        PresenterVideoListener listener = new PresenterVideoListener(mPresenter);
        mGrid = new VideoGridView(context, listener);
        listener.setRetry(lastItem -> mGrid.retryScrollEndLater());
        content.addView(mGrid, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        mStatus = new StatusLayer(context);
        content.addView(mStatus, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        updateHeader(null);

        return root;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mPresenter.onViewInitialized();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mHandler.removeCallbacksAndMessages(null);
        mPresenter.onViewDestroyed();
    }

    @Override
    public void onFinish() {
        mPresenter.onFinish();
    }

    @Override
    public void update(VideoGroup videoGroup) {
        if (videoGroup == null || mGrid == null) {
            return;
        }

        mGrid.apply(videoGroup);
        updateHeader(videoGroup);
    }

    @Override
    public void showProgressBar(boolean show) {
        mHandler.post(() -> {
            if (mStatus != null) {
                mStatus.showLoading(show, mGrid == null || mGrid.isEmpty());
            }
        });
    }

    @Override
    public void clear() {
        if (mGrid != null) {
            mGrid.clear();
        }
    }

    private void updateHeader(VideoGroup group) {
        if (mHeader == null) {
            return;
        }

        Video channel = mPresenter.getChannel();
        String title = null;

        if (channel != null) {
            title = Helpers.firstNonNull(channel.getTitle(), channel.getAuthor());
        }

        if (title == null && group != null) {
            title = group.getTitle();
        }

        mHeader.setTitle(title != null ? title : "", channel != null ? channel.subscriberCount : null);
    }
}
