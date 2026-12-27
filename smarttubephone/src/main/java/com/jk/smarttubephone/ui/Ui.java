package com.jk.smarttubephone.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/**
 * Look and feel shared by every screen: the RotateButton palette (near-black background, slate cards,
 * soft blue accent), large rounded cards, pill buttons and hairline dividers, all built in code.
 */
public final class Ui {
    public static final int BG = 0xFF0E1116;
    public static final int CARD = 0xFF181C23;
    public static final int CARD_HI = 0xFF20252E;
    public static final int LINE = 0xFF252A33;
    public static final int OUTLINE = 0xFF3A404B;
    public static final int TEXT = 0xFFECEFF4;
    public static final int SUB = 0xFF98A2AE;
    public static final int ACCENT = 0xFF6EA8FE;
    public static final int ACCENT_SOFT = 0x336EA8FE;
    public static final int OK = 0xFF5BD08A;
    public static final int WARN = 0xFFF2B45A;
    public static final int LIVE = 0xFFFF6B6B;
    public static final int BADGE_BG = 0xD90E1116;
    public static final int SCRIM = 0xB3000000;
    public static final int RIPPLE = 0x33FFFFFF;

    private Ui() {
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static float widthDp(Context context) {
        return context.getResources().getDisplayMetrics().widthPixels / context.getResources().getDisplayMetrics().density;
    }

    public static TextView text(Context context, CharSequence value, float sp, int color, boolean medium) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        view.setLineSpacing(0, 1.12f);
        view.setIncludeFontPadding(true);
        return view;
    }

    public static TextView lines(TextView view, int maxLines) {
        view.setMaxLines(maxLines);
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    /** Uppercase section label, like RotateButton's "SETUP". */
    public static TextView sectionLabel(Context context, CharSequence label) {
        TextView view = text(context, label != null ? label.toString().toUpperCase() : "", 12, SUB, true);
        view.setLetterSpacing(0.12f);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    public static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radiusPx);
        return drawable;
    }

    public static GradientDrawable outline(int strokeColor, int strokePx, float radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(0x00000000);
        drawable.setStroke(strokePx, strokeColor);
        drawable.setCornerRadius(radiusPx);
        return drawable;
    }

    public static GradientDrawable circle(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        return drawable;
    }

    /** Ripple that stays inside a rounded shape. Set as foreground so backgrounds stay free. */
    public static Drawable ripple(float radiusPx) {
        return new RippleDrawable(ColorStateList.valueOf(RIPPLE), null, round(0xFFFFFFFF, radiusPx));
    }

    public static Drawable rippleCircle() {
        return new RippleDrawable(ColorStateList.valueOf(RIPPLE), null, circle(0xFFFFFFFF));
    }

    public static void clickable(View view, float radiusPx, View.OnClickListener listener) {
        view.setOnClickListener(listener);
        view.setClickable(true);
        view.setForeground(ripple(radiusPx));
    }

