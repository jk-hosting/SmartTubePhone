package com.jk.smarttubephone.ui.dialog;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.widget.Images;
import com.liskovsoft.mediaserviceinterfaces.data.CommentGroup;
import com.liskovsoft.mediaserviceinterfaces.data.CommentItem;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.CommentsReceiver;

import java.util.ArrayList;
import java.util.List;

/**
 * Comments list driven by the shared CommentsReceiver: pages in as you scroll, a tap opens the
 * replies, the thumb (or a long press) likes. Keeps a backup so reopening restores the list.
 */
class CommentsPage extends AppDialogFragment.Page {
    private final CommentsReceiver mReceiver;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final List<CommentItem> mItems = new ArrayList<>();
    private CommentGroup mCurrentGroup;
    private RecyclerView mList;
    private LinearLayoutManager mLayoutManager;
    private Adapter mAdapter;
    private TextView mMessage;
    private boolean mLoadingMore;

    private static class Backup implements CommentsReceiver.Backup {
        final List<CommentItem> items;
        final CommentGroup group;
        final int position;

        Backup(List<CommentItem> items, CommentGroup group, int position) {
            this.items = items;
            this.group = group;
            this.position = position;
        }
    }

    CommentsPage(CommentsReceiver receiver, CharSequence title) {
        mReceiver = receiver;
        this.title = title;
        tall = true;
    }

