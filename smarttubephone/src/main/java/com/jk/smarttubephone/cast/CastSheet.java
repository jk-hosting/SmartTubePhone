package com.jk.smarttubephone.cast;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;
import com.liskovsoft.smartyoutubetv2.common.utils.MessageHelpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The cast sheet: pick a paired TV or one SmartTube TV found on this Wi-Fi, link a new one with the
 * code SmartTube shows on the TV, or, while casting, stop or disconnect.
 */
public final class CastSheet implements CastManager.Listener {
    /** What the screen that opened the sheet does with the choice. */
    public interface Host {
        /** Connect to this TV and play the current video there. */
        void onCastTo(LoungeClient.Screen screen);

        /** Stop the video on the TV and carry on here. */
        void onStopCasting();
    }

    private final Activity mActivity;
    private final Host mHost;
    private final CastManager mCast;
    private final Dialog mDialog;
    private final LinearLayout mSheet;
    private final TextView mTitle;
    private final ImageView mBack;
    private final FrameLayout mPage;
    private Runnable mBackAction;
    private boolean mShowingConnected;
    private boolean mShowingScreens;

    // TVs on this Wi-Fi
    private List<DialClient.Device> mFound = Collections.emptyList();
    private boolean mSearching;
    private boolean mSearched;
    /** DIAL id of the TV being linked over Wi-Fi, null when none. */
    private String mLinkingId;
    private String mWifiError;

