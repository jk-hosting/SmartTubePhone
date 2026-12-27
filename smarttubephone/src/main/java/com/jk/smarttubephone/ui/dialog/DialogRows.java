package com.jk.smarttubephone.ui.dialog;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;

/** Rows and selection marks used inside the dialog sheet. */
final class DialogRows {
    static final int MARK_NONE = 0;
    static final int MARK_RADIO = 1;
    static final int MARK_CHECK = 2;
    static final int MARK_CHEVRON = 3;

    private DialogRows() {
    }

    /** One option row inside a card. Returns the mark view (radio/check/chevron) or null. */
    static ImageView row(LinearLayout card, CharSequence title, CharSequence description, int markType, boolean selected,
                         View.OnClickListener onClick, View.OnLongClickListener onLongClick) {
        Context context = card.getContext();
        LinearLayout row = Ui.cardRow(card);

        ImageView mark = null;

        if (markType == MARK_RADIO || markType == MARK_CHECK) {
            mark = new ImageView(context);
            setMark(mark, markType, selected);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(context, 22), Ui.dp(context, 22));
            lp.rightMargin = Ui.dp(context, 16);
            row.addView(mark, lp);
        }

        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(0, 0, Ui.dp(context, 8), 0);
        TextView titleView = Ui.text(context, title, 16, Ui.TEXT, markType == MARK_CHEVRON || markType == MARK_NONE);
        labels.addView(titleView);
        if (!TextUtils.isEmpty(description)) {
            TextView desc = Ui.text(context, description, 13, Ui.SUB, false);
            desc.setPadding(0, Ui.dp(context, 2), 0, 0);
            labels.addView(desc);
        }
        row.addView(labels, Ui.weight());

        if (markType == MARK_CHEVRON) {
            ImageView chevron = new ImageView(context);
            chevron.setImageResource(R.drawable.stp_ic_chevron);
            chevron.setImageTintList(ColorStateList.valueOf(Ui.SUB));
            row.addView(chevron, new LinearLayout.LayoutParams(Ui.dp(context, 20), Ui.dp(context, 20)));
            mark = chevron;
        }

        if (onClick != null) {
            Ui.clickable(row, 0, onClick);
        }
        if (onLongClick != null) {
            row.setOnLongClickListener(onLongClick);
        }

        return mark;
    }

    static Switch switchRow(LinearLayout card, CharSequence title, CharSequence description, boolean checked) {
        Context context = card.getContext();
        LinearLayout row = Ui.cardRow(card);
        row.addView(Ui.labels(context, title, description), Ui.weight());
        final Switch toggle = new Switch(context);
        int[][] states = {{android.R.attr.state_checked}, {}};
        toggle.setThumbTintList(new ColorStateList(states, new int[]{Ui.ACCENT, 0xFFB8C0CC}));
        toggle.setTrackTintList(new ColorStateList(states, new int[]{0x806EA8FE, 0xFF3A404B}));
        toggle.setChecked(checked);
        row.addView(toggle);
        Ui.clickable(row, 0, v -> toggle.toggle());
        return toggle;
    }

    static void setMark(ImageView mark, int markType, boolean selected) {
        Context context = mark.getContext();
        int stroke = Ui.dp(context, 2);

        if (markType == MARK_RADIO) {
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setColor(0x00000000);
            ring.setStroke(stroke, selected ? Ui.ACCENT : Ui.OUTLINE);
            if (selected) {
                Drawable dot = new InsetDrawable(Ui.circle(Ui.ACCENT), Ui.dp(context, 5));
                mark.setImageDrawable(new LayerDrawable(new Drawable[]{ring, dot}));
            } else {
                mark.setImageDrawable(ring);
            }
            mark.setImageTintList(null);
        } else if (markType == MARK_CHECK) {
            if (selected) {
                mark.setBackground(Ui.round(Ui.ACCENT, Ui.dp(context, 6)));
                mark.setImageResource(R.drawable.stp_ic_check);
                mark.setImageTintList(ColorStateList.valueOf(Ui.BG));
                int pad = Ui.dp(context, 2);
                mark.setPadding(pad, pad, pad, pad);
            } else {
                mark.setBackground(Ui.outline(Ui.OUTLINE, stroke, Ui.dp(context, 6)));
                mark.setImageDrawable(null);
            }
        }
    }
}