    @Override
    View create(Context context) {
        FrameLayout root = new FrameLayout(context);

        mList = new RecyclerView(context);
        mLayoutManager = new LinearLayoutManager(context);
        mList.setLayoutManager(mLayoutManager);
        mAdapter = new Adapter();
        mList.setAdapter(mAdapter);
        mList.setClipToPadding(false);
        mList.setPadding(0, 0, 0, Ui.dp(context, 16));
        mList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                checkLoadMore();
            }
        });
        root.addView(mList, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mMessage = Ui.text(context, "", 15, Ui.SUB, false);
        mMessage.setGravity(Gravity.CENTER);
        mMessage.setPadding(Ui.dp(context, 24), Ui.dp(context, 24), Ui.dp(context, 24), Ui.dp(context, 24));
        root.addView(mMessage, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        if (mReceiver != null) {
            showMessage(mReceiver.getLoadingMessage());
            mReceiver.setCallback(new CommentsReceiver.Callback() {
                @Override
                public void onCommentGroup(CommentGroup commentGroup) {
                    mHandler.post(() -> addGroup(commentGroup));
                }

                @Override
                public void onBackup(CommentsReceiver.Backup backup) {
                    mHandler.post(() -> restore(backup));
                }

                @Override
                public void onSync(CommentItem commentItem) {
                    mHandler.post(() -> sync(commentItem));
                }
            });
            mReceiver.onStart();
        }

        return root;
    }

    @Override
    void destroy() {
        mHandler.removeCallbacksAndMessages(null);
        if (mReceiver != null) {
            int position = mLayoutManager != null ? mLayoutManager.findFirstVisibleItemPosition() : 0;
            mReceiver.onFinish(new Backup(new ArrayList<>(mItems), mCurrentGroup, Math.max(position, 0)));
        }
    }

    private void addGroup(CommentGroup group) {
        mLoadingMore = false;

        if (group == null || group.getComments() == null) {
            if (mItems.isEmpty() && mReceiver != null) {
                showMessage(mReceiver.getErrorMessage());
            }
            return;
        }

        int start = mItems.size();
        for (CommentItem item : group.getComments()) {
            if (item != null && !TextUtils.isEmpty(item.getMessage())) {
                mItems.add(item);
            }
        }
        mAdapter.notifyItemRangeInserted(start, mItems.size() - start);
        mCurrentGroup = group;

        if (mItems.isEmpty()) {
            showMessage(mReceiver != null ? mReceiver.getErrorMessage() : null);
        } else {
            showMessage(null);
        }

        // Short reply lists that can continue don't scroll, so ask for more right away
        if (mItems.size() <= 10 && group.getNextCommentsKey() != null && mReceiver != null) {
            mLoadingMore = true;
            mReceiver.onLoadMore(group);
        }
    }

    private void restore(CommentsReceiver.Backup backup) {
        if (!(backup instanceof Backup)) {
            return;
        }
        Backup data = (Backup) backup;
        mItems.clear();
        mItems.addAll(data.items);
        mCurrentGroup = data.group;
        mAdapter.notifyDataSetChanged();
        showMessage(mItems.isEmpty() && mReceiver != null ? mReceiver.getErrorMessage() : null);
        if (data.position > 0 && data.position < mItems.size()) {
            mList.scrollToPosition(data.position);
        }
    }

    private void sync(CommentItem item) {
        if (item == null) {
            return;
        }
        for (int i = 0; i < mItems.size(); i++) {
            if (Helpers.equals(mItems.get(i).getId(), item.getId())) {
                mItems.set(i, item);
                mAdapter.notifyItemChanged(i);
                return;
            }
        }
    }

    private void checkLoadMore() {
        if (mLoadingMore || mCurrentGroup == null || mCurrentGroup.getNextCommentsKey() == null || mReceiver == null) {
            return;
        }
        int last = mLayoutManager.findLastVisibleItemPosition();
        if (last != RecyclerView.NO_POSITION && last >= mItems.size() - 5) {
            mLoadingMore = true;
            mReceiver.onLoadMore(mCurrentGroup);
        }
    }

    private void showMessage(CharSequence message) {
        if (mMessage == null) {
            return;
        }
        mMessage.setText(message);
        mMessage.setVisibility(TextUtils.isEmpty(message) ? View.GONE : View.VISIBLE);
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
        final TextView header;
        final TextView message;
        final TextView likes;
        final TextView replies;

        Holder(Context context) {
            super(new LinearLayout(context));
            LinearLayout root = (LinearLayout) itemView;
            root.setOrientation(LinearLayout.HORIZONTAL);
            root.setPadding(Ui.dp(context, 18), Ui.dp(context, 12), Ui.dp(context, 18), Ui.dp(context, 10));
            root.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            root.setForeground(Ui.ripple(0));

            avatar = new ImageView(context);
            Ui.circleClip(avatar);
            LinearLayout.LayoutParams avatarLp = new LinearLayout.LayoutParams(Ui.dp(context, 36), Ui.dp(context, 36));
            avatarLp.rightMargin = Ui.dp(context, 12);
            root.addView(avatar, avatarLp);

            LinearLayout column = new LinearLayout(context);
            column.setOrientation(LinearLayout.VERTICAL);
            header = Ui.lines(Ui.text(context, "", 13, Ui.SUB, true), 1);
            message = Ui.text(context, "", 15, Ui.TEXT, false);
            message.setPadding(0, Ui.dp(context, 3), 0, 0);
            column.addView(header);
            column.addView(message);

            LinearLayout footer = new LinearLayout(context);
            footer.setOrientation(LinearLayout.HORIZONTAL);
            footer.setGravity(Gravity.CENTER_VERTICAL);
            footer.setPadding(0, Ui.dp(context, 6), 0, 0);
            likes = Ui.text(context, "", 13, Ui.SUB, true);
            likes.setGravity(Gravity.CENTER_VERTICAL);
            likes.setPadding(0, Ui.dp(context, 4), Ui.dp(context, 14), Ui.dp(context, 4));
            footer.addView(likes, Ui.wrap());
            replies = Ui.text(context, "", 13, Ui.ACCENT, true);
            replies.setPadding(0, Ui.dp(context, 4), 0, Ui.dp(context, 4));
            footer.addView(replies, Ui.wrap());
            column.addView(footer);

            root.addView(column, Ui.weight());
        }

        void bind(final CommentItem item) {
            Context context = itemView.getContext();
            Images.loadCircle(avatar, item.getAuthorPhoto());

            String headerText = item.getAuthorName();
            if (!TextUtils.isEmpty(item.getPublishedDate())) {
                headerText = (headerText != null ? headerText + "  •  " : "") + item.getPublishedDate();
            }
            header.setText(headerText);
            message.setText(item.getMessage());

            android.graphics.drawable.Drawable thumb = context.getDrawable(R.drawable.stp_ic_like);
            if (thumb != null) {
                thumb = thumb.mutate();
                int size = Ui.dp(context, 15);
                thumb.setBounds(0, 0, size, size);
                thumb.setTint(item.isLiked() ? Ui.ACCENT : Ui.SUB);
                likes.setCompoundDrawables(thumb, null, null, null);
                likes.setCompoundDrawablePadding(Ui.dp(context, 6));
            }
            likes.setText(item.getLikeCount() != null ? item.getLikeCount() : "");
            likes.setTextColor(item.isLiked() ? Ui.ACCENT : Ui.SUB);
            likes.setOnClickListener(v -> {
                if (mReceiver != null) {
                    mReceiver.onCommentLongClicked(item);
                }
            });

            String replyCount = item.getReplyCount();
            boolean hasReplies = !TextUtils.isEmpty(replyCount) && item.getNestedCommentsKey() != null;
            replies.setText(hasReplies ? replyCount : null);
            replies.setVisibility(hasReplies ? View.VISIBLE : View.GONE);

            itemView.setOnClickListener(v -> {
                if (mReceiver != null) {
                    mReceiver.onCommentClicked(item);
                }
            });
            itemView.setOnLongClickListener(v -> {
                if (mReceiver != null) {
                    mReceiver.onCommentLongClicked(item);
                }
                return true;
            });
        }
    }
}
