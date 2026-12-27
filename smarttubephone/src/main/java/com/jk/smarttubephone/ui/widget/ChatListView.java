package com.jk.smarttubephone.ui.widget;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jk.smarttubephone.ui.Ui;
import com.liskovsoft.mediaserviceinterfaces.data.ChatItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Live chat messages, newest at the bottom. In overlay mode it sits on top of the video with
 * a translucent card behind each message.
 */
public class ChatListView extends RecyclerView {
    private static final int MAX_ITEMS = 250;
    private final List<ChatItem> mItems = new ArrayList<>();
    private final boolean mOverlay;
    private final LinearLayoutManager mLayoutManager;
    private final Adapter mAdapter = new Adapter();

    public ChatListView(Context context, boolean overlay) {
        super(context);
        mOverlay = overlay;
        mLayoutManager = new LinearLayoutManager(context);
        mLayoutManager.setStackFromEnd(true);
        setLayoutManager(mLayoutManager);
        setAdapter(mAdapter);
        setItemAnimator(null);
        setClipToPadding(false);
        int pad = Ui.dp(context, overlay ? 6 : 12);
        setPadding(pad, pad, pad, pad);
        setVerticalFadingEdgeEnabled(overlay);
        setFadingEdgeLength(Ui.dp(context, 40));
    }

    public void add(ChatItem item) {
        if (item == null || TextUtils.isEmpty(item.getMessage())) {
            return;
        }

        boolean atBottom = !canScrollVertically(1);

        mItems.add(item);
        mAdapter.notifyItemInserted(mItems.size() - 1);

        if (mItems.size() > MAX_ITEMS) {
            int extra = mItems.size() - MAX_ITEMS;
            mItems.subList(0, extra).clear();
            mAdapter.notifyItemRangeRemoved(0, extra);
        }

        if (atBottom || mOverlay) {
            scrollToPosition(mItems.size() - 1);
        }
    }

    public void clear() {
        mItems.clear();
        mAdapter.notifyDataSetChanged();
    }

    @Override
    protected float getTopFadingEdgeStrength() {
        return mOverlay ? 1f : 0f;
    }

    @Override
    protected float getBottomFadingEdgeStrength() {
        return 0f;
    }

    private class Adapter extends RecyclerView.Adapter<Holder> {
        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(parent.getContext());
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            holder.bind(mItems.get(position));
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }
    }

    private class Holder extends RecyclerView.ViewHolder {
        final ImageView avatar;
        final TextView text;

        Holder(Context context) {
            super(new LinearLayout(context));
            LinearLayout root = (LinearLayout) itemView;
            root.setOrientation(LinearLayout.HORIZONTAL);
            root.setGravity(Gravity.TOP);
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(context, mOverlay ? 4 : 8);
            root.setLayoutParams(lp);
            if (mOverlay) {
                root.setBackground(Ui.round(0x99000000, Ui.dp(context, 12)));
                root.setPadding(Ui.dp(context, 8), Ui.dp(context, 6), Ui.dp(context, 10), Ui.dp(context, 6));
            }

            avatar = new ImageView(context);
            Ui.circleClip(avatar);
            int size = Ui.dp(context, mOverlay ? 20 : 28);
            LinearLayout.LayoutParams avatarLp = new LinearLayout.LayoutParams(size, size);
            avatarLp.rightMargin = Ui.dp(context, 8);
            root.addView(avatar, avatarLp);

            text = Ui.text(context, "", mOverlay ? 13 : 15, Ui.TEXT, false);
            root.addView(text, Ui.weight());
        }

        void bind(ChatItem item) {
            Images.loadCircle(avatar, item.getAuthorPhoto());
            SpannableStringBuilder builder = new SpannableStringBuilder();
            String author = item.getAuthorName();
            if (!TextUtils.isEmpty(author)) {
                builder.append(author);
                builder.setSpan(new StyleSpan(Typeface.BOLD), 0, author.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                builder.setSpan(new ForegroundColorSpan(Ui.SUB), 0, author.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                builder.append("  ");
            }
            builder.append(item.getMessage());
            text.setText(builder);
        }
    }
}