    public static void roundClip(View view, final float radiusPx) {
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radiusPx);
            }
        });
        view.setClipToOutline(true);
    }

    public static void circleClip(View view) {
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setOval(0, 0, v.getWidth(), v.getHeight());
            }
        });
        view.setClipToOutline(true);
    }

    /** Vertical card with the slate background and 20dp corners. */
    public static LinearLayout card(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(CARD, dp(context, 20)));
        return card;
    }

    /** A row inside a card with a hairline above it unless it's the first one. */
    public static LinearLayout cardRow(LinearLayout card) {
        Context context = card.getContext();
        if (card.getChildCount() > 0) {
            View line = new View(context);
            line.setBackgroundColor(LINE);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(context, 1) / 2));
            lp.leftMargin = dp(context, 18);
            lp.rightMargin = dp(context, 18);
            card.addView(line, lp);
        }
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(context, 18), dp(context, 14), dp(context, 16), dp(context, 14));
        row.setMinimumHeight(dp(context, 60));
        card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    /** Title and optional subtitle stacked, for card rows. */
    public static LinearLayout labels(Context context, CharSequence title, CharSequence sub) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, 0, dp(context, 12), 0);
        box.addView(text(context, title, 16, TEXT, true));
        if (sub != null && sub.length() > 0) {
            TextView subView = text(context, sub, 13, SUB, false);
            subView.setPadding(0, dp(context, 2), 0, 0);
            box.addView(subView);
        }
        return box;
    }

    public static LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    public static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static FrameLayout.LayoutParams frame(int width, int height, int gravity) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(width, height);
        lp.gravity = gravity;
        return lp;
    }

    /** RotateButton pill: filled accent when selected, outlined otherwise. */
    public static TextView pill(Context context, CharSequence label) {
        TextView view = text(context, label, 14, TEXT, true);
        view.setGravity(Gravity.CENTER);
        view.setSingleLine(true);
        view.setMinWidth(dp(context, 56));
        view.setPadding(dp(context, 16), dp(context, 8), dp(context, 16), dp(context, 8));
        view.setForeground(ripple(dp(context, 18)));
        view.setClickable(true);
        stylePill(view, false);
        return view;
    }

    public static void stylePill(TextView view, boolean selected) {
        Context context = view.getContext();
        if (selected) {
            view.setBackground(round(ACCENT, dp(context, 18)));
            view.setTextColor(BG);
        } else {
            view.setBackground(outline(OUTLINE, dp(context, 1), dp(context, 18)));
            view.setTextColor(TEXT);
        }
    }

    /** Tonal pill used for actions under the video (like, share...). */
    public static TextView chip(Context context, CharSequence label, int iconRes) {
        TextView view = text(context, label, 14, TEXT, true);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setSingleLine(true);
        view.setPadding(dp(context, 14), dp(context, 9), dp(context, 16), dp(context, 9));
        view.setBackground(round(CARD_HI, dp(context, 20)));
        view.setForeground(ripple(dp(context, 20)));
        view.setClickable(true);
        if (iconRes != 0) {
            Drawable icon = context.getDrawable(iconRes);
            if (icon != null) {
                icon = icon.mutate();
                int size = dp(context, 18);
                icon.setBounds(0, 0, size, size);
                icon.setTint(TEXT);
                view.setCompoundDrawables(icon, null, null, null);
                view.setCompoundDrawablePadding(dp(context, 8));
            }
        }
        return view;
    }

    public static void styleChip(TextView view, boolean on) {
        Context context = view.getContext();
        view.setBackground(round(on ? ACCENT_SOFT : CARD_HI, dp(context, 20)));
        int color = on ? ACCENT : TEXT;
        view.setTextColor(color);
        Drawable[] drawables = view.getCompoundDrawables();
        if (drawables[0] != null) {
            drawables[0].setTint(color);
        }
    }

    /** Round icon button. bgColor 0 means transparent. */
    public static ImageView iconButton(Context context, int iconRes, int sizeDp, int bgColor) {
        ImageView view = new ImageView(context);
        view.setImageResource(iconRes);
        view.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int pad = dp(context, sizeDp >= 44 ? 10 : 8);
        view.setPadding(pad, pad, pad, pad);
        view.setImageTintList(ColorStateList.valueOf(TEXT));
        if (bgColor != 0) {
            view.setBackground(circle(bgColor));
        }
        view.setForeground(rippleCircle());
        view.setClickable(true);
        view.setLayoutParams(new ViewGroup.LayoutParams(dp(context, sizeDp), dp(context, sizeDp)));
        return view;
    }

    public static ProgressBar spinner(Context context) {
        ProgressBar bar = new ProgressBar(context);
        bar.setIndeterminate(true);
        bar.setIndeterminateTintList(ColorStateList.valueOf(ACCENT));
        return bar;
    }

    public static View space(Context context, int heightDp) {
        View view = new View(context);
        view.setLayoutParams(new ViewGroup.LayoutParams(1, dp(context, heightDp)));
        return view;
    }
}
