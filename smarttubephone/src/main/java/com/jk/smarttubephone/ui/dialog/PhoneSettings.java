package com.jk.smarttubephone.ui.dialog;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.verify.domain.DomainVerificationManager;
import android.content.pm.verify.domain.DomainVerificationUserState;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import com.jk.smarttubephone.BuildConfig;
import com.jk.smarttubephone.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.utils.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Hides the shared TV settings that do nothing in the phone UI (remote control keys, TV layouts,
 * fixes for specific TV boxes...). Nothing is removed from the shared code: the options are only
 * left out when a dialog or the settings list is shown, and "Show TV-only settings" in About
 * brings them all back.
 * <p>
 * Also holds the phone app's own settings, shown under Settings → Phone.
 */
public final class PhoneSettings {
    private static final String PREFS = "smarttube_phone";
    private static final String KEY_SHOW_TV_SETTINGS = "show_tv_settings";
    private static final String KEY_SWIPE_LEVELS = "swipe_levels";
    private static final String KEY_POPUP_MESSAGES = "popup_messages";
    private static final String KEY_BACK_TWICE = "back_twice_to_close";
    private static final String PROJECT_URL = "https://github.com/jk-hosting/SmartTubePhone/releases";
    private static final String UPSTREAM_URL = "https://github.com/yuliskov/SmartTube";

    /** Titles of whole categories and of single options that have no effect on the phone. */
    private static final int[] HIDDEN = {
            // Main UI: TV layout, scaling and card options the phone cards don't use
            R.string.various_buttons,
            R.string.color_scheme,
            R.string.card_preview,
            R.string.cards_style,
            R.string.card_title_lines_num,
            R.string.card_text_scroll_factor,
            R.string.scale_ui,
            R.string.video_grid_scale,
            R.string.time_format,
            R.string.app_corner_clock,
            R.string.player_corner_clock,
            R.string.player_corner_ending_time,
            R.string.channels_old_look,
            R.string.channels_auto_load,
            R.string.fullscreen_mode,

            // Player: remote-control keys, TV player layout and overlays
            R.string.player_ok_button_behavior,
            R.string.player_seek_type,
            R.string.player_seek_preview,
            R.string.player_show_ending_time,
            R.string.player_buttons,
            R.string.suggestions_horizontally_scrolled,
            R.string.dont_resize_video_to_fit_dialog,
            R.string.place_chat_left,
            R.string.place_comments_left,
            R.string.player_number_key_seek,
            R.string.player_speed_button_old_behavior,
            R.string.player_show_clock,
            R.string.player_show_quality_info,
            R.string.player_show_quality_info_bitrate,
            R.string.player_global_focus,
            R.string.player_ui_animations,
            R.string.player_show_tooltips,
            R.string.player_button_long_click,

            // Player tweaks: fixes for specific TV devices and TV-only services
            R.string.playback_notifications_fix,
            R.string.oculus_quest_fix,
            R.string.ambilight_ratio_fix,
            R.string.amlogic_fix,
            R.string.tunneled_video_playback,
            R.string.sony_frame_drop_fix,
            R.string.amazon_frame_drop_fix,
            R.string.disable_channels_service,
            R.string.hide_settings_section,

            // General: remote keys and the TV screensaver (the phone has its own screen timeout)
            R.string.key_remapping,
            R.string.disable_ok_long_press,
            R.string.disable_screensaver,
            R.string.screen_dimming,

            // TV exit shortcuts: on the phone Back closes in one press (Settings → Phone has "twice")
            R.string.app_exit_shortcut,
            R.string.player_exit_shortcut,

            // Search: TV keyboard and voice remote
            R.string.speech_engine,
            R.string.keyboard_auto_show,
            R.string.keyboard_fix,
            R.string.focus_on_search_results,

            // Video menu: a QR code is for scanning a TV screen with a phone
            R.string.share_qr_link,
    };

    /** Settings list entries that only matter on a TV. */
    private static final int[] HIDDEN_SECTIONS = {
            R.string.auto_frame_rate,
            R.string.settings_remote_control,
    };

