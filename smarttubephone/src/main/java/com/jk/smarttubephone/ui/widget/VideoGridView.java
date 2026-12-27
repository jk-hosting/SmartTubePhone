package com.jk.smarttubephone.ui.widget;

import android.content.Context;
import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jk.smarttubephone.ui.Ui;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;

/**
 * Vertical grid of video cards. One column on a phone held upright, more when there's room.
 */
public class VideoGridView extends RecyclerView {
    public interface Listener extends VideoAdapter.Listener {
        void onScrollEnd(Video lastItem);
    }

    private final VideoAdapter mAdapter;
    private final GridLayoutManager mLayoutManager;
    private final Listener mListener;
    private int mMinCardWidthDp;
    private int mRequestedAtSize = -1;
    private ItemDecoration mSpacing;
    private int mTileColumns;

    public VideoGridView(Context context, Listener listener) {
        super(context);
        mListener = listener;
        mAdapter = new VideoAdapter(VideoCards.MODE_GRID, listener);
        mLayoutManager = new GridLayoutManager(context, 1);
        mMinCardWidthDp = 320;
        setLayoutManager(mLayoutManager);
        setAdapter(mAdapter);
        setClipToPadding(false);
        int side = Ui.dp(context, 16);
        setPadding(side, Ui.dp(context, 8), side, Ui.dp(context, 24));
        setItemAnimator(null);
        mSpacing = new Spacing(Ui.dp(context, 12), Ui.dp(context, 18));
        addItemDecoration(mSpacing);
        addOnScrollListener(new OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                checkScrollEnd();
            }
        });
    }

    public VideoAdapter getVideoAdapter() {
        return mAdapter;
    }

    public void setShorts(boolean shorts) {
        mAdapter.setShortsMode(shorts);
        mMinCardWidthDp = shorts ? 160 : 320;
        updateSpans(getWidth());
    }

    /** A dense grid of channel tiles (avatar + name) instead of video cards. */
    public void setChannelTiles(boolean tiles) {
        setChannelLayout(tiles ? 4 : 0);
    }

    /**
     * Channel lists: 0 = one row per channel, 2..4 = tiles that many across a phone screen
     * (wider screens get proportionally more).
     */
    public void setChannelLayout(int columns) {
        boolean tiles = columns > 0;
        if (tiles) {
            mAdapter.setChannelTiles(true);
        } else {
            mAdapter.setChannelText(true);
        }
        mTileColumns = columns;
        mMinCardWidthDp = tiles ? 88 : 320;
        removeItemDecoration(mSpacing);
        mSpacing = tiles ? new Spacing(Ui.dp(getContext(), 10), Ui.dp(getContext(), 10)) :
                new Spacing(Ui.dp(getContext(), 24), 0);
        addItemDecoration(mSpacing);
        updateSpans(getWidth());
        mAdapter.notifyDataSetChanged(); // the card type changed
    }

    /** Video grids: cards this many across a phone screen (wider screens get proportionally more). */
    public void setColumns(int columns) {
        mTileColumns = Math.max(0, columns);
        mAdapter.setCompact(columns >= 2);
        updateSpans(getWidth());
        mAdapter.notifyDataSetChanged(); // card size changed
    }

    public void apply(VideoGroup group) {
        if (mAdapter.apply(group)) {
            post(this::checkScrollEnd);
        }
        if (group.getAction() == VideoGroup.ACTION_REPLACE) {
            mRequestedAtSize = -1;
            scrollToPosition(0);
        }
    }

    /** Adds a group's items as they are (no REPLACE/REMOVE handling). */
    public void addGroup(VideoGroup group) {
        if (group == null || group.isEmpty()) {
            return;
        }
        mAdapter.add(group);
        post(this::checkScrollEnd);
    }

    public void clear() {
        mAdapter.clear();
        mRequestedAtSize = -1;
    }

    public boolean isEmpty() {
        return mAdapter.isEmpty();
    }

    public void scrollToIndex(int index) {
        if (index >= 0 && index < mAdapter.size()) {
            scrollToPosition(index);
        }
    }

    public boolean selectItem(Video video) {
        int index = mAdapter.indexOfAlt(video);
        if (index != -1) {
            scrollToPosition(index);
            return true;
        }
        return false;
    }

    /** Asks the presenter for more items once the user nears the end (or the grid isn't filled yet). */
    public void checkScrollEnd() {
        int count = mAdapter.size();
        if (count == 0 || mListener == null || mRequestedAtSize == count) {
            return;
        }
        int last = mLayoutManager.findLastVisibleItemPosition();
        int threshold = Math.max(4, mLayoutManager.getSpanCount() * 4);
        if (last == NO_POSITION || last >= count - threshold) {
            mRequestedAtSize = count;
            mListener.onScrollEnd(mAdapter.get(count - 1));
        }
    }

    /** The presenter was busy: forget the last request and look again shortly. */
    public void retryScrollEndLater() {
        mRequestedAtSize = -1;
        postDelayed(this::checkScrollEnd, 700);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w != oldw) {
            updateSpans(w);
        }
    }

    private void updateSpans(int widthPx) {
        if (widthPx <= 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        float usable = (widthPx - getPaddingLeft() - getPaddingRight()) / density;
        int spans = Math.max(1, (int) (usable / mMinCardWidthDp));
        if (mTileColumns > 0) {
            // The chosen count fits a phone (~380dp of cards); scale it up for wider screens
            spans = Math.max(mTileColumns, Math.round(mTileColumns * usable / 380f));
        }
        if (mAdapter.getMode() == VideoCards.MODE_GRID && spans != mLayoutManager.getSpanCount()) {
            mLayoutManager.setSpanCount(spans);
            invalidateItemDecorations();
        }
    }

    /** Even gaps between cells, none at the outer edges (the padding handles those). */
    static class Spacing extends ItemDecoration {
        private final int mHorizontal;
        private final int mVertical;

        Spacing(int horizontal, int vertical) {
            mHorizontal = horizontal;
            mVertical = vertical;
        }

        @Override
        public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull State state) {
            int position = parent.getChildAdapterPosition(view);
            if (position == NO_POSITION || !(parent.getLayoutManager() instanceof GridLayoutManager)) {
                return;
            }
            int spans = ((GridLayoutManager) parent.getLayoutManager()).getSpanCount();
            int column = position % spans;
            outRect.left = column * mHorizontal / spans;
            outRect.right = mHorizontal - (column + 1) * mHorizontal / spans;
            outRect.top = position < spans ? 0 : mVertical;
        }
    }
}
