package com.jk.smarttubephone.ui.widget;

import android.content.Context;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jk.smarttubephone.ui.Ui;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * Vertical list of titled, horizontally scrolling rows (YouTube "shelves"), fed with VideoGroups the
 * way the TV app's rows fragment is: groups are matched to rows by id, positioned by group position.
 */
public class RowsView extends ScrollView {
    public interface Listener extends VideoAdapter.Listener {
        void onScrollEnd(Video lastItem);
    }

    public static class Row {
        public final int id;
        final View view;
        final TextView title;
        final RecyclerView list;
        public final VideoAdapter adapter;
        int requestedAtSize = -1;

        Row(int id, View view, TextView title, RecyclerView list, VideoAdapter adapter) {
            this.id = id;
            this.view = view;
            this.title = title;
            this.list = list;
            this.adapter = adapter;
        }
    }

    private final LinearLayout mColumn;
    private final List<Row> mRows = new ArrayList<>();
    private final RecyclerView.RecycledViewPool mPool = new RecyclerView.RecycledViewPool();
    private final Listener mListener;
    private View mHeader;
    private View mFooter;

    public RowsView(Context context, Listener listener) {
        super(context);
        mListener = listener;
        setFillViewport(true);
        setClipToPadding(false);
        mColumn = new LinearLayout(context);
        mColumn.setOrientation(LinearLayout.VERTICAL);
        mColumn.setPadding(0, Ui.dp(context, 4), 0, Ui.dp(context, 24));
        addView(mColumn, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mPool.setMaxRecycledViews(VideoCards.TYPE_VIDEO, 24);
    }

    public LinearLayout getColumn() {
        return mColumn;
    }

    /** A view kept above all rows (survives clear()). */
    public void setHeader(View header) {
        if (mHeader != null) {
            mColumn.removeView(mHeader);
        }
        mHeader = header;
        if (header != null) {
            mColumn.addView(header, 0, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    /** A view kept below all rows (survives clear()). */
    public void setFooter(View footer) {
        if (mFooter != null) {
            mColumn.removeView(mFooter);
        }
        mFooter = footer;
        if (footer != null) {
            mColumn.addView(footer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    public List<Row> getRows() {
        return mRows;
    }

    public boolean isEmpty() {
        return mRows.isEmpty();
    }

    public void clear() {
        for (Row row : mRows) {
            mColumn.removeView(row.view);
        }
        mRows.clear();
    }

    public Row findRow(int id) {
        for (Row row : mRows) {
            if (row.id == id) {
                return row;
            }
        }
        return null;
    }

    public int indexOfRow(int id) {
        for (int i = 0; i < mRows.size(); i++) {
            if (mRows.get(i).id == id) {
                return i;
            }
        }
        return -1;
    }

    public void removeRow(int id) {
        Row row = findRow(id);
        if (row != null) {
            mColumn.removeView(row.view);
            mRows.remove(row);
        }
    }

    public void apply(VideoGroup group) {
        if (group == null) {
            return;
        }

        int action = group.getAction();

        if (action == VideoGroup.ACTION_REPLACE) {
            if (group.getPosition() == -1) {
                clear();
            } else {
                Row row = findRow(group.getId());
                if (row != null) {
                    row.adapter.clear();
                    row.requestedAtSize = -1;
                    if (!group.isEmpty()) {
                        row.adapter.add(group);
                    }
                    return;
                }
            }
        } else if (action == VideoGroup.ACTION_REMOVE || action == VideoGroup.ACTION_REMOVE_AUTHOR || action == VideoGroup.ACTION_SYNC) {
            Row row = findRow(group.getId());
            List<Row> targets = new ArrayList<>();
            if (row != null) {
                targets.add(row);
            } else {
                targets.addAll(mRows);
            }
            for (Row target : targets) {
                if (action == VideoGroup.ACTION_REMOVE) {
                    target.adapter.remove(group);
                } else if (action == VideoGroup.ACTION_REMOVE_AUTHOR) {
                    target.adapter.removeAuthor(group);
                } else {
                    target.adapter.sync(group);
                }
                if (target.adapter.isEmpty() && action != VideoGroup.ACTION_SYNC) {
                    removeRow(target.id);
                }
            }
            return;
        }

        if (group.isEmpty()) {
            return;
        }

        addGroup(group);
    }

    /** Replaces the content of the row with this group's id. Returns false when there's no such row. */
    public boolean replaceGroup(VideoGroup group) {
        Row row = group != null ? findRow(group.getId()) : null;
        if (row == null) {
            return false;
        }
        row.adapter.clear();
        row.requestedAtSize = -1;
        if (!group.isEmpty()) {
            row.adapter.add(group);
        }
        return true;
    }

    /** Adds a group to the row with its id (a continuation), creating the row if needed. */
    public void addGroup(VideoGroup group) {
        if (group == null || group.isEmpty()) {
            return;
        }

        Row row = findRow(group.getId());

        if (row == null) {
            row = createRow(group);
            int position = group.getPosition();
            int rowIndex = position < 0 || position > mRows.size() ? mRows.size() : position;
            mRows.add(rowIndex, row);
            int childIndex = (mHeader != null ? 1 : 0) + rowIndex;
            mColumn.addView(row.view, Math.min(childIndex, mColumn.getChildCount() - (mFooter != null ? 1 : 0)),
                    new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        row.adapter.add(group);

        final Row target = row;
        post(() -> checkRowEnd(target));
    }

    private Row createRow(VideoGroup group) {
        Context context = getContext();

        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, Ui.dp(context, 12), 0, Ui.dp(context, 10));

        TextView title = Ui.lines(Ui.text(context, group.getTitle(), 18, Ui.TEXT, true), 1);
        title.setPadding(Ui.dp(context, 20), 0, Ui.dp(context, 20), Ui.dp(context, 10));
        title.setVisibility(group.getTitle() == null ? View.GONE : View.VISIBLE);
        box.addView(title, Ui.matchWrap());

        RecyclerView list = new RecyclerView(context);
        list.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        list.setRecycledViewPool(mPool);
        list.setClipToPadding(false);
        list.setPadding(Ui.dp(context, 16), 0, Ui.dp(context, 16), 0);
        list.setItemAnimator(null);
        list.setNestedScrollingEnabled(false);
        final int gap = Ui.dp(context, 12);
        list.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                int position = parent.getChildAdapterPosition(view);
                outRect.left = position > 0 ? gap : 0;
            }
        });

        VideoAdapter adapter = new VideoAdapter(VideoCards.MODE_ROW, mListener);
        adapter.setShortsMode(group.isShorts());
        list.setAdapter(adapter);
        box.addView(list, Ui.matchWrap());

        final Row row = new Row(group.getId(), box, title, list, adapter);

        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                checkRowEnd(row);
            }
        });

        return row;
    }

    private void checkRowEnd(Row row) {
        int count = row.adapter.size();
        if (count == 0 || mListener == null || row.requestedAtSize == count) {
            return;
        }
        LinearLayoutManager lm = (LinearLayoutManager) row.list.getLayoutManager();
        if (lm == null) {
            return;
        }
        int last = lm.findLastVisibleItemPosition();
        if (last != RecyclerView.NO_POSITION && last >= count - 4) {
            row.requestedAtSize = count;
            mListener.onScrollEnd(row.adapter.get(count - 1));
        }
    }

    /** The presenter was busy: allow the row to ask again. */
    public void retryRowEnd(Video lastItem) {
        for (Row row : mRows) {
            if (row.adapter.indexOf(lastItem) != -1) {
                row.requestedAtSize = -1;
                final Row target = row;
                postDelayed(() -> checkRowEnd(target), 700);
                return;
            }
        }
    }

    public void scrollToRow(int index) {
        if (index >= 0 && index < mRows.size()) {
            final View view = mRows.get(index).view;
            post(() -> smoothScrollTo(0, view.getTop()));
        }
    }

    public void scrollRowToItem(Video video) {
        if (video == null) {
            return;
        }
        for (Row row : mRows) {
            int index = row.adapter.indexOf(video);
            if (index == -1) {
                index = row.adapter.indexOfAlt(video);
            }
            if (index != -1) {
                row.list.scrollToPosition(index);
                return;
            }
        }
    }
}