    private PhoneSettings() {
    }

    public static boolean isShowTvSettings(Context context) {
        return prefs(context).getBoolean(KEY_SHOW_TV_SETTINGS, false);
    }

    private static void setShowTvSettings(Context context, boolean show) {
        prefs(context).edit().putBoolean(KEY_SHOW_TV_SETTINGS, show).apply();
    }

    /** Fullscreen: drag at the left edge for brightness, at the right edge for volume. */
    public static boolean isSwipeLevels(Context context) {
        return prefs(context).getBoolean(KEY_SWIPE_LEVELS, true);
    }

    public static void setSwipeLevels(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_SWIPE_LEVELS, enabled).apply();
    }

    /** SmartTube's toasts (errors, confirmations, playback notes). */
    public static boolean isPopupMessages(Context context) {
        return prefs(context).getBoolean(KEY_POPUP_MESSAGES, true);
    }

    private static void setPopupMessages(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_POPUP_MESSAGES, enabled).apply();
        applyPopupMessages(context);
    }

    /** At app start and after a change: the toasts follow the setting. */
    public static void applyPopupMessages(Context context) {
        boolean enabled = isPopupMessages(context);
        MessageHelpers.setEnabled(enabled);
        if (!enabled) {
            MessageHelpers.cancelToasts();
        }
    }

    /** Back on the main screen asks for a second press before closing the app. */
    public static boolean isBackTwiceToClose(Context context) {
        return prefs(context).getBoolean(KEY_BACK_TWICE, false);
    }

    private static void setBackTwiceToClose(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_BACK_TWICE, enabled).apply();
    }

    /** Drops hidden categories and options from a dialog about to be shown. */
    public static List<OptionCategory> filter(Context context, List<OptionCategory> categories) {
        if (context == null || categories == null || categories.isEmpty() || isShowTvSettings(context)) {
            return categories;
        }

        Set<String> hidden = hiddenTitles(context);
        String playerMenu = context.getString(R.string.stp_player_menu);
        List<OptionCategory> result = new ArrayList<>(categories.size());

        for (OptionCategory category : categories) {
            if (category == null) {
                continue;
            }

            String title = category.title != null ? category.title.toString() : null;

            // The phone player's own menu: everything in it works
            if (playerMenu.equals(title)) {
                result.add(category);
                continue;
            }

            if (title != null && hidden.contains(title)) {
                continue;
            }

            if (category.options == null || category.type == OptionCategory.TYPE_LONG_TEXT ||
                    category.type == OptionCategory.TYPE_CHAT || category.type == OptionCategory.TYPE_COMMENTS) {
                result.add(category);
                continue;
            }

            List<OptionItem> kept = new ArrayList<>(category.options.size());
            for (OptionItem item : category.options) {
                CharSequence itemTitle = item != null ? item.getTitle() : null;
                if (itemTitle == null || !hidden.contains(itemTitle.toString())) {
                    kept.add(item);
                }
            }

            if (kept.isEmpty()) {
                continue;
            }

            result.add(kept.size() == category.options.size() ? category :
                    OptionCategory.from(category.id, category.type, category.title, kept));
        }

        return result;
    }

    /** The settings list without TV-only entries, and with the phone's own About. */
    public static List<SettingsItem> filterSettingsList(final Context context, List<SettingsItem> items) {
        if (context == null || items == null) {
            return items;
        }

        boolean showTv = isShowTvSettings(context);
        Set<String> hidden = new HashSet<>();
        for (int resId : HIDDEN_SECTIONS) {
            hidden.add(context.getString(resId));
        }
        String about = context.getString(R.string.settings_about);

        List<SettingsItem> result = new ArrayList<>(items.size() + 1);
        result.add(new SettingsItem(context.getString(R.string.stp_phone_settings), () -> showPhoneSettings(context), R.drawable.stp_ic_phone));
        for (SettingsItem item : items) {
            if (item == null) {
                continue;
            }
            if (!showTv && hidden.contains(item.title)) {
                continue;
            }
            if (about.equals(item.title)) {
                // The TV About only has the TV updater and the TV voice-search bridge
                result.add(new SettingsItem(item.title, () -> showAbout(context), item.imageResId));
                continue;
            }
            result.add(item);
        }
        return result;
    }

    private static void showPhoneSettings(Context context) {
        AppDialogPresenter dialog = AppDialogPresenter.instance(context);

        dialog.appendSingleSwitch(UiOptionItem.from(context.getString(R.string.stp_swipe_levels),
                option -> setSwipeLevels(context, option.isSelected()),
                isSwipeLevels(context)));

        dialog.appendSingleSwitch(UiOptionItem.from(context.getString(R.string.stp_popup_messages),
                option -> setPopupMessages(context, option.isSelected()),
                isPopupMessages(context)));

        dialog.appendSingleSwitch(UiOptionItem.from(context.getString(R.string.stp_back_twice_to_close),
                option -> setBackTwiceToClose(context, option.isSelected()),
                isBackTwiceToClose(context)));

        dialog.showDialog(context.getString(R.string.stp_phone_settings));
    }

    private static void showAbout(Context context) {
        AppDialogPresenter dialog = AppDialogPresenter.instance(context);

        if (Build.VERSION.SDK_INT >= 31) {
            String state = context.getString(areYouTubeLinksAllowed(context) ? R.string.stp_on : R.string.stp_off);
            dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.stp_open_links, state),
                    option -> openLinkSettings(context)));
        }

        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.stp_about_releases),
                option -> Utils.openLinkExt(context, PROJECT_URL)));

        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.stp_about_upstream),
                option -> Utils.openLinkExt(context, UPSTREAM_URL)));

        dialog.appendSingleSwitch(UiOptionItem.from(context.getString(R.string.stp_show_tv_settings),
                option -> setShowTvSettings(context, option.isSelected()),
                isShowTvSettings(context)));

        dialog.showDialog(context.getString(R.string.stp_about_title, BuildConfig.VERSION_NAME));
    }

    /** Android 12+: every YouTube address in the manifest is allowed to open here. */
    private static boolean areYouTubeLinksAllowed(Context context) {
        if (Build.VERSION.SDK_INT < 31) {
            return true;
        }
        try {
            DomainVerificationManager manager = context.getSystemService(DomainVerificationManager.class);
            DomainVerificationUserState state = manager != null ? manager.getDomainVerificationUserState(context.getPackageName()) : null;
            if (state == null || state.getHostToStateMap().isEmpty()) {
                return false;
            }
            for (Integer hostState : state.getHostToStateMap().values()) {
                if (hostState == null || hostState == DomainVerificationUserState.DOMAIN_STATE_NONE) {
                    return false;
                }
            }
            return state.isLinkHandlingAllowed();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * The system "Open by default" page for this app (HyperOS hides it in App info). Falls back to
     * the default apps list, then to App info.
     */
    private static void openLinkSettings(Context context) {
        Uri packageUri = Uri.parse("package:" + context.getPackageName());
        Intent[] intents = {
                new Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, packageUri),
                new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri),
        };

        for (Intent intent : intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                MessageHelpers.showLongMessage(context, R.string.stp_open_links_hint);
                return;
            } catch (ActivityNotFoundException | SecurityException e) {
                // try the next one
            }
        }
    }

    private static Set<String> hiddenTitles(Context context) {
        Set<String> titles = new HashSet<>(HIDDEN.length + 2);
        for (int resId : HIDDEN) {
            titles.add(context.getString(resId));
        }
        // Options built from two strings
        titles.add(context.getString(R.string.time_format_24) + " " + context.getString(R.string.time_format));
        titles.add(context.getString(R.string.player_exit_shortcut) + ": " + context.getString(R.string.app_double_back_exit));
        titles.add(context.getString(R.string.search_exit_shortcut) + ": " + context.getString(R.string.app_double_back_exit));
        return titles;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
