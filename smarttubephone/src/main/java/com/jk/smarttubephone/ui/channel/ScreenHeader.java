package com.jk.smarttubephone.ui.channel;

import android.app.Activity;
import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;

/** Back button, title and subtitle at the top of secondary screens. */
public class ScreenHeader extends LinearLayout {
    private final TextView mTitle;
    private final TextView mSubtitle;
    private final LinearLayout mActions;

    public ScreenHeader(final Context context) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(Ui.dp(context, 8), Ui.dp(context, 10), Ui.dp(context, 12), Ui.dp(context, 8));

        ImageView back = Ui.iconButton(context, R.drawable.stp_ic_back, 44, 0);
        back.setContentDescription(context.getString(R.string.stp_cd_back));
        back.setOnClickListener(v -> {
            if (context instanceof Activity) {
                ((Activity) context).onBackPressed();
            }
        });
        addView(back);

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(VERTICAL);
        texts.setPadding(Ui.dp(context, 6), 0, Ui.dp(context, 8), 0);
        mTitle = Ui.lines(Ui.text(context, "", 20, Ui.TEXT, true), 1);
        mSubtitle = Ui.lines(Ui.text(context, "", 13, Ui.SUB, false), 1);
        mSubtitle.setVisibility(GONE);
        texts.addView(mTitle);
        texts.addView(mSubtitle);
        addView(texts, Ui.weight());

        mActions = new LinearLayout(context);
        mActions.setOrientation(HORIZONTAL);
        mActions.setGravity(Gravity.CENTER_VERTICAL);
        addView(mActions, Ui.wrap());
    }

    public void setTitle(CharSequence title, CharSequence subtitle) {
        mTitle.setText(title);
        mSubtitle.setText(subtitle);
        mSubtitle.setVisibility(TextUtils.isEmpty(subtitle) ? GONE : VISIBLE);
    }

    public ImageView addAction(int iconRes, OnClickListener listener) {
        ImageView button = Ui.iconButton(getContext(), iconRes, 44, Ui.CARD);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(getContext(), 44), Ui.dp(getContext(), 44));
        lp.leftMargin = Ui.dp(getContext(), 8);
        mActions.addView(button, lp);
        return button;
    }
}
