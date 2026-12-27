package com.jk.smarttubephone.ui.widget;

import android.net.Uri;
import android.util.Base64;

import com.jk.smarttubephone.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Picks an icon for a channel's tab items (Videos, Shorts, Live, Playlists...), which come
 * without a picture. The tab's browse params name it in plain ASCII inside the base64
 * ("EgZ2aWRlb3M..." is "videos"), which works in every app language; the title is the fallback.
 */
final class ChannelTabs {
    private ChannelTabs() {
    }

    static int icon(Video video) {
        String key = decode(video.playlistParams);
        if (key.isEmpty()) {
            key = video.getTitle() != null ? video.getTitle().toString().toLowerCase(Locale.ROOT) : "";
        }

        if (key.contains("short")) {
            return R.drawable.stp_ic_shorts;
        } else if (key.contains("stream") || key.contains("live")) {
            return R.drawable.stp_ic_live;
        } else if (key.contains("playlist")) {
            return R.drawable.stp_ic_playlists;
        } else if (key.contains("podcast")) {
            return R.drawable.stp_ic_podcast;
        } else if (key.contains("release") || key.contains("music") || key.contains("album")) {
            return R.drawable.stp_ic_album;
        } else if (key.contains("community") || key.contains("post")) {
            return R.drawable.stp_ic_posts;
        } else if (key.contains("video")) {
            return R.drawable.stp_ic_videos;
        }
        return R.drawable.stp_ic_folder;
    }

    private static String decode(String params) {
        if (params == null || params.isEmpty()) {
            return "";
        }
        String value = Uri.decode(params);
        for (int flags : new int[]{Base64.URL_SAFE, Base64.DEFAULT}) {
            try {
                byte[] bytes = Base64.decode(value, flags);
                return new String(bytes, StandardCharsets.ISO_8859_1).toLowerCase(Locale.ROOT);
            } catch (IllegalArgumentException e) {
                // try the other alphabet
            }
        }
        return "";
    }
}
