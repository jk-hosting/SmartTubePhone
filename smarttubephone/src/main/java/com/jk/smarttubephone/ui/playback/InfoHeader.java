package com.jk.smarttubephone.ui.playback;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.widget.ChatListView;
import com.jk.smarttubephone.ui.widget.Images;

/**
 * What sits under the video when held upright: title, channel with subscribe, action pills,
 * and live chat when there is one.
 */
class InfoHeader extends LinearLayout {
    final TextView title;
    final TextView subtitle;
    final LinearLayout channelRow;
    final ImageView channelAvatar;
    final TextView channelName;
    final TextView channelSubs;
    final TextView subscribe;
    final TextView like;
    final TextView dislike;
    final TextView comments;
    final TextView share;
    final TextView save;
    final TextView queue;
    final TextView more;
    final FrameLayout chatBox;
    final ChatListView chat;

    InfoHeader(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setPadding(0, Ui.dp(context, 12), 0, Ui.dp(context, 4));

        title = Ui.lines(Ui.text(context, "", 18, Ui.TEXT, true), 3);
        title.setPadding(Ui.dp(context, 16), 0, Ui.dp(context, 16), 0);
        addView(title, Ui.matchWrap());

        subtitle = Ui.lines(Ui.text(context, "", 13, Ui.SUB, false), 2);
        subtitle.setPadding(Ui.dp(context, 16), Ui.dp(context, 4), Ui.dp(context, 16), 0);
        addView(subtitle, Ui.matchWrap());

        // Channel
        channelRow = new LinearLayout(context);
        channelRow.setOrientation(HORIZONTAL);
        channelRow.setGravity(Gravity.CENTER_VERTICAL);
        channelRow.setPadding(Ui.dp(context, 16), Ui.dp(context, 12), Ui.dp(context, 16), Ui.dp(context, 4));

        channelAvatar = new ImageView(context);
        Ui.circleClip(channelAvatar);
        channelAvatar.setBackground(Ui.circle(Ui.CARD_HI));
        LinearLayout.LayoutParams avatarLp = new LinearLayout.LayoutParams(Ui.dp(context, 40), Ui.dp(context, 40));
        avatarLp.rightMargin = Ui.dp(context, 12);
        channelRow.addView(channelAvatar, avatarLp);

        LinearLayout names = new LinearLayout(context);
        names.setOrientation(VERTICAL);
        channelName = Ui.lines(Ui.text(context, "", 15, Ui.TEXT, true), 1);
        channelSubs = Ui.lines(Ui.text(context, "", 12, Ui.SUB, false), 1);
        names.addView(channelName);
        names.addView(channelSubs);
        channelRow.addView(names, Ui.weight());

        subscribe = Ui.pill(context, context.getString(R.string.action_subscribe));
        channelRow.addView(subscribe, Ui.wrap());
        channelRow.setForeground(Ui.ripple(0));
        channelRow.setClickable(true);

        addView(channelRow, Ui.matchWrap());

        // Action pills
        HorizontalScrollView scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setPadding(Ui.dp(context, 16), Ui.dp(context, 10), Ui.dp(context, 16), Ui.dp(context, 6));
        LinearLayout chips = new LinearLayout(context);
        chips.setOrientation(HORIZONTAL);
        like = addChip(chips, "", R.drawable.stp_ic_like);
        dislike = addChip(chips, "", R.drawable.stp_ic_dislike);
        comments = addChip(chips, context.getString(R.string.stp_comments), R.drawable.stp_ic_comment);
        share = addChip(chips, context.getString(R.string.share_link), R.drawable.action_share);
        save = addChip(chips, context.getString(R.string.action_playlist_add), R.drawable.action_playlist_add);
        queue = addChip(chips, context.getString(R.string.action_playback_queue), R.drawable.action_queue);
        more = addChip(chips, context.getString(R.string.stp_more_actions), R.drawable.stp_ic_more);
        scroll.addView(chips, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(scroll, Ui.matchWrap());

        // Live chat (portrait)
        chatBox = new FrameLayout(context);
        chatBox.setBackground(Ui.round(Ui.CARD, Ui.dp(context, 20)));
        Ui.roundClip(chatBox, Ui.dp(context, 20));
        chat = new ChatListView(context, false);
        chatBox.addView(chat, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        chatBox.setVisibility(GONE);
        LinearLayout.LayoutParams chatLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 300));
        chatLp.setMargins(Ui.dp(context, 12), Ui.dp(context, 8), Ui.dp(context, 12), Ui.dp(context, 4));
        addView(chatBox, chatLp);
    }

    private TextView addChip(LinearLayout chips, String label, int icon) {
        TextView chip = Ui.chip(getContext(), label, icon);
        LinearLayout.LayoutParams lp = Ui.wrap();
        if (chips.getChildCount() > 0) {
            lp.leftMargin = Ui.dp(getContext(), 8);
        }
        chips.addView(chip, lp);
        return chip;
    }

    void setChannel(CharSequence name, CharSequence subs) {
        channelName.setText(name);
        channelSubs.setText(subs);
        channelSubs.setVisibility(TextUtils.isEmpty(subs) ? View.GONE : View.VISIBLE);
    }

    void setChannelIcon(String url) {
        if (url == null) {
            Images.clear(channelAvatar);
            channelAvatar.setImageDrawable(null);
        } else {
            Images.loadCircle(channelAvatar, url);
        }
    }

    void setSubscribed(boolean subscribed) {
        Context context = getContext();
        subscribe.setText(context.getString(subscribed ? R.string.stp_subscribed : R.string.action_subscribe));
        Ui.stylePill(subscribe, !subscribed);
    }

    void setLikeText(String likes) {
        like.setText(TextUtils.isEmpty(likes) ? "" : likes);
        like.setCompoundDrawablePadding(TextUtils.isEmpty(likes) ? 0 : Ui.dp(getContext(), 8));
    }

    void setDislikeText(String dislikes) {
        dislike.setText(TextUtils.isEmpty(dislikes) ? "" : dislikes);
        dislike.setCompoundDrawablePadding(TextUtils.isEmpty(dislikes) ? 0 : Ui.dp(getContext(), 8));
    }
}