    private CastSheet(Activity activity, Host host) {
        mActivity = activity;
        mHost = host;
        mCast = CastManager.instance(activity);
        Context context = activity;

        mDialog = new Dialog(activity, R.style.StpTheme_Sheet);
        mDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout root = new FrameLayout(context);
        View scrim = new View(context);
        scrim.setBackgroundColor(0x99000000);
        scrim.setOnClickListener(v -> dismiss());
        root.addView(scrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mSheet = new LinearLayout(context);
        mSheet.setOrientation(LinearLayout.VERTICAL);
        mSheet.setClickable(true);
        float radius = Ui.dp(context, 28);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Ui.BG);
        bg.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
        mSheet.setBackground(bg);
        mSheet.setPadding(0, 0, 0, Ui.dp(context, 16));

        View handle = new View(context);
        handle.setBackground(Ui.round(Ui.OUTLINE, Ui.dp(context, 2)));
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(Ui.dp(context, 36), Ui.dp(context, 4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.topMargin = Ui.dp(context, 10);
        mSheet.addView(handle, handleLp);

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(context, 8), Ui.dp(context, 6), Ui.dp(context, 8), Ui.dp(context, 4));
        mBack = Ui.iconButton(context, R.drawable.stp_ic_back, 44, 0);
        mBack.setContentDescription(context.getString(R.string.stp_cd_back));
        mBack.setOnClickListener(v -> {
            if (mBackAction != null) {
                mBackAction.run();
            }
        });
        header.addView(mBack);
        mTitle = Ui.lines(Ui.text(context, "", 19, Ui.TEXT, true), 2);
        mTitle.setPadding(Ui.dp(context, 8), 0, Ui.dp(context, 8), 0);
        header.addView(mTitle, Ui.weight());
        ImageView close = Ui.iconButton(context, R.drawable.stp_ic_close, 44, 0);
        close.setContentDescription(context.getString(R.string.stp_cd_close));
        close.setOnClickListener(v -> dismiss());
        header.addView(close);
        mSheet.addView(header, Ui.matchWrap());

        mPage = new FrameLayout(context);
        mSheet.addView(mPage, Ui.matchWrap());

        int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
        int max = Ui.dp(context, 600);
        FrameLayout.LayoutParams sheetLp = new FrameLayout.LayoutParams(screenWidth > max ? max : ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        sheetLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        root.addView(mSheet, sheetLp);

        mDialog.setContentView(root);
        Window window = mDialog.getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        mDialog.setOnDismissListener(d -> mCast.removeListener(this));
        mDialog.setOnShowListener(d -> {
            mSheet.setTranslationY(Ui.dp(context, 120));
            mSheet.setAlpha(0f);
            mSheet.animate().translationY(0).alpha(1f).setDuration(220).setInterpolator(new DecelerateInterpolator(2f)).start();
        });
    }

    /** Opens the right page: the session while casting, else the TVs (linked ones and ones on this Wi-Fi). */
    public static CastSheet show(Activity activity, Host host) {
        CastSheet sheet = new CastSheet(activity, host);
        if (sheet.mCast.isActive()) {
            sheet.showConnected();
        } else {
            sheet.showScreens();
        }
        sheet.mCast.addListener(sheet);
        sheet.mDialog.show();
        return sheet;
    }

    public void dismiss() {
        if (mDialog.isShowing()) {
            try {
                mDialog.dismiss();
            } catch (IllegalArgumentException e) {
                // the activity went away
            }
        }
    }

    @Override
    public void onCastChanged() {
        if (mShowingConnected) {
            if (mCast.isActive()) {
                showConnected();
            } else {
                dismiss();
            }
        }
    }

    // Pages

    private void showScreens() {
        Context context = mActivity;
        mShowingConnected = false;
        mShowingScreens = true;
        setHeader(context.getString(R.string.stp_cast_title), mCast.isActive() ? this::showConnected : null);

        if (!mSearched && !mSearching) {
            startSearch();
        }

        LinearLayout column = column(context);
        LinearLayout card = Ui.card(context);
        List<LoungeClient.Screen> screens = mCast.getScreens();
        LoungeClient.Screen current = mCast.getScreen();

        // TVs on this Wi-Fi: linked ones are marked in the list, the others are offered to link
        Set<String> onWifi = new HashSet<>();
        List<DialClient.Device> newTvs = new ArrayList<>();
        for (DialClient.Device device : mFound) {
            LoungeClient.Screen linked = mCast.getScreenFor(device);
            if (linked != null) {
                onWifi.add(linked.id);
            } else {
                newTvs.add(device);
            }
        }

        for (final LoungeClient.Screen screen : screens) {
            if (current != null && current.id.equals(screen.id)) {
                continue;
            }
            LinearLayout row = Ui.cardRow(card);
            row.addView(icon(context, R.drawable.stp_ic_tv, Ui.ACCENT));
            row.addView(Ui.labels(context, screen.name, context.getString(onWifi.contains(screen.id) ?
                    R.string.stp_cast_tv_sub_wifi : R.string.stp_cast_tv_sub)), Ui.weight());
            ImageView forget = Ui.iconButton(context, R.drawable.stp_ic_close, 40, 0);
            forget.setImageTintList(android.content.res.ColorStateList.valueOf(Ui.SUB));
            forget.setContentDescription(context.getString(R.string.stp_cast_forget, screen.name));
            forget.setOnClickListener(v -> {
                mCast.forget(screen);
                MessageHelpers.showMessage(context, context.getString(R.string.stp_cast_forgotten, screen.name));
                showScreens();
            });
            row.addView(forget, new LinearLayout.LayoutParams(Ui.dp(context, 40), Ui.dp(context, 40)));
            Ui.clickable(row, 0, v -> {
                dismiss();
                mHost.onCastTo(screen);
            });
        }

        for (final DialClient.Device device : newTvs) {
            boolean linking = device.id.equals(mLinkingId);
            LinearLayout row = Ui.cardRow(card);
            row.addView(icon(context, R.drawable.stp_ic_tv, Ui.ACCENT));
            row.addView(Ui.labels(context, device.name, context.getString(linking ? R.string.stp_cast_linking : R.string.stp_cast_wifi_sub)), Ui.weight());
            if (linking) {
                row.addView(Ui.spinner(context), new LinearLayout.LayoutParams(Ui.dp(context, 24), Ui.dp(context, 24)));
            }
            Ui.clickable(row, 0, v -> linkOverWifi(device));
        }

        if (mSearching) {
            LinearLayout row = Ui.cardRow(card);
            android.widget.ProgressBar spinner = Ui.spinner(context);
            LinearLayout.LayoutParams spinnerLp = new LinearLayout.LayoutParams(Ui.dp(context, 24), Ui.dp(context, 24));
            spinnerLp.rightMargin = Ui.dp(context, 16);
            row.addView(spinner, spinnerLp);
            row.addView(Ui.labels(context, context.getString(R.string.stp_cast_wifi_searching), null), Ui.weight());
        } else if (mFound.isEmpty()) {
            LinearLayout row = Ui.cardRow(card);
            row.addView(icon(context, R.drawable.stp_ic_search, Ui.SUB));
            row.addView(Ui.labels(context, context.getString(R.string.stp_cast_wifi_none), context.getString(R.string.stp_cast_wifi_none_sub)), Ui.weight());
            Ui.clickable(row, 0, v -> {
                startSearch();
                showScreens();
            });
        }

        LinearLayout linkRow = Ui.cardRow(card);
        linkRow.addView(icon(context, R.drawable.stp_ic_add, Ui.TEXT));
        linkRow.addView(Ui.labels(context, context.getString(R.string.stp_cast_link), context.getString(R.string.stp_cast_link_sub)), Ui.weight());
        Ui.clickable(linkRow, 0, v -> showLink(true));

        column.addView(card, Ui.matchWrap());
        if (mWifiError != null) {
            TextView error = Ui.text(context, mWifiError, 14, Ui.LIVE, false);
            error.setPadding(Ui.dp(context, 6), Ui.dp(context, 12), Ui.dp(context, 6), 0);
            column.addView(error, Ui.matchWrap());
        }
        column.addView(hint(context, context.getString(R.string.stp_cast_hint)), Ui.matchWrap());
        setPage(column);
    }

    /** Looks for SmartTube TVs on this Wi-Fi; the list redraws when the search ends. */
    private void startSearch() {
        mSearching = true;
        mWifiError = null;
        mCast.discover(devices -> {
            mSearching = false;
            mSearched = true;
            mFound = devices;
            if (mDialog.isShowing() && mShowingScreens) {
                showScreens();
            }
        });
    }

    /** Links a TV found on Wi-Fi (no code needed) and plays there. */
    private void linkOverWifi(DialClient.Device device) {
        if (mLinkingId != null) {
            return;
        }
        mLinkingId = device.id;
        mWifiError = null;
        showScreens();

        mCast.pairOverWifi(device, new CastManager.PairCallback() {
            @Override
            public void onPaired(LoungeClient.Screen screen) {
                mLinkingId = null;
                if (!mDialog.isShowing()) {
                    return; // closed meanwhile: the TV stays linked for next time
                }
                dismiss();
                mHost.onCastTo(screen);
            }

            @Override
            public void onPairFailed(String message) {
                mLinkingId = null;
                mWifiError = message;
                if (mDialog.isShowing() && mShowingScreens) {
                    showScreens();
                }
            }
        });
    }

    private void showLink(boolean canGoBack) {
        final Context context = mActivity;
        mShowingConnected = false;
        mShowingScreens = false;
        setHeader(context.getString(R.string.stp_cast_link), canGoBack ? this::showScreens : null);

        LinearLayout column = column(context);

        TextView steps = Ui.text(context, context.getString(R.string.stp_cast_steps), 15, Ui.SUB, false);
        steps.setPadding(Ui.dp(context, 4), 0, Ui.dp(context, 4), Ui.dp(context, 16));
        column.addView(steps, Ui.matchWrap());

        final EditText code = new EditText(context);
        code.setInputType(InputType.TYPE_CLASS_PHONE);
        code.setImeOptions(EditorInfo.IME_ACTION_GO);
        code.setSingleLine(true);
        code.setGravity(Gravity.CENTER);
        code.setTextSize(26);
        code.setLetterSpacing(0.06f);
        code.setTextColor(Ui.TEXT);
        code.setHintTextColor(Ui.OUTLINE);
        code.setHint(R.string.stp_cast_code_hint);
        code.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        code.setBackground(Ui.round(Ui.CARD_HI, Ui.dp(context, 16)));
        code.setPadding(Ui.dp(context, 12), Ui.dp(context, 14), Ui.dp(context, 12), Ui.dp(context, 14));
        column.addView(code, Ui.matchWrap());

        final TextView error = Ui.text(context, "", 14, Ui.LIVE, false);
        error.setPadding(Ui.dp(context, 4), Ui.dp(context, 10), Ui.dp(context, 4), 0);
        error.setVisibility(View.GONE);
        column.addView(error, Ui.matchWrap());

        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        actions.setPadding(0, Ui.dp(context, 16), 0, 0);
        final ProgressBar spinner = Ui.spinner(context);
        spinner.setVisibility(View.GONE);
        actions.addView(spinner, new LinearLayout.LayoutParams(Ui.dp(context, 28), Ui.dp(context, 28)));
        final TextView link = Ui.pill(context, context.getString(R.string.stp_cast_link_button));
        Ui.stylePill(link, true);
        LinearLayout.LayoutParams linkLp = Ui.wrap();
        linkLp.leftMargin = Ui.dp(context, 14);
        actions.addView(link, linkLp);
        column.addView(actions, Ui.matchWrap());

        final Runnable updateButton = () -> {
            boolean ready = digits(code.getText()).length() == 12 && spinner.getVisibility() != View.VISIBLE;
            link.setEnabled(ready);
            link.setAlpha(ready ? 1f : 0.4f);
        };

        code.addTextChangedListener(new TextWatcher() {
            private boolean mFormatting;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (mFormatting) {
                    return;
                }
                String digits = digits(s);
                if (digits.length() > 12) {
                    digits = digits.substring(0, 12);
                }
                String formatted = format(digits);
                if (!formatted.equals(s.toString())) {
                    mFormatting = true;
                    s.replace(0, s.length(), formatted);
                    mFormatting = false;
                }
                error.setVisibility(View.GONE);
                updateButton.run();
            }
        });

        final Runnable submit = () -> {
            String digits = digits(code.getText());
            if (digits.length() != 12 || spinner.getVisibility() == View.VISIBLE) {
                return;
            }
            spinner.setVisibility(View.VISIBLE);
            error.setVisibility(View.GONE);
            code.setEnabled(false);
            updateButton.run();
            mCast.pair(digits, new CastManager.PairCallback() {
                @Override
                public void onPaired(LoungeClient.Screen screen) {
                    hideKeyboard(code);
                    dismiss();
                    mHost.onCastTo(screen);
                }

                @Override
                public void onPairFailed(String message) {
                    spinner.setVisibility(View.GONE);
                    code.setEnabled(true);
                    error.setText(message);
                    error.setVisibility(View.VISIBLE);
                    updateButton.run();
                }
            });
        };

        link.setOnClickListener(v -> submit.run());
        code.setOnEditorActionListener((v, actionId, event) -> {
            submit.run();
            return true;
        });
        updateButton.run();

        setPage(column);
        code.requestFocus();
        code.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(code, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 250);
    }

    private void showConnected() {
        Context context = mActivity;
        mShowingConnected = true;
        mShowingScreens = false;
        String name = mCast.getScreenName() != null ? mCast.getScreenName() : "TV";
        setHeader(name, null);

        LinearLayout column = column(context);

        TextView status = Ui.text(context, statusText(context, mCast), 15, mCast.isScreenOffline() ? Ui.WARN : Ui.SUB, false);
        status.setPadding(Ui.dp(context, 4), 0, Ui.dp(context, 4), Ui.dp(context, 14));
        column.addView(status, Ui.matchWrap());

        LinearLayout card = Ui.card(context);

        LinearLayout stop = Ui.cardRow(card);
        stop.addView(icon(context, R.drawable.stp_ic_cast, Ui.TEXT));
        stop.addView(Ui.labels(context, context.getString(R.string.stp_cast_stop), context.getString(R.string.stp_cast_stop_sub)), Ui.weight());
        Ui.clickable(stop, 0, v -> {
            dismiss();
            mHost.onStopCasting();
        });

        LinearLayout leave = Ui.cardRow(card);
        leave.addView(icon(context, R.drawable.stp_ic_tv, Ui.TEXT));
        leave.addView(Ui.labels(context, context.getString(R.string.stp_cast_disconnect), context.getString(R.string.stp_cast_disconnect_sub)), Ui.weight());
        Ui.clickable(leave, 0, v -> {
            dismiss();
            mCast.stop(false);
        });

        LinearLayout other = Ui.cardRow(card);
        other.addView(icon(context, R.drawable.stp_ic_add, Ui.TEXT));
        other.addView(Ui.labels(context, context.getString(R.string.stp_cast_other_tv), null), Ui.weight());
        Ui.clickable(other, 0, v -> showScreens());

        column.addView(card, Ui.matchWrap());
        setPage(column);
    }

    /** One line about the session, for the sheet and the player. */
    public static String statusText(Context context, CastManager cast) {
        String name = cast.getScreenName() != null ? cast.getScreenName() : "TV";
        switch (cast.getState()) {
            case CONNECTING:
                return context.getString(R.string.stp_cast_connecting, name);
            case RECONNECTING:
                return context.getString(R.string.stp_cast_reconnecting, name);
            default:
                if (cast.isScreenOffline()) {
                    return context.getString(R.string.stp_cast_offline, name);
                }
                if (cast.isTvLoading()) {
                    return context.getString(R.string.stp_cast_starting, name);
                }
                return context.getString(cast.isTvPlaying() ? R.string.stp_cast_playing_on : R.string.stp_cast_paused, name);
        }
    }

    // Helpers

    private void setHeader(CharSequence title, Runnable back) {
        mTitle.setText(title);
        mBackAction = back;
        mBack.setVisibility(back != null ? View.VISIBLE : View.GONE);
        mTitle.setPadding(Ui.dp(mActivity, back != null ? 8 : 16), 0, Ui.dp(mActivity, 8), 0);
    }

    private void setPage(View content) {
        mPage.removeAllViews();
        ScrollView scroll = new ScrollView(mActivity);
        scroll.addView(content);
        mPage.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private static LinearLayout column(Context context) {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(Ui.dp(context, 16), Ui.dp(context, 4), Ui.dp(context, 16), Ui.dp(context, 4));
        return column;
    }

    private static ImageView icon(Context context, int res, int tint) {
        ImageView icon = new ImageView(context);
        icon.setImageResource(res);
        icon.setImageTintList(android.content.res.ColorStateList.valueOf(tint));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(context, 24), Ui.dp(context, 24));
        lp.rightMargin = Ui.dp(context, 16);
        icon.setLayoutParams(lp);
        return icon;
    }

    private static TextView hint(Context context, CharSequence text) {
        TextView hint = Ui.text(context, text, 13, Ui.SUB, false);
        hint.setPadding(Ui.dp(context, 6), Ui.dp(context, 12), Ui.dp(context, 6), 0);
        return hint;
    }

    private static String digits(CharSequence text) {
        return text != null ? text.toString().replaceAll("[^0-9]", "") : "";
    }

    private static String format(String digits) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && i % 3 == 0) {
                result.append(' ');
            }
            result.append(digits.charAt(i));
        }
        return result.toString();
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) mActivity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }
}
