package com.jk.smarttubephone.ui.playback;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import com.jk.smarttubephone.ui.Ui;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment;

import java.util.List;

/**
 * Touch seek bar: buffered and played progress, coloured segments (SponsorBlock) and a thumb that
 * grows while dragging.
 */
public class SeekBarView extends View {
    public interface Listener {
        void onScrubStart(long positionMs);

        void onScrubMove(long positionMs);

        void onScrubStop(long positionMs, boolean canceled);
    }

    private final Paint mTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBuffered = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mPlayed = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mSegment = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mThumb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mRect = new RectF();
    private final int mTrackHeight;
    private final int mTrackHeightActive;
    private final int mThumbRadius;
    private final int mThumbRadiusActive;
    private final int mSidePadding;
    private long mDurationMs;
    private long mPositionMs;
    private long mBufferedMs;
    private long mScrubMs = -1;
    private boolean mThumbVisible = true;
    private List<SeekBarSegment> mSegments;
    private Listener mListener;

    public SeekBarView(Context context) {
        super(context);
        mTrack.setColor(0x40FFFFFF);
        mBuffered.setColor(0x80FFFFFF);
        mPlayed.setColor(Ui.ACCENT);
        mThumb.setColor(Ui.ACCENT);
        mTrackHeight = Ui.dp(context, 3);
        mTrackHeightActive = Ui.dp(context, 5);
        mThumbRadius = Ui.dp(context, 6);
        mThumbRadiusActive = Ui.dp(context, 9);
        mSidePadding = Ui.dp(context, 12);
    }

    public void setListener(Listener listener) {
        mListener = listener;
    }

    public void setThumbVisible(boolean visible) {
        mThumbVisible = visible;
        invalidate();
    }

    public void setProgress(long positionMs, long bufferedMs, long durationMs) {
        mPositionMs = Math.max(0, positionMs);
        mBufferedMs = Math.max(0, bufferedMs);
        mDurationMs = Math.max(0, durationMs);
        invalidate();
    }

    public void setSegments(List<SeekBarSegment> segments) {
        mSegments = segments;
        invalidate();
    }

    public boolean isScrubbing() {
        return mScrubMs >= 0;
    }

    public long getDurationMs() {
        return mDurationMs;
    }

    /** X coordinate (in this view) of a position, used to place the preview popup. */
    public float positionToX(long positionMs) {
        float width = getWidth() - mSidePadding * 2f;
        if (mDurationMs <= 0 || width <= 0) {
            return mSidePadding;
        }
        return mSidePadding + width * Math.min(1f, positionMs / (float) mDurationMs);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int height = Ui.dp(getContext(), 30);
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float left = mSidePadding;
        float right = getWidth() - mSidePadding;
        float width = right - left;
        float cy = getHeight() / 2f;
        boolean active = isScrubbing();
        float half = (active ? mTrackHeightActive : mTrackHeight) / 2f;

        mRect.set(left, cy - half, right, cy + half);
        canvas.drawRoundRect(mRect, half, half, mTrack);

        if (mDurationMs > 0) {
            float buffered = left + width * Math.min(1f, mBufferedMs / (float) mDurationMs);
            mRect.set(left, cy - half, buffered, cy + half);
            canvas.drawRoundRect(mRect, half, half, mBuffered);

            if (mSegments != null) {
                for (SeekBarSegment segment : mSegments) {
                    if (segment == null) {
                        continue;
                    }
                    mSegment.setColor(segment.color);
                    float start = left + width * clamp(segment.startProgress);
                    float end = left + width * clamp(segment.endProgress);
                    mRect.set(start, cy - half, Math.max(end, start + 2), cy + half);
                    canvas.drawRect(mRect, mSegment);
                }
            }

            long shown = active ? mScrubMs : mPositionMs;
            float played = left + width * Math.min(1f, shown / (float) mDurationMs);
            mRect.set(left, cy - half, played, cy + half);
            canvas.drawRoundRect(mRect, half, half, mPlayed);

            if (mThumbVisible || active) {
                canvas.drawCircle(played, cy, active ? mThumbRadiusActive : mThumbRadius, mThumb);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (mDurationMs <= 0 || !isEnabled()) {
            return false;
        }

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                mScrubMs = xToPosition(event.getX());
                if (mListener != null) {
                    mListener.onScrubStart(mScrubMs);
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (isScrubbing()) {
                    mScrubMs = xToPosition(event.getX());
                    if (mListener != null) {
                        mListener.onScrubMove(mScrubMs);
                    }
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (isScrubbing()) {
                    long position = mScrubMs;
                    boolean canceled = event.getActionMasked() == MotionEvent.ACTION_CANCEL;
                    mScrubMs = -1;
                    if (!canceled) {
                        mPositionMs = position;
                    }
                    if (mListener != null) {
                        mListener.onScrubStop(position, canceled);
                    }
                    invalidate();
                }
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
        }

        return super.onTouchEvent(event);
    }

    private long xToPosition(float x) {
        float width = getWidth() - mSidePadding * 2f;
        if (width <= 0) {
            return 0;
        }
        float fraction = Math.max(0f, Math.min(1f, (x - mSidePadding) / width));
        return (long) (fraction * mDurationMs);
    }

    private static float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
