package com.jk.smarttubephone.ui.search;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jk.smarttubephone.R;
import com.jk.smarttubephone.ui.Ui;
import com.jk.smarttubephone.ui.base.PhoneActivity;
import com.jk.smarttubephone.ui.widget.PresenterVideoListener;
import com.jk.smarttubephone.ui.widget.StatusLayer;
import com.jk.smarttubephone.ui.widget.VideoGridView;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.search.MediaServiceSearchTagProvider;
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData;
import com.liskovsoft.smartyoutubetv2.common.app.views.SearchView;

import java.util.ArrayList;
import java.util.List;

/**
 * Search: a field with history/autocomplete suggestions, voice input and filters, results in a grid.
 */
public class SearchFragment extends Fragment implements SearchView, PhoneActivity.OnFinishListener {
    private static final int REQUEST_VOICE = 4123;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final List<Tag> mTags = new ArrayList<>();
    private SearchPresenter mPresenter;
    private MediaServiceSearchTagProvider mTagsProvider;
    private EditText mField;
    private ImageView mClear;
    private ScrollView mSuggestionsScroll;
    private LinearLayout mSuggestions;
    private VideoGridView mResults;
    private StatusLayer mStatus;
    private String mSubmittedQuery;
    private boolean mIgnoreTextChange;
    private boolean mIsFragmentCreated;
    private final Runnable mLoadTags = this::loadTags;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null);

        mIsFragmentCreated = true;
        mPresenter = SearchPresenter.instance(getContext());
        mPresenter.setView(this);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context context = inflater.getContext();

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout top = new LinearLayout(context);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(context, 8), Ui.dp(context, 12), Ui.dp(context, 12), Ui.dp(context, 10));

        ImageView back = Ui.iconButton(context, R.drawable.stp_ic_back, 44, 0);
        back.setContentDescription(context.getString(R.string.stp_cd_back));
        back.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        });
        top.addView(back);

        FrameLayout fieldBox = new FrameLayout(context);
        fieldBox.setBackground(Ui.round(Ui.CARD, Ui.dp(context, 24)));

        mField = new EditText(context);
        mField.setBackground(null);
        mField.setHint(R.string.stp_search_hint);
        mField.setHintTextColor(Ui.SUB);
        mField.setTextColor(Ui.TEXT);
        mField.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        mField.setSingleLine(true);
        // "Disable typing corrections" in the search settings
        boolean noCorrections = SearchData.instance(context).isTypingCorrectionDisabled();
        mField.setInputType(InputType.TYPE_CLASS_TEXT | (noCorrections ?
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD :
                InputType.TYPE_TEXT_FLAG_AUTO_CORRECT));
        mField.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        mField.setPadding(Ui.dp(context, 18), 0, Ui.dp(context, 44), 0);
        mField.setOnEditorActionListener((v, actionId, event) -> {
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEARCH || enter) {
                submit(mField.getText().toString());
                return true;
            }
            return false;
        });
        mField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                mClear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                if (!mIgnoreTextChange) {
                    showSuggestions(true);
                    mHandler.removeCallbacks(mLoadTags);
                    mHandler.postDelayed(mLoadTags, 150);
                }
            }
        });
        mField.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                showSuggestions(true);
                loadTags();
            }
        });
        fieldBox.addView(mField, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 48)));

        mClear = Ui.iconButton(context, R.drawable.stp_ic_close, 40, 0);
        mClear.setContentDescription(context.getString(R.string.stp_cd_clear));
        mClear.setImageTintList(ColorStateList.valueOf(Ui.SUB));
        mClear.setVisibility(View.GONE);
        mClear.setOnClickListener(v -> {
            mField.setText("");
            focusField();
        });
        FrameLayout.LayoutParams clearLp = Ui.frame(Ui.dp(context, 40), Ui.dp(context, 40), Gravity.END | Gravity.CENTER_VERTICAL);
        clearLp.rightMargin = Ui.dp(context, 4);
        fieldBox.addView(mClear, clearLp);

        top.addView(fieldBox, new LinearLayout.LayoutParams(0, Ui.dp(context, 48), 1f));

        ImageView mic = Ui.iconButton(context, R.drawable.stp_ic_mic, 44, Ui.CARD);
        mic.setContentDescription(context.getString(R.string.stp_cd_voice));
        mic.setOnClickListener(v -> startVoiceRecognition());
        LinearLayout.LayoutParams micLp = new LinearLayout.LayoutParams(Ui.dp(context, 44), Ui.dp(context, 44));
        micLp.leftMargin = Ui.dp(context, 8);
        top.addView(mic, micLp);

        ImageView filters = Ui.iconButton(context, R.drawable.stp_ic_settings, 44, Ui.CARD);
        filters.setContentDescription(context.getString(R.string.stp_cd_filters));
        filters.setOnClickListener(v -> mPresenter.onSearchSettingsClicked());
        LinearLayout.LayoutParams filtersLp = new LinearLayout.LayoutParams(Ui.dp(context, 44), Ui.dp(context, 44));
        filtersLp.leftMargin = Ui.dp(context, 8);
        top.addView(filters, filtersLp);

        root.addView(top, Ui.matchWrap());

        FrameLayout content = new FrameLayout(context);

        PresenterVideoListener listener = new PresenterVideoListener(mPresenter);
        mResults = new VideoGridView(context, listener);
        listener.setRetry(lastItem -> mResults.retryScrollEndLater());
        content.addView(mResults, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mStatus = new StatusLayer(context);
        content.addView(mStatus, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mSuggestionsScroll = new ScrollView(context);
        mSuggestionsScroll.setBackgroundColor(Ui.BG);
        mSuggestionsScroll.setClickable(true);
        mSuggestions = new LinearLayout(context);
        mSuggestions.setOrientation(LinearLayout.VERTICAL);
        mSuggestions.setPadding(Ui.dp(context, 8), 0, Ui.dp(context, 8), Ui.dp(context, 24));
        mSuggestionsScroll.addView(mSuggestions, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(mSuggestionsScroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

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

    // SearchView

    @Override
    public void updateSearch(VideoGroup group) {
        if (group == null) {
            return;
        }

        if (group.getAction() == VideoGroup.ACTION_REPLACE) {
            mResults.clear();
        }

        mResults.apply(group);

        if (!mResults.isEmpty()) {
            mStatus.hideError();
            refreshLoading();
        }
    }

    @Override
    public void clearSearch() {
        mResults.clear();
    }

    @Override
    public void clearSearchTags() {
        mTags.clear();
        renderTags();
    }

    @Override
    public void removeSearchTag(Tag tag) {
        mTags.remove(tag);
        renderTags();
    }

    @Override
    public void setTagsProvider(MediaServiceSearchTagProvider provider) {
        mTagsProvider = provider;
    }

    @Override
    public void showProgressBar(boolean show) {
        mHandler.post(() -> {
            if (mStatus != null) {
                mStatus.showLoading(show, mResults.isEmpty());
            }
        });
    }

    @Override
    public void startSearch(String searchText) {
        if (mField == null) {
            return;
        }

        if (!TextUtils.isEmpty(searchText)) {
            setFieldText(searchText);
            submit(searchText);
        } else {
            mField.selectAll();
            showSuggestions(true);
            loadTags();
            focusField();
        }
    }

    @Override
    public String getSearchText() {
        if (mField == null) {
            return mSubmittedQuery;
        }
        String text = mField.getText().toString();
        return TextUtils.isEmpty(text) ? mSubmittedQuery : text;
    }

    @Override
    public void startVoiceRecognition() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.stp_search_hint));
        try {
            startActivityForResult(intent, REQUEST_VOICE);
        } catch (ActivityNotFoundException e) {
            focusField();
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_VOICE && resultCode == Activity.RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                setFieldText(results.get(0));
                submit(results.get(0));
            }
        }
    }

    @Override
    public void finishReally() {
        if (getActivity() instanceof PhoneActivity) {
            ((PhoneActivity) getActivity()).finishReally();
        }
    }

    // Internals

    private void submit(String query) {
        if (TextUtils.isEmpty(query) || TextUtils.isEmpty(query.trim())) {
            return;
        }

        mSubmittedQuery = query.trim();
        showSuggestions(false);
        hideKeyboard();
        mField.clearFocus();
        mPresenter.onSearch(mSubmittedQuery);
    }

    private void setFieldText(String text) {
        mIgnoreTextChange = true;
        mField.setText(text);
        mField.setSelection(mField.getText().length());
        mIgnoreTextChange = false;
    }

    private void loadTags() {
        if (mTagsProvider == null || mField == null) {
            return;
        }

        final String query = mField.getText().toString();
        mTagsProvider.search(query, results -> mHandler.post(() -> {
            if (mField == null || !query.equals(mField.getText().toString())) {
                return; // outdated
            }
            mTags.clear();
            if (results != null) {
                mTags.addAll(results);
            }
            renderTags();
        }));
    }

    private void renderTags() {
        if (mSuggestions == null) {
            return;
        }

        mSuggestions.removeAllViews();
        Context context = mSuggestions.getContext();

        for (final Tag tag : mTags) {
            if (tag == null || TextUtils.isEmpty(tag.tag)) {
                continue;
            }

            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(context, 14), Ui.dp(context, 12), Ui.dp(context, 8), Ui.dp(context, 12));

            ImageView icon = new ImageView(context);
            icon.setImageResource(R.drawable.stp_ic_search);
            icon.setImageTintList(ColorStateList.valueOf(Ui.SUB));
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(Ui.dp(context, 20), Ui.dp(context, 20));
            iconLp.rightMargin = Ui.dp(context, 16);
            row.addView(icon, iconLp);

            TextView text = Ui.lines(Ui.text(context, tag.tag, 16, Ui.TEXT, false), 2);
            row.addView(text, Ui.weight());

            ImageView fill = Ui.iconButton(context, R.drawable.stp_ic_back, 36, 0);
            fill.setContentDescription(context.getString(R.string.stp_cd_fill));
            fill.setRotation(45);
            fill.setImageTintList(ColorStateList.valueOf(Ui.SUB));
            fill.setOnClickListener(v -> {
                setFieldText(tag.tag + " ");
                loadTags();
            });
            row.addView(fill, new LinearLayout.LayoutParams(Ui.dp(context, 36), Ui.dp(context, 36)));

            Ui.clickable(row, Ui.dp(context, 14), v -> {
                setFieldText(tag.tag);
                submit(tag.tag);
            });
            row.setOnLongClickListener(v -> {
                mPresenter.onTagLongClicked(tag);
                return true;
            });

            mSuggestions.addView(row, Ui.matchWrap());
        }
    }

    private void showSuggestions(boolean show) {
        if (mSuggestionsScroll == null) {
            return;
        }
        // Keep results visible when there's nothing to suggest
        boolean visible = show && (mResults.isEmpty() || mField.hasFocus());
        mSuggestionsScroll.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void focusField() {
        mField.requestFocus();
        mField.post(() -> {
            InputMethodManager imm = (InputMethodManager) mField.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(mField, InputMethodManager.SHOW_IMPLICIT);
            }
        });
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) mField.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(mField.getWindowToken(), 0);
        }
    }

    private void refreshLoading() {
        if (mStatus != null && mStatus.isLoading()) {
            mStatus.showLoading(true, mResults.isEmpty());
        }
    }
}
