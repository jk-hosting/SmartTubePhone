package com.jk.smarttubephone.ui.dialog;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.AppDialogView;
import com.liskovsoft.smartyoutubetv2.common.utils.MessageHelpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Bottom sheet that renders the shared option dialogs (settings, video menus, quality, speed,
 * comments, chat...). Nested dialogs stack up as pages with a back arrow.
 */
public class AppDialogFragment extends Fragment implements AppDialogView {
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final List<Page> mStack = new ArrayList<>();
    private AppDialogPresenter mPresenter;
    private FrameLayout mRoot;
    private View mScrim;
    private LinearLayout mSheet;
    private ImageView mBack;
    private TextView mTitle;
    private MaxHeightFrame mPageFrame;
    private boolean mIsTransparent;
    private boolean mIsOverlay;
    private boolean mIsPaused;
    private boolean mShownOnce;
    private int mId;

    /** One screen of the sheet. */
    abstract static class Page {
        CharSequence title;
        View view;
        boolean tall;

        abstract View create(Context context);

        /** Called when the page shows again after a nested page closed. */
        void refresh() {
        }

        void destroy() {
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null);

        mPresenter = AppDialogPresenter.instance(getActivity());
        mPresenter.setView(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context context = inflater.getContext();

        mRoot = new FrameLayout(context);

        mScrim = new View(context);
        mScrim.setBackgroundColor(0x99000000);
        mScrim.setOnClickListener(v -> finish());
        mScrim.setAlpha(0f);
        mRoot.addView(mScrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mSheet = new LinearLayout(context);
        mSheet.setOrientation(LinearLayout.VERTICAL);
        mSheet.setClickable(true); // don't let taps fall through to the scrim
        float radius = Ui.dp(context, 28);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Ui.BG);
        bg.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
        mSheet.setBackground(bg);
        mSheet.setPadding(0, 0, 0, Ui.dp(context, 12));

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
        mBack.setOnClickListener(v -> goBack());
        header.addView(mBack);
        mTitle = Ui.lines(Ui.text(context, "", 19, Ui.TEXT, true), 2);
        mTitle.setPadding(Ui.dp(context, 8), 0, Ui.dp(context, 8), 0);
        header.addView(mTitle, Ui.weight());
        ImageView close = Ui.iconButton(context, R.drawable.stp_ic_close, 44, 0);
        close.setContentDescription(context.getString(R.string.stp_cd_close));
        close.setOnClickListener(v -> finish());
        header.addView(close);
        mSheet.addView(header, Ui.matchWrap());

        mPageFrame = new MaxHeightFrame(context);
        mSheet.addView(mPageFrame, Ui.matchWrap());

        FrameLayout.LayoutParams sheetLp = new FrameLayout.LayoutParams(sheetWidth(context), ViewGroup.LayoutParams.WRAP_CONTENT);
        sheetLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        mRoot.addView(mSheet, sheetLp);

        return mRoot;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        // Concurrency between dialogs: make sure the presenter talks to this view
        mPresenter.setView(this);
        mPresenter.onViewInitialized();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        if (mSheet != null) {
            ViewGroup.LayoutParams lp = mSheet.getLayoutParams();
            lp.width = sheetWidth(mSheet.getContext());
            mSheet.setLayoutParams(lp);
            updatePageHeight();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        mIsPaused = true;
    }

    @Override
    public void onResume() {
        super.onResume();
        mIsPaused = false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mHandler.removeCallbacksAndMessages(null);

        for (Page page : mStack) {
            page.destroy();
        }
        mStack.clear();

        if (mPresenter.getView() == this) {
            mPresenter.onViewDestroyed();
        }
    }

    /** Called by the activity when the dialog is closing for good. */
    public void onFinish() {
        mPresenter.onFinish();
    }

    // AppDialogView

    @Override
    public void show(List<OptionCategory> categories, CharSequence title, boolean isExpandable, boolean isTransparent, boolean isOverlay, int id) {
        if (getActivity() == null || mRoot == null) {
            return;
        }

        boolean stackIsEmpty = mStack.isEmpty();
        mIsTransparent = stackIsEmpty ? isTransparent : mIsTransparent;
        mIsOverlay = isOverlay;
        mId = id;

        if (categories == null) {
            categories = Collections.emptyList();
        }

        // Leave out the TV-only options
        categories = PhoneSettings.filter(getContext(), categories);

        if (isExpandable && categories.size() == 1) {
            OptionCategory category = categories.get(0);

            if (category.type == OptionCategory.TYPE_SINGLE_BUTTON) {
                // Same as the TV app: a lone button is pressed right away
                if (category.options != null && !category.options.isEmpty()) {
                    category.options.get(0).onSelect(true);
                }
                closeIfStillEmpty();
                return;
            }

            if (category.type != OptionCategory.TYPE_SINGLE_SWITCH && category.options != null) {
                push(createCategoryPage(category, title != null ? title : category.title));
                return;
            }
        }

        push(new CategoriesPage(categories, title));
    }

    @Override
    public void finish() {
        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    @Override
    public void goBack() {
        if (canGoBack()) {
            Page top = mStack.remove(mStack.size() - 1);
            top.destroy();
            Page previous = mStack.get(mStack.size() - 1);
            previous.refresh();
            showPage(previous, false);
        } else {
            finish();
        }
    }

    @Override
    public void clearBackstack() {
        while (mStack.size() > 1) {
            mStack.remove(0).destroy();
        }
        updateHeader();
    }

    @Override
    public boolean canGoBack() {
        return mStack.size() > 1;
    }

    @Override
    public boolean isShown() {
        return isVisible() && !mIsPaused;
    }

    @Override
    public boolean isTransparent() {
        return mIsTransparent;
    }

    @Override
    public boolean isOverlay() {
        return mIsOverlay;
    }

    @Override
    public boolean isPaused() {
        return mIsPaused;
    }

    @Override
    public int getViewId() {
        return mId;
    }

    // Pages

    void push(Page page) {
        mStack.add(page);
        showPage(page, true);
    }

    private void showPage(Page page, boolean forward) {
        if (mPageFrame == null) {
            return;
        }

        Context context = mPageFrame.getContext();

        if (page.view == null) {
            page.view = page.create(context);
        }

        mPageFrame.removeAllViews();
        if (page.view.getParent() instanceof ViewGroup) {
            ((ViewGroup) page.view.getParent()).removeView(page.view);
        }
        mPageFrame.addView(page.view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                page.tall ? ViewGroup.LayoutParams.MATCH_PARENT : ViewGroup.LayoutParams.WRAP_CONTENT));
        updatePageHeight();
        updateHeader();
        applyTransparency();

        if (!mShownOnce) {
            mShownOnce = true;
            animateIn();
        } else {
            page.view.setAlpha(0f);
            page.view.setTranslationX((forward ? 1 : -1) * Ui.dp(context, 24));
            page.view.animate().alpha(1f).translationX(0).setDuration(180).setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    private void updateHeader() {
        if (mStack.isEmpty() || mTitle == null) {
            return;
        }
        Page top = mStack.get(mStack.size() - 1);
        mTitle.setText(top.title);
        mTitle.setVisibility(top.title == null || top.title.length() == 0 ? View.INVISIBLE : View.VISIBLE);
        mBack.setVisibility(canGoBack() ? View.VISIBLE : View.GONE);
        mTitle.setPadding(Ui.dp(mTitle.getContext(), canGoBack() ? 4 : 12), 0, Ui.dp(mTitle.getContext(), 8), 0);
    }

    private void updatePageHeight() {
        if (mPageFrame == null || mStack.isEmpty()) {
            return;
        }
        Page top = mStack.get(mStack.size() - 1);
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int max = (int) (screenHeight * 0.78f) - Ui.dp(mPageFrame.getContext(), 80);
        mPageFrame.setMaxHeight(max);
        mPageFrame.setFixedHeight(top.tall ? max : -1);
    }

    private void applyTransparency() {
        if (mScrim != null) {
            mScrim.setBackgroundColor(mIsTransparent ? 0x33000000 : 0x99000000);
        }
    }

    private void animateIn() {
        mSheet.post(() -> {
            mSheet.setTranslationY(mSheet.getHeight() > 0 ? mSheet.getHeight() : Ui.dp(mSheet.getContext(), 400));
            mSheet.animate().translationY(0).setDuration(240).setInterpolator(new DecelerateInterpolator(2f)).start();
            ObjectAnimator.ofFloat(mScrim, View.ALPHA, 0f, 1f).setDuration(200).start();
        });
    }

    private void closeIfStillEmpty() {
        mHandler.postDelayed(() -> {
            if (mStack.isEmpty() && getActivity() != null && !mPresenter.isDialogShown()) {
                finish();
            }
        }, 400);
    }

    private int sheetWidth(Context context) {
        int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
        int max = Ui.dp(context, 600);
        return screenWidth > max ? max : ViewGroup.LayoutParams.MATCH_PARENT;
    }

    Page createCategoryPage(OptionCategory category, CharSequence title) {
        switch (category.type) {
            case OptionCategory.TYPE_RADIO_LIST:
                return new OptionsPage(category, title, DialogRows.MARK_RADIO);
            case OptionCategory.TYPE_CHECKBOX_LIST:
                return new OptionsPage(category, title, DialogRows.MARK_CHECK);
            case OptionCategory.TYPE_LONG_TEXT:
                return new TextPage(category, title);
            case OptionCategory.TYPE_COMMENTS:
                return new CommentsPage(category.options.get(0).getCommentsReceiver(), title);
            case OptionCategory.TYPE_CHAT:
                return new ChatPage(category.options.get(0).getChatReceiver(), title);
            case OptionCategory.TYPE_STRING_LIST:
            default:
                return new OptionsPage(category, title, DialogRows.MARK_NONE);
        }
    }

    private static ScrollView scrollWithCard(Context context, LinearLayout card) {
        ScrollView scroll = new ScrollView(context);
        scroll.setClipToPadding(false);
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(Ui.dp(context, 14), Ui.dp(context, 4), Ui.dp(context, 14), Ui.dp(context, 8));
        Ui.roundClip(card, Ui.dp(context, 20));
        column.addView(card, Ui.matchWrap());
        scroll.addView(column, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    /** Root page: one row per category, switches and buttons inline. */
    private class CategoriesPage extends Page {
        private final List<OptionCategory> mCategories;
        private LinearLayout mCard;

        CategoriesPage(List<OptionCategory> categories, CharSequence title) {
            mCategories = categories;
            this.title = title;
        }

        @Override
        View create(Context context) {
            mCard = Ui.card(context);
            fill();
            return scrollWithCard(context, mCard);
        }

        @Override
        void refresh() {
            if (mCard != null) {
                mCard.removeAllViews();
                fill();
            }
        }

        private void fill() {
            for (final OptionCategory category : mCategories) {
                if (category == null || category.options == null) {
                    continue;
                }

                switch (category.type) {
                    case OptionCategory.TYPE_SINGLE_SWITCH: {
                        if (category.options.isEmpty()) {
                            break;
                        }
                        final OptionItem item = category.options.get(0);
                        Switch toggle = DialogRows.switchRow(mCard, item.getTitle(), item.getDescription(), item.isSelected());
                        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> item.onSelect(isChecked));
                        break;
                    }
                    case OptionCategory.TYPE_SINGLE_BUTTON: {
                        if (category.options.isEmpty()) {
                            break;
                        }
                        final OptionItem item = category.options.get(0);
                        // The only button that does something else when held: it asks why
                        boolean canHold = TextUtils.equals(item.getTitle(), getString(R.string.not_interested));
                        DialogRows.row(mCard, item.getTitle(), canHold ? getString(R.string.stp_hold_for_reason) : item.getDescription(),
                                DialogRows.MARK_NONE, false, v -> item.onSelect(true), canHold ? v -> {
                                    item.onLongPress();
                                    return true;
                                } : null);
                        break;
                    }
                    default: {
                        CharSequence summary = null;
                        if (category.type == OptionCategory.TYPE_RADIO_LIST) {
                            for (OptionItem item : category.options) {
                                if (item.isSelected()) {
                                    summary = item.getTitle();
                                    break;
                                }
                            }
                        }
                        DialogRows.row(mCard, category.title, summary, DialogRows.MARK_CHEVRON, false,
                                v -> push(createCategoryPage(category, category.title)), null);
                        break;
                    }
                }
            }
        }
    }

    /** Radio, checkbox and plain (action) lists. */
    private class OptionsPage extends Page {
        private final OptionCategory mCategory;
        private final int mMarkType;
        private final List<ImageView> mMarks = new ArrayList<>();
        private LinearLayout mCard;
        private OptionItem mRadioSelection;

        OptionsPage(OptionCategory category, CharSequence title, int markType) {
            mCategory = category;
            mMarkType = markType;
            this.title = title;
            if (markType == DialogRows.MARK_RADIO) {
                for (OptionItem item : category.options) {
                    if (item != null && item.isSelected()) {
                        mRadioSelection = item;
                        break;
                    }
                }
            }
        }

        @Override
        View create(Context context) {
            mCard = Ui.card(context);
            fill();
            return scrollWithCard(context, mCard);
        }

        @Override
        void refresh() {
            if (mCard != null) {
                mCard.removeAllViews();
                mMarks.clear();
                fill();
            }
        }

        private void fill() {
            for (final OptionItem item : mCategory.options) {
                if (item == null) {
                    continue;
                }
                int mark = mMarkType;
                if (mMarkType == DialogRows.MARK_NONE && item.isSelected()) {
                    mark = DialogRows.MARK_CHECK; // string lists can carry a selected entry
                }
                ImageView markView = DialogRows.row(mCard, item.getTitle(), item.getDescription(), mark, isMarked(item),
                        v -> onItemClicked(item), null);
                mMarks.add(markView);
            }
        }

        private void onItemClicked(OptionItem item) {
            Context context = mCard.getContext();

            if (mMarkType == DialogRows.MARK_RADIO) {
                // Stay on the list after a pick (TV behaviour); the presenter closes it if it wants to.
                // Only the picked item is told: the others' callbacks would re-apply their own value.
                mRadioSelection = item;
                item.onSelect(true);
                updateMarks();
                return;
            }

            boolean newState = !item.isSelected();

            if (newState) {
                OptionItem[] required = item.getRequired();
                if (required != null) {
                    for (OptionItem requiredItem : required) {
                        if (!requiredItem.isSelected()) {
                            MessageHelpers.showMessage(context, context.getString(R.string.require_checked, requiredItem.getTitle()));
                        }
                    }
                }

                OptionItem[] radio = item.getRadio();
                if (radio != null) {
                    for (OptionItem radioItem : radio) {
                        radioItem.onSelect(false);
                    }
                }
            }

            item.onSelect(newState);
            updateMarks();
        }

        private void updateMarks() {
            for (int i = 0; i < mMarks.size() && i < mCategory.options.size(); i++) {
                ImageView mark = mMarks.get(i);
                OptionItem item = mCategory.options.get(i);
                if (mark != null && item != null && mMarkType != DialogRows.MARK_NONE) {
                    DialogRows.setMark(mark, mMarkType, isMarked(item));
                }
            }
        }

        private boolean isMarked(OptionItem item) {
            return mMarkType == DialogRows.MARK_RADIO ? item == mRadioSelection : item.isSelected();
        }
    }

    /** Long description text (video info, changelog...). */
    private static class TextPage extends Page {
        private final OptionCategory mCategory;

        TextPage(OptionCategory category, CharSequence title) {
            mCategory = category;
            this.title = title;
        }

        @Override
        View create(Context context) {
            ScrollView scroll = new ScrollView(context);
            TextView text = Ui.text(context, mCategory.options.isEmpty() ? "" : mCategory.options.get(0).getTitle(), 15, Ui.TEXT, false);
            text.setPadding(Ui.dp(context, 20), Ui.dp(context, 4), Ui.dp(context, 20), Ui.dp(context, 16));
            text.setTextIsSelectable(true);
            text.setLinkTextColor(Ui.ACCENT);
            Linkify.addLinks(text, Linkify.WEB_URLS);
            text.setMovementMethod(LinkMovementMethod.getInstance());
            scroll.addView(text, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return scroll;
        }
    }
}
