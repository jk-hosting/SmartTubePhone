package com.liskovsoft.smartyoutubetv2.common.utils;

import com.liskovsoft.sharedutils.okhttp.OkHttpManager;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.HttpUrl;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * A link that names a channel instead of giving its id. The id is on the page the link opens.<br/>
 * https://www.youtube.com/@TheBrudiBrothers<br/>
 * https://www.youtube.com/BahamasMusic<br/>
 * https://www.youtube.com/user/haleyheynderickx<br/>
 * https://www.youtube.com/c/BahamasMusic
 */
public class ChannelLink {
    /** The link can be the whole text or a part of a shared one */
    private static final Pattern LINK_PATTERN = Pattern.compile(
            "(?:^|\\s)(?:[a-z][a-z0-9+.-]*://)?((?:(?:www|m|music)\\.)?youtube\\.com|youtu\\.be)(/\\S*)", Pattern.CASE_INSENSITIVE);
    private static final Pattern CANONICAL_PATTERN = Pattern.compile(
            "<link rel=\"canonical\" href=\"https?://(?:www\\.|m\\.)?youtube\\.com/channel/(UC[\\w-]{22})[\"/?]");
    /** Letters (with accents), digits and the few signs allowed in names */
    private static final Pattern NAME_PATTERN = Pattern.compile("[\\p{L}\\p{M}\\p{N}._-]+");
    /** YouTube's own pages: https://www.youtube.com/watch isn't a channel */
    private static final Set<String> RESERVED_NAMES = new HashSet<>(Arrays.asList(
            "watch", "shorts", "live", "playlist", "embed", "results", "feed", "hashtag", "post", "clip",
            "gaming", "premium", "music", "tv", "podcasts", "trending", "watch_videos",
            "channel", "c", "user", "v", "e", "t", "s", "about", "account", "attribution_link", "kids", "live_chat",
            "logout", "movies", "oembed", "playables", "redirect", "signin"));
    private static final Set<String> CHANNEL_TABS = new HashSet<>(Arrays.asList(
            "featured", "videos", "shorts", "streams", "live", "releases", "playlists", "podcasts", "courses", "community",
            "posts", "store", "membership", "join", "channels", "about", "search", "discussion"));
    private static final int HTTP_NOT_FOUND = 404;

    private final String mName;
    private final String mUrl;

    /** YouTube has no such channel (as opposed to a page that couldn't be loaded) */
    public static class NotFoundException extends IOException {
        NotFoundException(String url) {
            super("No channel at " + url);
        }
    }

    private ChannelLink(String name, HttpUrl url) {
        mName = name;
        mUrl = url.toString();
    }

    /**
     * @return null if the text isn't a link to a channel, or the link has the id already (/channel/UC...)
     */
    public static ChannelLink parse(String text) {
        Matcher matcher = text != null ? LINK_PATTERN.matcher(text) : null;

        if (matcher == null || !matcher.find()) {
            return null;
        }

        // Always the desktop site: the canonical link of the mobile one has the name instead of the id
        HttpUrl url = HttpUrl.parse("https://www.youtube.com" + matcher.group(2));

        if (url == null) {
            return null;
        }

        String host = matcher.group(1).toLowerCase(Locale.ROOT);
        List<String> path = url.pathSegments(); // decoded, a slash at the end adds an empty one
        String first = path.get(0);
        String second = path.size() > 1 ? path.get(1) : "";

        if (first.startsWith("@")) {
            return first.length() > 1 ? new ChannelLink(first, keepPath(url, 1)) : null;
        }

        if (first.equals("c") || first.equals("user")) {
            return !second.isEmpty() ? new ChannelLink(second, keepPath(url, 2)) : null;
        }

        // https://youtu.be/lBeMDqcWTG8 is a video
        boolean canBeName = !host.equals("youtu.be") && !host.equals("music.youtube.com")
                && NAME_PATTERN.matcher(first).matches() && !RESERVED_NAMES.contains(first.toLowerCase(Locale.ROOT));
        boolean hasKnownTab = second.isEmpty() || CHANNEL_TABS.contains(second.toLowerCase(Locale.ROOT));

        return canBeName && hasKnownTab ? new ChannelLink(first, keepPath(url, 1)) : null;
    }

    /** Drops the tab, the query and everything else after the name */
    private static HttpUrl keepPath(HttpUrl url, int size) {
        HttpUrl.Builder builder = new HttpUrl.Builder().scheme(url.scheme()).host(url.host());

        for (String segment : url.encodedPathSegments().subList(0, size)) {
            builder.addEncodedPathSegment(segment);
        }

        return builder.build();
    }

    /** The name as it's written in the link: @TheBrudiBrothers, BahamasMusic */
    public String getName() {
        return mName;
    }

    /** The page that has the id */
    public String getUrl() {
        return mUrl;
    }

    /**
     * Loads the page of the channel. Don't call it on the main thread.
     * @return the id, never null
     */
    public String loadChannelId() throws IOException {
        Map<String, String> headers = new HashMap<>();
        // Phones are sent to the mobile site
        headers.put("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36");
        // "Reject all". Without an answer, visitors from Europe get the cookie question instead of the channel.
        headers.put("Cookie", "SOCS=CAE=");

        try (Response response = OkHttpManager.instance().doGetRequest(mUrl, headers)) {
            if (response.code() == HTTP_NOT_FOUND) {
                throw new NotFoundException(mUrl);
            }

            ResponseBody body = response.body();
            String channelId = response.isSuccessful() && body != null ? findChannelId(body.string()) : null;

            if (channelId == null) {
                throw new IOException("No channel id at " + mUrl + ", code " + response.code());
            }

            return channelId;
        }
    }

    static String findChannelId(String page) {
        Matcher matcher = CANONICAL_PATTERN.matcher(page);

        return matcher.find() ? matcher.group(1) : null;
    }
}
