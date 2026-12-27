package com.jk.smarttubephone.ui.playback;

import android.content.Context;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

import com.jk.smarttubephone.ui.Ui;

/**
 * Touch gestures on the video: tap toggles the controls, double tap seeks (left/right) or toggles
 * playback (centre), further quick taps keep seeking, vertical swipes open/close panels.
 * A vertical drag that starts at the left or right edge can be taken as a level change
 * (brightness, volume) instead of a swipe.
 */
class PlayerGestures {
    interface Listener {
        void onSingleTap();

        void onDoubleTap(float x, float width);

        void onSwipeUp();

        void onSwipeDown();

        /** A vertical drag starts on a side: true takes it as a level change. */
        boolean onLevelStart(boolean right);

        /** @param delta how far the finger moved, as a share of the height (up is positive) */
        void onLevelChange(float delta);

        void onLevelEnd();
    }

    private static final long SEEK_CHAIN_MS = 700;
    /** Share of the width on each side where a drag sets a level. */
    private static final float LEVEL_EDGE = 0.2f;
    private static final int LEVEL_UNDECIDED = 0;
    private static final int LEVEL_ACTIVE = 1;
    private static final int LEVEL_DONE = 2; // ended by a second finger: still not a swipe
    private static final int LEVEL_NO = 3;
    private final GestureDetector mDetector;
    private final Listener mListener;
    private final int mSwipeDistance;
    private final int mTouchSlop;
    private final int mEdgeMargin;
    private float mWidth;
    private float mHeight;
    private long mLastSeekTapMs;
    private float mDownX;
    private float mDownY;
    private float mLastY;
    private boolean mDoubleTapped;
    private int mLevel;

    PlayerGestures(Context context, Listener listener) {
        mListener = listener;
        mSwipeDistance = Ui.dp(context, 64);
        mTouchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        mEdgeMargin = Ui.dp(context, 40);
        mDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                // Keep seeking while the user keeps tapping on the side
                if (isSeekChain() && isSide(e.getX())) {
                    mLastSeekTapMs = SystemClock.uptimeMillis();
                    mListener.onDoubleTap(e.getX(), mWidth);
                    return true;
                }
                return false;
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (isSeekChain()) {
                    return true;
                }
                mListener.onSingleTap();
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                mDoubleTapped = true;
                if (isSeekChain()) {
                    // The chain already handled the first tap of this pair
                    mLastSeekTapMs = SystemClock.uptimeMillis();
                    if (isSide(e.getX())) {
                        mListener.onDoubleTap(e.getX(), mWidth);
                    }
                    return true;
                }
                if (isSide(e.getX())) {
                    mLastSeekTapMs = SystemClock.uptimeMillis();
                }
                mListener.onDoubleTap(e.getX(), mWidth);
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (mLevel == LEVEL_ACTIVE || mLevel == LEVEL_DONE) {
                    return true; // the drag was a level change
                }
                if (e1 == null || e2 == null) {
                    return false;
                }
                float dy = e2.getY() - e1.getY();
                float dx = e2.getX() - e1.getX();
                if (Math.abs(dy) > mSwipeDistance && Math.abs(dy) > Math.abs(dx) * 1.5f) {
                    if (dy < 0) {
                        mListener.onSwipeUp();
                    } else {
                        mListener.onSwipeDown();
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private boolean isSeekChain() {
        return SystemClock.uptimeMillis() - mLastSeekTapMs < SEEK_CHAIN_MS;
    }

    private boolean isSide(float x) {
        return x < mWidth * 0.38f || x > mWidth * 0.62f;
    }

    boolean onTouchEvent(MotionEvent event, float width, float height) {
        mWidth = width;
        mHeight = height;

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mDownX = event.getX();
                mDownY = event.getY();
                mLastY = mDownY;
                mDoubleTapped = false;
                mLevel = LEVEL_UNDECIDED;
                break;
            case MotionEvent.ACTION_MOVE:
                trackLevel(event);
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                endLevel(); // a second finger: not a level drag
                break;
        }

        boolean handled = mDetector.onTouchEvent(event);

        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            endLevel();
        }
        return handled;
    }

    /**
     * Tracked here rather than in onScroll, which the detector skips after a long press.
     * Decided once per gesture, when the finger leaves the touch slop.
     */
    private void trackLevel(MotionEvent event) {
        float y = event.getY();
        if (mLevel == LEVEL_UNDECIDED) {
            float dx = event.getX() - mDownX;
            float dy = y - mDownY;
            if (Math.hypot(dx, dy) <= mTouchSlop) {
                return;
            }
            boolean right = mDownX > mWidth / 2f;
            mLevel = isLevelStart(dx, dy) && mListener.onLevelStart(right) ? LEVEL_ACTIVE : LEVEL_NO;
        }
        if (mLevel == LEVEL_ACTIVE && mHeight > 0) {
            mListener.onLevelChange((mLastY - y) / mHeight);
        }
        mLastY = y;
    }

    /** Mostly vertical, from the left or right edge and away from the system bars at the top and bottom. */
    private boolean isLevelStart(float dx, float dy) {
        boolean side = mDownX < mWidth * LEVEL_EDGE || mDownX > mWidth * (1 - LEVEL_EDGE);
        boolean awayFromEdges = mDownY > mEdgeMargin && mDownY < mHeight - mEdgeMargin;
        return side && awayFromEdges && !mDoubleTapped && Math.abs(dy) > Math.abs(dx);
    }

    private void endLevel() {
        if (mLevel == LEVEL_ACTIVE) {
            mListener.onLevelEnd();
            mLevel = LEVEL_DONE;
        } else if (mLevel == LEVEL_UNDECIDED) {
            mLevel = LEVEL_NO;
        }
    }
}
