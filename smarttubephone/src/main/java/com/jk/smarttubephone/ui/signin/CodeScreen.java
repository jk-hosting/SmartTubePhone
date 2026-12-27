package com.jk.smarttubephone.ui.signin;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.widget.MaxWidthFrame;
import com.jk.smarttubephone.ui.channel.ScreenHeader;

/**
 * Shared layout for the two "enter this code" screens: YouTube sign-in and device linking.
 */
class CodeScreen {
    final ScrollView root;
    final TextView code;
    final TextView link;
    final ProgressBar spinner;
    final LinearLayout actions;

    CodeScreen(Context context, CharSequence title, CharSequence steps) {
        root = new ScrollView(context);
        root.setFillViewport(true);
        root.setBackgroundColor(Ui.BG);

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(0, 0, 0, Ui.dp(context, 32));
        // Tablets: keep the code and buttons in a column of phone width, centred
        MaxWidthFrame frame = new MaxWidthFrame(context, Ui.dp(context, 560));
        frame.addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(frame, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));

        ScreenHeader header = new ScreenHeader(context);
        header.setTitle("", null);
        column.addView(header, Ui.matchWrap());

        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(context, 20), Ui.dp(context, 4), Ui.dp(context, 20), 0);
        column.addView(body, Ui.matchWrap());

        body.addView(Ui.text(context, title, 28, Ui.TEXT, true));
        TextView stepsView = Ui.text(context, steps, 15, Ui.SUB, false);
        stepsView.setPadding(0, Ui.dp(context, 8), 0, Ui.dp(context, 20));
        body.addView(stepsView);

        LinearLayout card = Ui.card(context);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(Ui.dp(context, 20), Ui.dp(context, 26), Ui.dp(context, 20), Ui.dp(context, 22));

        spinner = Ui.spinner(context);
        card.addView(spinner, new LinearLayout.LayoutParams(Ui.dp(context, 36), Ui.dp(context, 36)));

        code = Ui.text(context, "", 36, Ui.ACCENT, true);
        code.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        code.setLetterSpacing(0.08f);
        code.setGravity(Gravity.CENTER);
        code.setTextIsSelectable(true);
        code.setVisibility(View.GONE);
        card.addView(code, Ui.matchWrap());

        link = Ui.text(context, "", 15, Ui.SUB, false);
        link.setGravity(Gravity.CENTER);
        link.setPadding(0, Ui.dp(context, 10), 0, 0);
        link.setVisibility(View.GONE);
        card.addView(link, Ui.matchWrap());

        body.addView(card, Ui.matchWrap());

        actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.VERTICAL);
        actions.setPadding(0, Ui.dp(context, 18), 0, 0);
        body.addView(actions, Ui.matchWrap());
    }

    TextView addAction(CharSequence label, boolean primary, View.OnClickListener listener) {
        Context context = root.getContext();
        TextView pill = Ui.pill(context, label);
        Ui.stylePill(pill, primary);
        pill.setPadding(Ui.dp(context, 20), Ui.dp(context, 14), Ui.dp(context, 20), Ui.dp(context, 14));
        pill.setBackground(primary ? Ui.round(Ui.ACCENT, Ui.dp(context, 26)) : Ui.outline(Ui.OUTLINE, Ui.dp(context, 1), Ui.dp(context, 26)));
        pill.setForeground(Ui.ripple(Ui.dp(context, 26)));
        pill.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = Ui.matchWrap();
        if (actions.getChildCount() > 0) {
            lp.topMargin = Ui.dp(context, 10);
        }
        actions.addView(pill, lp);
        return pill;
    }

    void showCode(CharSequence value, CharSequence url) {
        spinner.setVisibility(View.GONE);
        code.setVisibility(View.VISIBLE);
        code.setText(value);
        link.setText(url);
        link.setVisibility(TextUtils.isEmpty(url) ? View.GONE : View.VISIBLE);
    }

    void copyCode() {
        Context context = root.getContext();
        CharSequence value = code.getText();
        if (TextUtils.isEmpty(value)) {
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("code", value));
            Toast.makeText(context, R.string.stp_code_copied, Toast.LENGTH_SHORT).show();
        }
    }
}
