package com.jk.smarttubephone.ui.playback;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.mediaserviceinterfaces.MediaItemService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemStoryboard;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemStoryboard.Size;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import io.reactivex.Observable;
import io.reactivex.disposables.Disposable;

/**
 * Seek preview thumbnails from YouTube's storyboard sprites (port of the TV app's manager).
 */
class StoryboardManager {
    private static final String TAG = StoryboardManager.class.getSimpleName();
    private final Context mContext;
    private final MediaItemService mMediaItemService;
    private MediaItemStoryboard mStoryboard;
    private Disposable mAction;
    private int mPreloadedGroup = -1;

    interface Callback {
        void onBitmapLoaded(Bitmap bitmap);
    }

    StoryboardManager(Context context) {
        mContext = context.getApplicationContext();
        mMediaItemService = YouTubeServiceManager.instance().getMediaItemService();
    }

    void init(Video video) {
        mStoryboard = null;
        mPreloadedGroup = -1;
        RxHelper.disposeActions(mAction);

        if (video == null || video.isUpcoming || video.videoId == null) {
            return;
        }

        Observable<MediaItemStoryboard> observable = video.mediaItem != null ?
                mMediaItemService.getStoryboardObserve(video.mediaItem) :
                mMediaItemService.getStoryboardObserve(video.videoId);

        mAction = observable.subscribe(
                storyboard -> mStoryboard = storyboard,
                error -> Log.e(TAG, "Storyboard error: %s", error.getMessage())
        );
    }

    void release() {
        RxHelper.disposeActions(mAction);
        mStoryboard = null;
    }

    boolean isReady() {
        return mStoryboard != null && mStoryboard.getGroupDurationMS() > 0 && mStoryboard.getGroupSize() != null;
    }

    void load(long positionMs, final Callback callback) {
        if (!isReady()) {
            return;
        }

        int groupDuration = mStoryboard.getGroupDurationMS();
        int groupNum = (int) (positionMs / groupDuration);
        long posInGroup = positionMs % groupDuration;
        Size size = mStoryboard.getGroupSize();

        ThumbnailTransformation transformation = new ThumbnailTransformation(
                posInGroup, size.getWidth(), size.getHeight(), size.getRowCount(), size.getColCount(), size.getDurationEachMS());

        Glide.with(mContext)
                .asBitmap()
                .load(mStoryboard.getGroupUrl(groupNum))
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .override(Target.SIZE_ORIGINAL, Target.SIZE_ORIGINAL)
                .transform(transformation)
                .into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        callback.onBitmapLoaded(resource);
                    }

                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {
                        // NOP
                    }
                });

        if (groupNum != mPreloadedGroup) {
            mPreloadedGroup = groupNum;
            Glide.with(mContext).load(mStoryboard.getGroupUrl(groupNum + 1)).diskCacheStrategy(DiskCacheStrategy.ALL).preload();
            if (groupNum > 0) {
                Glide.with(mContext).load(mStoryboard.getGroupUrl(groupNum - 1)).diskCacheStrategy(DiskCacheStrategy.ALL).preload();
            }
        }
    }
}
