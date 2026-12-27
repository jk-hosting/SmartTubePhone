package com.jk.smarttubephone.ui.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.jk.smarttubephone.ui.Ui;

/**
 * Sits above a screen's content: a centred spinner while it's empty, a thin bar while more loads,
 * and an error card with an action button.
 */
public class StatusLayer extends FrameLayout {
    private final ProgressBar mSpinner;
    private final ProgressBar mBar;
    private final LinearLayout mError;
    private final TextView mErrorText;
    private final TextView mErrorAction;
    private boolean mLoading;

    public StatusLayer(Context context) {
        super(context);

        mSpinner = Ui.spinner(context);
        mSpinner.setVisibility(GONE);
        addView(mSpinner, Ui.frame(Ui.dp(context, 44), Ui.dp(context, 44), Gravity.CENTER));

        mBar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        mBar.setIndeterminate(true);
        mBar.setIndeterminateTintList(ColorStateList.valueOf(Ui.ACCENT));
        mBar.setVisibility(GONE);
        addView(mBar, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 4), Gravity.TOP));

        mError = new LinearLayout(context);
        mError.setOrientation(LinearLayout.VERTICAL);
        mError.setGravity(Gravity.CENTER_HORIZONTAL);
        mError.setPadding(Ui.dp(context, 24), Ui.dp(context, 24), Ui.dp(context, 24), Ui.dp(context, 24));
        mError.setBackground(Ui.round(Ui.CARD, Ui.dp(context, 20)));
        mErrorText = Ui.text(context, "", 15, Ui.TEXT, false);
        mErrorText.setGravity(Gravity.CENTER_HORIZONTAL);
        mError.addView(mErrorText, Ui.matchWrap());
        mErrorAction = Ui.pill(context, "");
        Ui.stylePill(mErrorAction, true);
        LinearLayout.LayoutParams actionLp = Ui.wrap();
        actionLp.topMargin = Ui.dp(context, 18);
        mError.addView(mErrorAction, actionLp);
        mError.setVisibility(GONE);
        FrameLayout.LayoutParams errorLp = Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        errorLp.leftMargin = Ui.dp(context, 24);
        errorLp.rightMargin = Ui.dp(context, 24);
        addView(mError, errorLp);
    }

    /** @param contentEmpty big spinner when there's nothing to show yet, thin bar otherwise */
    public void showLoading(boolean show, boolean contentEmpty) {
        mLoading = show;
        mSpinner.setVisibility(show && contentEmpty && mError.getVisibility() != VISIBLE ? VISIBLE : GONE);
        mBar.setVisibility(show && !contentEmpty ? VISIBLE : GONE);
    }

    public boolean isLoading() {
        return mLoading;
    }

    public void showError(CharSequence message, CharSequence actionText, final Runnable action) {
        mErrorText.setText(message);
        boolean hasAction = !TextUtils.isEmpty(actionText) && action != null;
        mErrorAction.setText(actionText);
        mErrorAction.setVisibility(hasAction ? VISIBLE : GONE);
        mErrorAction.setOnClickListener(hasAction ? (View.OnClickListener) v -> action.run() : null);
        mError.setVisibility(VISIBLE);
        mSpinner.setVisibility(GONE);
    }

    public void hideError() {
        mError.setVisibility(GONE);
    }

    public boolean isErrorShown() {
        return mError.getVisibility() == VISIBLE;
    }
}
