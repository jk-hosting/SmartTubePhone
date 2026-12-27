package com.jk.smarttubephone.ui.browse;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.widget.EdgeFadeScrollView;
import com.jk.smarttubephone.ui.widget.Images;
import com.jk.smarttubephone.ui.widget.StatusLayer;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Home screen. Sections (Home, Subscriptions, History, pinned channels...) are pills under the
 * title; the selected one fills the rest of the screen.
 */
public class BrowseFragment extends Fragment implements BrowseView {
    private final List<BrowseSection> mSections = new ArrayList<>();
    private final List<TextView> mChipViews = new ArrayList<>();
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private BrowsePresenter mPresenter;
    private int mSelectedIndex = -1;
    private int mIndexBeforeSettings = -1;
    private SectionContent mContent;
    private BrowseSection mContentSection;
    private LinearLayout mChips;
    private HorizontalScrollView mChipsScroll;
    private LinearLayout mViewToggle;
    private TextView mViewToggleLabel;
    private ImageView mViewToggleIcon;
    private FrameLayout mContentFrame;
    private StatusLayer mStatus;
    private ImageView mAccountButton;
    private TextView mTitle;
    private Runnable mFocusTask;
    private boolean mIsFragmentCreated;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null);

        mIsFragmentCreated = true;
        mPresenter = BrowsePresenter.instance(getContext());
        mPresenter.setView(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context context = inflater.getContext();

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        // Title row
        LinearLayout top = new LinearLayout(context);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(context, 20), Ui.dp(context, 14), Ui.dp(context, 14), Ui.dp(context, 6));

        mTitle = Ui.lines(Ui.text(context, getString(R.string.stp_app_name), 26, Ui.TEXT, true), 1);
        top.addView(mTitle, Ui.weight());

        ImageView search = Ui.iconButton(context, R.drawable.stp_ic_search, 44, Ui.CARD);
        search.setContentDescription(context.getString(R.string.stp_cd_search));
        search.setOnClickListener(v -> SearchPresenter.instance(getContext()).startSearch(null));
        top.addView(search);

        mAccountButton = Ui.iconButton(context, R.drawable.stp_ic_account, 44, Ui.CARD);
        mAccountButton.setContentDescription(context.getString(R.string.stp_cd_account));
        // Settings live behind the account button (not in the pills); long press: accounts
        mAccountButton.setOnClickListener(v -> openSettings());
        mAccountButton.setOnLongClickListener(v -> {
            AccountSettingsPresenter.instance(getContext()).show();
            return true;
        });
        LinearLayout.LayoutParams accountLp = new LinearLayout.LayoutParams(Ui.dp(context, 44), Ui.dp(context, 44));
        accountLp.leftMargin = Ui.dp(context, 10);
        top.addView(mAccountButton, accountLp);

        root.addView(top, Ui.matchWrap());

        // Section pills
        // Section pills scroll on the left; the section's view menu keeps its own spot on the right
        LinearLayout pillsRow = new LinearLayout(context);
        pillsRow.setOrientation(LinearLayout.HORIZONTAL);
        pillsRow.setGravity(Gravity.CENTER_VERTICAL);

        // Fades into the background at an edge only while there are more pills that way
        mChipsScroll = new EdgeFadeScrollView(context, Ui.BG, Ui.dp(context, 28));
        mChipsScroll.setClipToPadding(false);
        mChipsScroll.setPadding(Ui.dp(context, 16), Ui.dp(context, 8), Ui.dp(context, 16), Ui.dp(context, 10));
        mChips = new LinearLayout(context);
        mChips.setOrientation(LinearLayout.HORIZONTAL);
        mChipsScroll.addView(mChips, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        pillsRow.addView(mChipsScroll, Ui.weight());

        mViewToggle = createViewToggle(context);
        pillsRow.addView(mViewToggle, Ui.wrap());

        root.addView(pillsRow, Ui.matchWrap());

        // Content
        mContentFrame = new FrameLayout(context);
        mStatus = new StatusLayer(context);
        mContentFrame.addView(mStatus, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(mContentFrame, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        rebuildChips();
        if (mContent != null) {
            attachContent(mContent);
        }

        return root;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mPresenter.onViewInitialized();
        updateBadge();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
        updateBadge();
    }

    @Override
    public void onPause() {
        super.onPause();

        mPresenter.onViewPaused();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mHandler.removeCallbacksAndMessages(null);
        mPresenter.onViewDestroyed();
    }

    // BrowseView

    @Override
    public void addSection(int index, BrowseSection section) {
        if (section == null) {
            return;
        }

        int existing = indexOf(section.getId());
        if (existing != -1 && (index == -1 || existing == index)) {
            return;
        }

        if (existing != -1) {
            mSections.remove(existing);
        }

        if (index < 0 || index > mSections.size()) {
            mSections.add(section);
        } else {
            mSections.add(index, section);
        }

        rebuildChips();
    }

    @Override
    public void removeSection(BrowseSection section) {
        if (section == null) {
            return;
        }

        int index = indexOf(section.getId());
        if (index == -1) {
            return;
        }

        mSections.remove(index);

        if (index == mSelectedIndex) {
            mSelectedIndex = -1;
        } else if (index < mSelectedIndex) {
            mSelectedIndex--;
        }

        rebuildChips();
    }

    @Override
    public void removeAllSections() {
        mSections.clear();
        mSelectedIndex = -1;
        rebuildChips();
    }

    @Override
    public void selectSection(int index, boolean focusOnContent) {
        if (index < 0 || mSections.isEmpty()) {
            return;
        }

        index = Math.min(index, mSections.size() - 1);
        BrowseSection section = mSections.get(index);

        boolean sameContent = mContent != null && mContentSection != null
                && mContentSection.getId() == section.getId() && mContentSection.getType() == section.getType();

        if (isSettings(section) && mSelectedIndex >= 0 && mSelectedIndex < mSections.size() && !isSettings(mSections.get(mSelectedIndex))) {
            mIndexBeforeSettings = mSelectedIndex;
        }

        mSelectedIndex = index;
        styleChips();
        scrollChipIntoView(index);

        if (!sameContent) {
            showContentFor(section);
        }

        scheduleSectionFocus(section);
    }

    @Override
    public void updateSection(VideoGroup group) {
        if (mContent == null || group == null) {
            return;
        }

        BrowseSection groupSection = group.getSection();
        if (groupSection != null && mContentSection != null && groupSection.getId() != mContentSection.getId()) {
            return; // a late update for a section the user already left
        }

        if (!group.isEmpty() && group.getAction() != VideoGroup.ACTION_REMOVE) {
            mStatus.hideError();
        }

        mContent.update(group);
        refreshLoadingState();
    }

    @Override
    public void updateSection(SettingsGroup group) {
        if (mContent == null || group == null) {
            return;
        }

        mStatus.hideError();
        mContent.update(group);
    }

    @Override
    public void clearSection(BrowseSection section) {
        if (mContent != null) {
            mContent.clear();
        }
    }

    @Override
    public void selectSectionItem(int index) {
        if (mContent != null && index >= 0) {
            mContent.setPosition(index);
        }
    }

    @Override
    public void selectSectionItem(Video item) {
        if (mContent != null && item != null) {
            mContent.selectItem(item);
        }
    }

    @Override
    public void showError(ErrorFragmentData data) {
        if (data == null || mStatus == null) {
            return;
        }

        mStatus.showError(data.getMessage(), data.getActionText(), data::onAction);
    }

    @Override
    public void showProgressBar(boolean show) {
        mHandler.post(() -> {
            if (mStatus != null) {
                mStatus.showLoading(show, isEmpty());
            }
        });
    }

    @Override
    public boolean isProgressBarShowing() {
        return mStatus != null && mStatus.isLoading();
    }

    @Override
    public void focusOnContent() {
        // Touch UI: nothing to focus
    }

    @Override
    public boolean isEmpty() {
        return mContent == null || mContent.isEmpty();
    }

    @Override
    public void updateBadge() {
        if (mAccountButton == null || getContext() == null) {
            return;
        }

        Account account = null;
        try {
            account = YouTubeServiceManager.instance().getSignInService().getSelectedAccount();
        } catch (Exception e) {
            // Not ready yet
        }

        String avatar = account != null ? account.getAvatarImageUrl() : null;

        if (avatar != null) {
            int pad = Ui.dp(getContext(), 4);
            mAccountButton.setPadding(pad, pad, pad, pad);
            mAccountButton.setImageTintList(null);
            Ui.circleClip(mAccountButton);
            Images.loadCircle(mAccountButton, avatar);
        } else {
            int pad = Ui.dp(getContext(), 10);
            mAccountButton.setPadding(pad, pad, pad, pad);
            Images.clear(mAccountButton);
            mAccountButton.setImageResource(R.drawable.stp_ic_account);
            mAccountButton.setImageTintList(android.content.res.ColorStateList.valueOf(Ui.TEXT));
        }
    }

    /** Back while the settings are open returns to the section they were opened from. */
    public boolean onBackPressed() {
        if (mSelectedIndex < 0 || mSelectedIndex >= mSections.size() || !isSettings(mSections.get(mSelectedIndex))) {
            return false;
        }

        int target = mIndexBeforeSettings >= 0 && mIndexBeforeSettings < mSections.size() && !isSettings(mSections.get(mIndexBeforeSettings)) ?
                mIndexBeforeSettings : firstContentIndex();
        if (target < 0) {
            return false;
        }

        selectSection(target, true);
        return true;
    }

    private void openSettings() {
        for (int i = 0; i < mSections.size(); i++) {
            if (isSettings(mSections.get(i))) {
                if (i == mSelectedIndex) {
                    onBackPressed(); // the button toggles
                } else {
                    selectSection(i, true);
                }
                return;
            }
        }

        // No settings section (shouldn't happen): at least the accounts
        AccountSettingsPresenter.instance(getContext()).show();
    }

    private int firstContentIndex() {
        for (int i = 0; i < mSections.size(); i++) {
            if (!isSettings(mSections.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private static boolean isSettings(BrowseSection section) {
        return section != null && (section.getType() == BrowseSection.TYPE_SETTINGS_GRID || section.getId() == MediaGroup.TYPE_SETTINGS);
    }

    // View menu (columns / list) for the current section

    private LinearLayout createViewToggle(Context context) {
        LinearLayout toggle = new LinearLayout(context);
        toggle.setOrientation(LinearLayout.HORIZONTAL);
        toggle.setGravity(Gravity.CENTER_VERTICAL);
        toggle.setPadding(Ui.dp(context, 10), Ui.dp(context, 8), Ui.dp(context, 14), Ui.dp(context, 8));
        Ui.clickable(toggle, Ui.dp(context, 16), v -> showViewMenu());
        toggle.setContentDescription(context.getString(R.string.stp_channels_view));
        toggle.setVisibility(View.GONE);

        mViewToggleLabel = Ui.text(context, "", 13, Ui.SUB, true);
        toggle.addView(mViewToggleLabel, Ui.wrap());

        mViewToggleIcon = new ImageView(context);
        mViewToggleIcon.setImageTintList(android.content.res.ColorStateList.valueOf(Ui.SUB));
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(Ui.dp(context, 18), Ui.dp(context, 18));
        iconLp.leftMargin = Ui.dp(context, 6);
        toggle.addView(mViewToggleIcon, iconLp);

        return toggle;
    }

    private void updateViewToggle() {
        if (mViewToggle == null) {
            return;
        }
        int[] options = mContent != null ? mContent.getViewOptions() : null;
        if (options == null) {
            mViewToggle.setVisibility(View.GONE);
            return;
        }
        int option = mContent.getViewOption();
        mViewToggleLabel.setText(viewLabel(option));
        mViewToggleIcon.setImageResource(option <= 1 ? R.drawable.stp_ic_list : R.drawable.stp_ic_grid);
        mViewToggle.setVisibility(View.VISIBLE);
    }

    private void showViewMenu() {
        final SectionContent content = mContent;
        int[] options = content != null ? content.getViewOptions() : null;
        if (options == null || getContext() == null) {
            return;
        }

        android.widget.PopupMenu menu = new android.widget.PopupMenu(getContext(), mViewToggleIcon, Gravity.END);
        android.view.Menu items = menu.getMenu();
        int current = content.getViewOption();
        for (int i = 0; i < options.length; i++) {
            android.view.MenuItem item = items.add(0, options[i], i, viewLabel(options[i]));
            item.setCheckable(true);
            item.setChecked(options[i] == current);
        }
        items.setGroupCheckable(0, true, true);
        menu.setOnMenuItemClickListener(item -> {
            if (content == mContent) {
                content.setViewOption(item.getItemId());
                updateViewToggle();
            }
            return true;
        });
        menu.show();
    }

    private String viewLabel(int option) {
        return option == 0 ? getString(R.string.stp_channels_list) : getString(R.string.stp_channels_columns, option);
    }

    // Internals

    private int indexOf(int sectionId) {
        for (int i = 0; i < mSections.size(); i++) {
            if (mSections.get(i).getId() == sectionId) {
                return i;
            }
        }
        return -1;
    }

    private void rebuildChips() {
        if (mChips == null) {
            return;
        }

        mChips.removeAllViews();
        mChipViews.clear();

        Context context = mChips.getContext();

        boolean first = true;

        for (int i = 0; i < mSections.size(); i++) {
            final BrowseSection section = mSections.get(i);

            if (isSettings(section)) {
                mChipViews.add(null); // opened from the account button
                continue;
            }

            TextView chip = Ui.pill(context, section.getTitle());
            final int index = i;
            chip.setOnClickListener(v -> onChipClicked(index));
            chip.setOnLongClickListener(v -> {
                mPresenter.onSectionLongPressed(section.getId());
                return true;
            });
            LinearLayout.LayoutParams lp = Ui.wrap();
            if (!first) {
                lp.leftMargin = Ui.dp(context, 8);
            }
            first = false;
            mChips.addView(chip, lp);
            mChipViews.add(chip);
        }

        styleChips();
    }

    private void styleChips() {
        for (int i = 0; i < mChipViews.size(); i++) {
            if (mChipViews.get(i) != null) {
                Ui.stylePill(mChipViews.get(i), i == mSelectedIndex);
            }
        }

        // The account button shows a ring while the settings are open
        if (mAccountButton != null) {
            boolean settingsShown = mSelectedIndex >= 0 && mSelectedIndex < mSections.size() && isSettings(mSections.get(mSelectedIndex));
            if (settingsShown) {
                android.graphics.drawable.GradientDrawable ring = new android.graphics.drawable.GradientDrawable();
                ring.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                ring.setStroke(Ui.dp(mAccountButton.getContext(), 2.5f), Ui.ACCENT);
                mAccountButton.setForeground(new android.graphics.drawable.LayerDrawable(
                        new android.graphics.drawable.Drawable[]{ring, Ui.rippleCircle()}));
            } else {
                mAccountButton.setForeground(Ui.rippleCircle());
            }
        }
    }

    private void scrollChipIntoView(final int index) {
        if (mChipsScroll == null || index < 0 || index >= mChipViews.size()) {
            return;
        }
        final View chip = mChipViews.get(index);
        if (chip == null) {
            return;
        }
        mChipsScroll.post(() -> {
            int left = chip.getLeft() - Ui.dp(chip.getContext(), 24);
            int right = chip.getRight() + Ui.dp(chip.getContext(), 24) - mChipsScroll.getWidth();
            int x = mChipsScroll.getScrollX();
            if (left < x) {
                mChipsScroll.smoothScrollTo(Math.max(0, left), 0);
            } else if (right > x) {
                mChipsScroll.smoothScrollTo(right, 0);
            }
        });
    }

    private void onChipClicked(int index) {
        if (index == mSelectedIndex && mContent != null) {
            // Tapping the current section again reloads it, like pressing it on the TV
            mContent.scrollToTop();
            if (index < mSections.size()) {
                scheduleSectionFocus(mSections.get(index));
            }
            return;
        }

        selectSection(index, true);
    }

    private void showContentFor(BrowseSection section) {
        Context context = getContext();
        if (context == null) {
            return;
        }

        SectionContent content;

        switch (section.getType()) {
            case BrowseSection.TYPE_ROW:
                content = new RowsContent(context, mPresenter);
                break;
            case BrowseSection.TYPE_SHORTS_GRID:
                content = new GridContent(context, mPresenter, true, section.getId(), true);
                break;
            case BrowseSection.TYPE_MULTI_GRID:
                content = new ChannelsContent(context, mPresenter);
                break;
            case BrowseSection.TYPE_SETTINGS_GRID:
                content = new SettingsContent(context);
                break;
            case BrowseSection.TYPE_ERROR:
            case BrowseSection.TYPE_GRID:
            default:
                content = new GridContent(context, mPresenter, false, section.getId(), section.getType() != BrowseSection.TYPE_ERROR);
                break;
        }

        if (mContent != null && mContentFrame != null) {
            mContentFrame.removeView(mContent.getView());
        }

        mContent = content;
        mContentSection = section;
        mStatus.hideError();
        attachContent(content);
        updateViewToggle();

        if (section.getType() == BrowseSection.TYPE_ERROR && section.getData() instanceof ErrorFragmentData) {
            showError((ErrorFragmentData) section.getData());
        }
    }

    private void attachContent(SectionContent content) {
        if (mContentFrame == null) {
            return;
        }
        View view = content.getView();
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        mContentFrame.addView(view, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void scheduleSectionFocus(final BrowseSection section) {
        if (mFocusTask != null) {
            mHandler.removeCallbacks(mFocusTask);
        }

        mFocusTask = () -> {
            mFocusTask = null;
            mPresenter.onSectionFocused(section.getId());
        };

        mHandler.postDelayed(mFocusTask, 60);
    }

    private void refreshLoadingState() {
        if (mStatus != null && mStatus.isLoading()) {
            mStatus.showLoading(true, isEmpty());
        }
    }
}
