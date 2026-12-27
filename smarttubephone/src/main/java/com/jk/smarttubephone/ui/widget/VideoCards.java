package com.jk.smarttubephone.ui.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.utils.ClickbaitRemover;

/**
 * Card layouts for videos, shorts and channels, in two flavours: full-width grid cards and
 * fixed-width cards for horizontal rows.
 */
public final class VideoCards {
    public static final int MODE_GRID = 0;
    public static final int MODE_ROW = 1;

    public static final int TYPE_VIDEO = 0;
    public static final int TYPE_SHORT = 1;
    public static final int TYPE_CHANNEL = 2;
    /** A channel as a square tile for channel grids (avatar over the name). */
    public static final int TYPE_CHANNEL_TILE = 3;
    /** A channel as a plain text row (Channels list view). */
    public static final int TYPE_CHANNEL_TEXT = 4;
    /** A video card for grids with several columns: smaller text. */
    public static final int TYPE_VIDEO_COMPACT = 5;

    public static final int ROW_VIDEO_WIDTH_DP = 264;
    public static final int ROW_SHORT_WIDTH_DP = 148;
    public static final int ROW_CHANNEL_WIDTH_DP = 104;

    private VideoCards() {
    }

    public static Holder create(Context context, int type, int mode) {
        switch (type) {
            case TYPE_SHORT:
                return createShort(context, mode);
            case TYPE_CHANNEL:
                return mode == MODE_ROW ? createChannelTile(context) : createChannelRow(context);
            case TYPE_CHANNEL_TILE:
                return createChannelGridTile(context);
            case TYPE_CHANNEL_TEXT:
                return createChannelText(context);
            case TYPE_VIDEO_COMPACT:
                return createVideo(context, mode, true);
            default:
                return createVideo(context, mode, false);
        }
    }

