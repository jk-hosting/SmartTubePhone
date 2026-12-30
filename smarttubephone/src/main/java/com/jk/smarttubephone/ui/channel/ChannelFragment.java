package com.jk.smarttubephone.ui.channel;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.base.PhoneActivity;
import com.jk.smarttubephone.ui.widget.PresenterVideoListener;
import com.jk.smarttubephone.ui.widget.RowsView;
import com.jk.smarttubephone.ui.widget.StatusLayer;
import com.jk.smarttubephone.ui.widget.VideoGridView;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelView;

import java.util.List;

/** A channel's page: its shelves (videos, playlists, shorts...) as rows, plus in-channel search. */
public class ChannelFragment extends Fragment implements ChannelView, PhoneActivity.OnFinishListener {
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private ChannelPresenter mPresenter;
    private ScreenHeader mHeader;
    private LinearLayout mSearchRow;
    private EditText mSearchField;
    private RowsView mRows;
    private LinearLayout mGridBox;
    private TextView mGridTitle;
    private VideoGridView mGrid;
    private int mGridRowId = -1;
    private StatusLayer mStatus;
    private boolean mIsFragmentCreated;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null);

        mIsFragmentCreated = true;
        mPresenter = ChannelPresenter.instance(getContext());
        mPresenter.setView(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context context = inflater.getContext();

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        mHeader = new ScreenHeader(context);
        mHeader.addAction(R.drawable.stp_ic_search, v -> toggleSearch());
        root.addView(mHeader, Ui.matchWrap());

        mSearchRow = new LinearLayout(context);
        mSearchRow.setOrientation(LinearLayout.HORIZONTAL);
        mSearchRow.setGravity(Gravity.CENTER_VERTICAL);
        mSearchRow.setPadding(Ui.dp(context, 16), 0, Ui.dp(context, 12), Ui.dp(context, 8));
        mSearchField = new EditText(context);
        mSearchField.setBackground(Ui.round(Ui.CARD, Ui.dp(context, 22)));
        mSearchField.setHint(R.string.stp_search_hint);
        mSearchField.setHintTextColor(Ui.SUB);
        mSearchField.setTextColor(Ui.TEXT);
        mSearchField.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        mSearchField.setSingleLine(true);
        mSearchField.setInputType(InputType.TYPE_CLASS_TEXT);
        mSearchField.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        mSearchField.setPadding(Ui.dp(context, 18), 0, Ui.dp(context, 18), 0);
        mSearchField.setOnEditorActionListener((v, actionId, event) -> {
            String query = mSearchField.getText().toString().trim();
            if (!TextUtils.isEmpty(query)) {
                hideKeyboard();
                mPresenter.onSearchSubmit(query);
            }
            return true;
        });
        mSearchRow.addView(mSearchField, new LinearLayout.LayoutParams(0, Ui.dp(context, 44), 1f));
        ImageView filters = Ui.iconButton(context, R.drawable.stp_ic_settings, 44, Ui.CARD);
        filters.setContentDescription(context.getString(R.string.stp_cd_filters));
        filters.setOnClickListener(v -> mPresenter.onSearchSettingsClicked());
        LinearLayout.LayoutParams filtersLp = new LinearLayout.LayoutParams(Ui.dp(context, 44), Ui.dp(context, 44));
        filtersLp.leftMargin = Ui.dp(context, 8);
        mSearchRow.addView(filters, filtersLp);
        mSearchRow.setVisibility(View.GONE);
        root.addView(mSearchRow, Ui.matchWrap());

        FrameLayout content = new FrameLayout(context);
        PresenterVideoListener listener = new PresenterVideoListener(mPresenter);
        mRows = new RowsView(context, listener);
        listener.setRetry(mRows::retryRowEnd);
        content.addView(mRows, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // A page with one shelf only (podcasts, some playlists) reads better as a scrolling grid
        mGridBox = new LinearLayout(context);
        mGridBox.setOrientation(LinearLayout.VERTICAL);
        mGridBox.setVisibility(View.GONE);
        mGridTitle = Ui.lines(Ui.text(context, "", 18, Ui.TEXT, true), 1);
        mGridTitle.setPadding(Ui.dp(context, 20), Ui.dp(context, 12), Ui.dp(context, 20), Ui.dp(context, 4));
        mGridBox.addView(mGridTitle, Ui.matchWrap());
        PresenterVideoListener gridListener = new PresenterVideoListener(mPresenter);
        mGrid = new VideoGridView(context, gridListener);
        gridListener.setRetry(lastItem -> mGrid.retryScrollEndLater());
        mGridBox.addView(mGrid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        content.addView(mGridBox, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        mStatus = new StatusLayer(context);
        content.addView(mStatus, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        updateHeader();

        return root;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mPresenter.onViewInitialized();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mHandler.removeCallbacksAndMessages(null);
        mPresenter.onViewDestroyed();
    }

    @Override
    public void onFinish() {
        mPresenter.onFinish();
    }

    // ChannelView

    @Override
    public void update(VideoGroup videoGroup) {
        if (videoGroup == null || mRows == null) {
            return;
        }

        mStatus.hideError();
        mRows.apply(videoGroup);
        syncGrid(videoGroup);
        updateHeader();
    }

    /** One shelf: show it as a grid. Two or more: the usual rows. */
    private void syncGrid(VideoGroup group) {
        List<RowsView.Row> rows = mRows.getRows();

        if (rows.size() != 1) {
            mGridRowId = -1;
            mGrid.clear();
            mGridBox.setVisibility(View.GONE);
            mRows.setVisibility(View.VISIBLE);
            return;
        }

        RowsView.Row row = rows.get(0);
        List<VideoGroup> groups = row.adapter.getAllGroups();

        if (mGridRowId != row.id) {
            // Fill the grid with what the row holds so far
            mGridRowId = row.id;
            mGrid.clear();
            boolean shorts = !groups.isEmpty() && groups.get(0).isShorts();
            mGrid.setShorts(shorts);
            String title = !groups.isEmpty() ? groups.get(0).getTitle() : null;
            mGridTitle.setText(title);
            mGridTitle.setVisibility(TextUtils.isEmpty(title) ? View.GONE : View.VISIBLE);
            for (VideoGroup item : groups) {
                mGrid.addGroup(item);
            }
        } else {
            int action = group.getAction();
            if (group.getId() == row.id || action == VideoGroup.ACTION_REMOVE ||
                    action == VideoGroup.ACTION_REMOVE_AUTHOR || action == VideoGroup.ACTION_SYNC) {
                mGrid.apply(group); // more items, removals, synced states
            }
        }

        mRows.setVisibility(View.GONE);
        mGridBox.setVisibility(View.VISIBLE);
    }

    @Override
    public void setPosition(int index) {
        if (mRows != null) {
            mRows.scrollToRow(index);
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        mHandler.post(() -> {
            if (mStatus != null) {
                mStatus.showLoading(show, mRows == null || mRows.isEmpty());
            }
        });
    }

    @Override
    public void clear() {
        if (mRows != null) {
            mRows.clear();
            mRows.setVisibility(View.VISIBLE);
        }
        if (mGrid != null) {
            mGrid.clear();
            mGridBox.setVisibility(View.GONE);
            mGridRowId = -1;
        }
        if (mStatus != null) {
            mStatus.hideError();
        }
        updateHeader();
    }

    @Override
    public void showLoadError(boolean notFound, Runnable onRetry) {
        if (mStatus == null) {
            return;
        }

        if (notFound) {
            mStatus.showError(getString(R.string.stp_channel_not_found), null, null);
        } else {
            mStatus.showError(getString(R.string.stp_channel_load_error), getString(R.string.stp_retry), onRetry);
        }
    }

    private void updateHeader() {
        if (mHeader == null) {
            return;
        }

        Video channel = mPresenter.getChannel();
        String title;
        String subtitle = null;

        if (channel != null) {
            title = Helpers.firstNonNull(channel.getAuthor(), channel.getTitle());
            subtitle = channel.subscriberCount;
        } else {
            String id = mPresenter.getChannelId();
            title = Helpers.startsWith(id, "@") ? id : "";
        }

        mHeader.setTitle(title, subtitle);
    }

    private void toggleSearch() {
        boolean show = mSearchRow.getVisibility() != View.VISIBLE;
        mSearchRow.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            mSearchField.requestFocus();
            InputMethodManager imm = (InputMethodManager) mSearchField.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(mSearchField, InputMethodManager.SHOW_IMPLICIT);
            }
        } else {
            hideKeyboard();
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) mSearchField.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(mSearchField.getWindowToken(), 0);
        }
    }
}
