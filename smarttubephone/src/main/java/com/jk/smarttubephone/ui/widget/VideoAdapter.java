package com.jk.smarttubephone.ui.widget;

import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * RecyclerView port of the TV app's VideoGroupObjectAdapter: keeps the order the presenters
 * deliver groups in, continues a group that grows in place, and handles remove/sync actions.
 */
public class VideoAdapter extends RecyclerView.Adapter<VideoCards.Holder> {
    public interface Listener {
        void onVideoClicked(Video video);
        void onVideoLongClicked(Video video);
    }

    private final List<Video> mItems = new ArrayList<>();
    private final List<VideoGroup> mGroups = new ArrayList<>();
    private final Map<VideoGroup, Integer> mAddedCount = new IdentityHashMap<>();
    private final int mMode;
    private final Listener mListener;
    private boolean mShortsMode;
    private int mChannelStyle; // 0 regular cards, 1 tiles, 2 text rows
    private boolean mCompact;

    public VideoAdapter(int mode, Listener listener) {
        mMode = mode;
        mListener = listener;
    }

    public void setShortsMode(boolean shorts) {
        mShortsMode = shorts;
    }

    /** Every item drawn as a channel tile (the Channels section's grid). */
    public void setChannelTiles(boolean tiles) {
        mChannelStyle = tiles ? 1 : 0;
    }

    /** Smaller text for grids with several cards across. */
    public void setCompact(boolean compact) {
        mCompact = compact;
    }

    /** Every item as a plain text row (name only), for the Channels list view. */
    public void setChannelText(boolean text) {
        mChannelStyle = text ? 2 : 0;
    }

    public int getMode() {
        return mMode;
    }

    @Override
    public int getItemViewType(int position) {
        Video video = mItems.get(position);
        if (mChannelStyle == 1) {
            return VideoCards.TYPE_CHANNEL_TILE;
        }
        if (mChannelStyle == 2) {
            return VideoCards.TYPE_CHANNEL_TEXT;
        }
        if (video.isChannel()) {
            return VideoCards.TYPE_CHANNEL;
        }
        // Tall shorts cards only where shorts get their own grid or row. Mixed full-width lists keep
        // every item in the 16:9 card so one short doesn't fill the whole screen.
        if (mShortsMode || (video.isShorts && mMode == VideoCards.MODE_ROW)) {
            return VideoCards.TYPE_SHORT;
        }
        return mCompact && mMode == VideoCards.MODE_GRID ? VideoCards.TYPE_VIDEO_COMPACT : VideoCards.TYPE_VIDEO;
    }

    @NonNull
    @Override
    public VideoCards.Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return VideoCards.create(parent.getContext(), viewType, mMode);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoCards.Holder holder, int position) {
        final Video video = mItems.get(position);
        holder.bind(video);
        holder.itemView.setOnClickListener(v -> {
            if (mListener != null) {
                mListener.onVideoClicked(video);
            }
        });
        holder.itemView.setOnLongClickListener(v -> {
            if (mListener != null) {
                mListener.onVideoLongClicked(video);
            }
            return true;
        });
        if (holder.more != null) {
            holder.more.setOnClickListener(v -> {
                if (mListener != null) {
                    mListener.onVideoLongClicked(video);
                }
            });
        }
    }

    @Override
    public void onViewRecycled(@NonNull VideoCards.Holder holder) {
        holder.recycle();
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    public int size() {
        return mItems.size();
    }

    public boolean isEmpty() {
        return mItems.isEmpty();
    }

    public Video get(int index) {
        if (index < 0 || index >= mItems.size()) {
            return null;
        }
        return mItems.get(index);
    }

    public List<Video> getAll() {
        return mItems;
    }

    public List<VideoGroup> getAllGroups() {
        return mGroups;
    }

    public void add(VideoGroup group) {
        if (group == null || group.getVideos() == null) {
            return;
        }

        List<Video> videos = group.getVideos();
        Integer added = mAddedCount.get(group);
        int start = added != null ? Math.min(added, videos.size()) : 0;
        List<Video> newItems = new ArrayList<>(videos.subList(start, videos.size()));

        if (added == null) {
            mGroups.add(group);
        }
        mAddedCount.put(group, videos.size());

        if (newItems.isEmpty()) {
            return;
        }

        if (group.getAction() == VideoGroup.ACTION_PREPEND) {
            mItems.addAll(0, newItems);
            notifyItemRangeInserted(0, newItems.size());
        } else {
            int begin = mItems.size();
            mItems.addAll(newItems);
            notifyItemRangeInserted(begin, newItems.size());
        }
    }

    /** Compare by reference: the same video may appear more than once. */
    public int indexOf(Video item) {
        for (int i = 0; i < mItems.size(); i++) {
            if (mItems.get(i) == item) {
                return i;
            }
        }
        return -1;
    }

    public int indexOfAlt(Video item) {
        if (item == null) {
            return -1;
        }
        for (int i = 0; i < mItems.size(); i++) {
            if (mItems.get(i).equals(item)) {
                return i;
            }
        }
        return -1;
    }

    public void clear() {
        int count = mItems.size();
        mItems.clear();
        mGroups.clear();
        mAddedCount.clear();
        if (count > 0) {
            notifyItemRangeRemoved(0, count);
        }
    }

    public void remove(VideoGroup group) {
        if (group == null || group.getVideos() == null) {
            return;
        }

        for (Video video : new ArrayList<>(group.getVideos())) {
            while (true) {
                int index = mItems.indexOf(video);
                if (index == -1) {
                    break;
                }
                Video removed = mItems.remove(index);
                notifyItemRemoved(index);
                VideoGroup owner = removed.getGroup();
                if (owner != null) {
                    Integer count = mAddedCount.get(owner);
                    if (count != null && owner.contains(removed)) {
                        owner.remove(removed);
                        mAddedCount.put(owner, Math.max(0, count - 1));
                    }
                }
            }
        }
    }

    public void removeAuthor(VideoGroup group) {
        if (group == null || group.isEmpty()) {
            return;
        }
        String author = group.getVideos().get(0).getAuthor();
        List<Video> sameAuthor = new ArrayList<>();
        for (Video video : mItems) {
            if (Helpers.equals(author, video.getAuthor())) {
                sameAuthor.add(video);
            }
        }
        if (!sameAuthor.isEmpty()) {
            remove(VideoGroup.from(sameAuthor));
        }
    }

    public void sync(VideoGroup group) {
        if (group == null || group.getVideos() == null) {
            return;
        }
        for (Video video : group.getVideos()) {
            for (int i = 0; i < mItems.size(); i++) {
                Video origin = mItems.get(i);
                if (origin.equals(video)) {
                    origin.sync(video);
                    notifyItemChanged(i);
                }
            }
        }
    }

    /** Applies a group the same way TV grids do. Returns true if the group added items. */
    public boolean apply(VideoGroup group) {
        switch (group.getAction()) {
            case VideoGroup.ACTION_REPLACE:
                clear();
                break;
            case VideoGroup.ACTION_REMOVE:
                remove(group);
                return false;
            case VideoGroup.ACTION_REMOVE_AUTHOR:
                removeAuthor(group);
                return false;
            case VideoGroup.ACTION_SYNC:
                sync(group);
                return false;
        }

        if (group.isEmpty()) {
            return false;
        }

        add(group);
        return true;
    }

    public List<Video> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(mItems));
    }
}