    private static Holder createVideo(Context context, int mode, boolean compact) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        int width = mode == MODE_ROW ? Ui.dp(context, ROW_VIDEO_WIDTH_DP) : ViewGroup.LayoutParams.MATCH_PARENT;
        root.setLayoutParams(new RecyclerView.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.setForeground(Ui.ripple(Ui.dp(context, 16)));

        AspectFrame thumbFrame = new AspectFrame(context, 16f / 9f);
        thumbFrame.setBackground(Ui.round(Ui.CARD_HI, Ui.dp(context, 16)));
        Ui.roundClip(thumbFrame, Ui.dp(context, mode == MODE_ROW ? 14 : 16));

        ImageView thumb = new ImageView(context);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumbFrame.addView(thumb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView badge = createBadge(context);
        FrameLayout.LayoutParams badgeLp = Ui.frame(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        badgeLp.setMargins(0, 0, Ui.dp(context, 8), Ui.dp(context, 9));
        thumbFrame.addView(badge, badgeLp);

        ProgressLine progress = new ProgressLine(context);
        thumbFrame.addView(progress, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 3), Gravity.BOTTOM));

        root.addView(thumbFrame, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout textRow = new LinearLayout(context);
        textRow.setOrientation(LinearLayout.HORIZONTAL);
        textRow.setPadding(Ui.dp(context, 2), Ui.dp(context, 10), 0, Ui.dp(context, 4));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = Ui.lines(Ui.text(context, "", compact ? 13 : mode == MODE_ROW ? 14 : 15, Ui.TEXT, true), 2);
        TextView subtitle = Ui.lines(Ui.text(context, "", compact ? 11 : 13, Ui.SUB, false), 2);
        subtitle.setPadding(0, Ui.dp(context, 3), 0, 0);
        texts.addView(title);
        texts.addView(subtitle);
        textRow.addView(texts, Ui.weight());

        ImageView more = new ImageView(context);
        more.setImageResource(R.drawable.stp_ic_more);
        more.setImageTintList(ColorStateList.valueOf(Ui.SUB));
        more.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        more.setForeground(Ui.rippleCircle());
        LinearLayout.LayoutParams moreLp = new LinearLayout.LayoutParams(Ui.dp(context, 32), Ui.dp(context, 32));
        moreLp.topMargin = -Ui.dp(context, 4);
        textRow.addView(more, moreLp);

        root.addView(textRow, Ui.matchWrap());

        Holder holder = new Holder(root, TYPE_VIDEO);
        holder.thumb = thumb;
        holder.badge = badge;
        holder.progress = progress;
        holder.title = title;
        holder.subtitle = subtitle;
        holder.more = more;
        holder.hiRes = mode == MODE_GRID;
        return holder;
    }

    private static Holder createShort(Context context, int mode) {
        int width = mode == MODE_ROW ? Ui.dp(context, ROW_SHORT_WIDTH_DP) : ViewGroup.LayoutParams.MATCH_PARENT;
        AspectFrame root = new AspectFrame(context, 9f / 16f);
        root.setLayoutParams(new RecyclerView.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.setBackground(Ui.round(Ui.CARD_HI, Ui.dp(context, 16)));
        Ui.roundClip(root, Ui.dp(context, 16));
        root.setForeground(Ui.ripple(Ui.dp(context, 16)));

        ImageView thumb = new ImageView(context);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(thumb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View shade = new View(context);
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0xE6000000, 0x00000000});
        shade.setBackground(gradient);
        root.addView(shade, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 110), Gravity.BOTTOM));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(Ui.dp(context, 10), 0, Ui.dp(context, 10), Ui.dp(context, 10));
        TextView title = Ui.lines(Ui.text(context, "", 14, 0xFFFFFFFF, true), 2);
        TextView subtitle = Ui.lines(Ui.text(context, "", 12, 0xCCFFFFFF, false), 1);
        texts.addView(title);
        texts.addView(subtitle);
        root.addView(texts, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        ProgressLine progress = new ProgressLine(context);
        root.addView(progress, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 3), Gravity.BOTTOM));

        Holder holder = new Holder(root, TYPE_SHORT);
        holder.thumb = thumb;
        holder.title = title;
        holder.subtitle = subtitle;
        holder.progress = progress;
        holder.hiRes = false;
        return holder;
    }

    private static Holder createChannelRow(Context context) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        root.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.setPadding(Ui.dp(context, 4), Ui.dp(context, 6), Ui.dp(context, 4), Ui.dp(context, 6));
        root.setForeground(Ui.ripple(Ui.dp(context, 16)));

        FrameLayout avatarBox = new FrameLayout(context);
        ImageView avatar = new ImageView(context);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Ui.circleClip(avatar);
        avatarBox.addView(avatar, new FrameLayout.LayoutParams(Ui.dp(context, 56), Ui.dp(context, 56)));
        View dot = newContentDot(context);
        avatarBox.addView(dot, Ui.frame(Ui.dp(context, 12), Ui.dp(context, 12), Gravity.TOP | Gravity.END));
        root.addView(avatarBox, Ui.wrap());

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 8), 0);
        TextView title = Ui.lines(Ui.text(context, "", 16, Ui.TEXT, true), 1);
        TextView subtitle = Ui.lines(Ui.text(context, "", 13, Ui.SUB, false), 2);
        texts.addView(title);
        texts.addView(subtitle);
        root.addView(texts, Ui.weight());

        ImageView more = new ImageView(context);
        more.setImageResource(R.drawable.stp_ic_more);
        more.setImageTintList(ColorStateList.valueOf(Ui.SUB));
        more.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        more.setForeground(Ui.rippleCircle());
        root.addView(more, new LinearLayout.LayoutParams(Ui.dp(context, 36), Ui.dp(context, 36)));

        Holder holder = new Holder(root, TYPE_CHANNEL);
        holder.avatar = avatar;
        holder.title = title;
        holder.subtitle = subtitle;
        holder.more = more;
        holder.dot = dot;
        return holder;
    }

    private static Holder createChannelTile(Context context) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setLayoutParams(new RecyclerView.LayoutParams(Ui.dp(context, ROW_CHANNEL_WIDTH_DP), ViewGroup.LayoutParams.WRAP_CONTENT));
        root.setPadding(0, Ui.dp(context, 4), 0, Ui.dp(context, 4));
        root.setForeground(Ui.ripple(Ui.dp(context, 16)));

        FrameLayout avatarBox = new FrameLayout(context);
        ImageView avatar = new ImageView(context);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Ui.circleClip(avatar);
        avatarBox.addView(avatar, new FrameLayout.LayoutParams(Ui.dp(context, 76), Ui.dp(context, 76)));
        View dot = newContentDot(context);
        avatarBox.addView(dot, Ui.frame(Ui.dp(context, 14), Ui.dp(context, 14), Gravity.TOP | Gravity.END));
        root.addView(avatarBox, Ui.wrap());

        TextView title = Ui.lines(Ui.text(context, "", 13, Ui.TEXT, true), 2);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        title.setPadding(Ui.dp(context, 4), Ui.dp(context, 8), Ui.dp(context, 4), 0);
        root.addView(title, Ui.matchWrap());

        Holder holder = new Holder(root, TYPE_CHANNEL);
        holder.avatar = avatar;
        holder.title = title;
        holder.dot = dot;
        return holder;
    }

    private static Holder createChannelText(Context context) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.setForeground(Ui.ripple(Ui.dp(context, 12)));

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(context, 4), Ui.dp(context, 15), Ui.dp(context, 4), Ui.dp(context, 15));

        TextView title = Ui.lines(Ui.text(context, "", 16, Ui.TEXT, false), 1);
        row.addView(title, Ui.weight());

        // New videos
        View dot = new View(context);
        dot.setBackground(Ui.circle(Ui.ACCENT));
        dot.setVisibility(View.GONE);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(Ui.dp(context, 8), Ui.dp(context, 8));
        dotLp.leftMargin = Ui.dp(context, 12);
        row.addView(dot, dotLp);

        root.addView(row, Ui.matchWrap());

        View line = new View(context);
        line.setBackgroundColor(Ui.LINE);
        root.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(context, 1) / 2)));

        Holder holder = new Holder(root, TYPE_CHANNEL);
        holder.title = title;
        holder.dot = dot;
        return holder;
    }

    private static Holder createChannelGridTile(Context context) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.setPadding(Ui.dp(context, 10), Ui.dp(context, 12), Ui.dp(context, 10), Ui.dp(context, 12));
        root.setBackground(Ui.round(Ui.CARD, Ui.dp(context, 20)));
        root.setForeground(Ui.ripple(Ui.dp(context, 20)));

        // Square avatar as wide as the tile: bigger pictures with fewer columns
        AspectFrame avatarBox = new AspectFrame(context, 1f);
        ImageView avatar = new ImageView(context);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setBackground(Ui.circle(Ui.CARD_HI));
        Ui.circleClip(avatar);
        avatarBox.addView(avatar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        View dot = newContentDot(context);
        FrameLayout.LayoutParams dotLp = Ui.frame(Ui.dp(context, 14), Ui.dp(context, 14), Gravity.TOP | Gravity.END);
        dotLp.setMargins(0, Ui.dp(context, 4), Ui.dp(context, 4), 0);
        avatarBox.addView(dot, dotLp);
        root.addView(avatarBox, Ui.matchWrap());

        TextView title = Ui.lines(Ui.text(context, "", 13, Ui.TEXT, true), 2);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        // Two lines always, so every tile in a row has the same height
        title.setMinLines(2);
        title.setPadding(0, Ui.dp(context, 10), 0, 0);
        root.addView(title, Ui.matchWrap());

        Holder holder = new Holder(root, TYPE_CHANNEL);
        holder.avatar = avatar;
        holder.title = title;
        holder.dot = dot;
        return holder;
    }

    private static TextView createBadge(Context context) {
        TextView badge = Ui.text(context, "", 12, 0xFFFFFFFF, true);
        badge.setPadding(Ui.dp(context, 6), Ui.dp(context, 2), Ui.dp(context, 6), Ui.dp(context, 2));
        badge.setBackground(Ui.round(Ui.BADGE_BG, Ui.dp(context, 6)));
        badge.setSingleLine(true);
        return badge;
    }

    private static View newContentDot(Context context) {
        View dot = new View(context);
        GradientDrawable circle = Ui.circle(Ui.ACCENT);
        circle.setStroke(Ui.dp(context, 2), Ui.BG);
        dot.setBackground(circle);
        dot.setVisibility(View.GONE);
        return dot;
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final int type;
        ImageView thumb;
        ImageView avatar;
        TextView title;
        TextView subtitle;
        TextView badge;
        ProgressLine progress;
        ImageView more;
        View dot;
        boolean hiRes;

        Holder(@NonNull View itemView, int type) {
            super(itemView);
            this.type = type;
        }

        public void bind(Video video) {
            Context context = itemView.getContext();

            if (title != null) {
                title.setText(video.getTitle());
            }

            if (subtitle != null) {
                CharSequence second = video.getSecondTitle();
                subtitle.setText(second);
                subtitle.setVisibility(TextUtils.isEmpty(second) ? View.GONE : View.VISIBLE);
            }

            if (progress != null) {
                progress.setPercent(video.percentWatched);
            }

            if (badge != null) {
                String text = video.hasNewContent ? context.getString(R.string.badge_new_content) :
                        video.isLive ? context.getString(R.string.badge_live) :
                        video.badge;
                badge.setText(text);
                badge.setVisibility(TextUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
                boolean red = video.hasNewContent || video.isLive || video.isUpcoming;
                badge.setBackground(Ui.round(red ? Ui.LIVE : Ui.BADGE_BG, Ui.dp(context, 6)));
            }

            if (dot != null) {
                dot.setVisibility(video.hasNewContent ? View.VISIBLE : View.GONE);
            }

            if (thumb != null) {
                String url = ClickbaitRemover.updateThumbnail(video, MainUIData.instance(context).getThumbQuality());
                Images.load(thumb, url != null ? url : video.getCardImageUrl(), hiRes);
            }

            if (avatar != null) {
                String url = video.getCardImageUrl();
                if (TextUtils.isEmpty(url)) {
                    showTabIcon(avatar, ChannelTabs.icon(video));
                } else {
                    clearTabIcon(avatar);
                    Images.loadCircle(avatar, url);
                }
            }
        }

        private void showTabIcon(final ImageView view, int icon) {
            Images.clear(view);
            view.setImageResource(icon);
            view.setImageTintList(ColorStateList.valueOf(Ui.ACCENT));
            view.setScaleType(ImageView.ScaleType.FIT_CENTER);
            view.setBackground(Ui.circle(Ui.CARD_HI));
            view.setTag(R.id.stp_content, Boolean.TRUE);
            applyIconPadding(view);
            view.post(() -> applyIconPadding(view)); // size known after layout
        }

        private void applyIconPadding(ImageView view) {
            int size = Math.min(view.getWidth(), view.getHeight());
            int pad = size > 0 ? Math.round(size * 0.3f) : Ui.dp(view.getContext(), 16);
            view.setPadding(pad, pad, pad, pad);
        }

        private void clearTabIcon(ImageView view) {
            if (view.getTag(R.id.stp_content) != null) {
                view.setTag(R.id.stp_content, null);
                view.setImageTintList(null);
                view.setPadding(0, 0, 0, 0);
                view.setScaleType(ImageView.ScaleType.CENTER_CROP);
            }
        }

        void recycle() {
            if (thumb != null) {
                Images.clear(thumb);
            }
            if (avatar != null) {
                Images.clear(avatar);
            }
        }
    }
}
