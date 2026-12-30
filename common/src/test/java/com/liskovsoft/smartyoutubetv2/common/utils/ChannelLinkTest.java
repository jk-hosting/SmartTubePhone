package com.liskovsoft.smartyoutubetv2.common.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ChannelLinkTest {
    private static final String SITE = "https://www.youtube.com/";

    @Test
    public void namesOfAllKindsAreFound() {
        check(SITE + "@TheBrudiBrothers", "@TheBrudiBrothers", SITE + "@TheBrudiBrothers");
        check(SITE + "BahamasMusic", "BahamasMusic", SITE + "BahamasMusic");
        check(SITE + "user/haleyheynderickx", "haleyheynderickx", SITE + "user/haleyheynderickx");
        check(SITE + "c/BahamasMusic", "BahamasMusic", SITE + "c/BahamasMusic");
    }

    @Test
    public void hostSchemeTabAndQueryDontMatter() {
        for (String start : new String[]{"https://www.youtube.com/", "http://www.youtube.com/", "https://youtube.com/",
                "http://youtube.com/", "https://m.youtube.com/", "http://m.youtube.com/", "HTTPS://WWW.YouTube.com/", "youtube.com/"}) {
            for (String end : new String[]{"", "/", "/videos", "/about", "/videos/", "?si=abc", "/videos?view=0", "#top"}) {
                check(start + "@TheBrudiBrothers" + end, "@TheBrudiBrothers", SITE + "@TheBrudiBrothers");
                check(start + "BahamasMusic" + end, "BahamasMusic", SITE + "BahamasMusic");
                check(start + "user/haleyheynderickx" + end, "haleyheynderickx", SITE + "user/haleyheynderickx");
                check(start + "c/BahamasMusic" + end, "BahamasMusic", SITE + "c/BahamasMusic");
            }
        }
    }

    @Test
    public void namesWithAccents() {
        check(SITE + "In%C3%A9sAdam", "InésAdam", SITE + "In%C3%A9sAdam");
        check(SITE + "InésAdam", "InésAdam", SITE + "In%C3%A9sAdam");
        check(SITE + "c/In%C3%A9sAdam/videos", "InésAdam", SITE + "c/In%C3%A9sAdam");
    }

    @Test
    public void nameAsLongAsVideoId() {
        check(SITE + "PhoebeMusic", "PhoebeMusic", SITE + "PhoebeMusic");
    }

    @Test
    public void sharedText() {
        check("Look at this\nhttps://www.youtube.com/@TheBrudiBrothers?si=1", "@TheBrudiBrothers", SITE + "@TheBrudiBrothers");
        checkNone("BahamasMusic");
        checkNone("just some text");
        checkNone(null);
    }

    @Test
    public void youTubePagesAreNotChannels() {
        for (String page : new String[]{"watch", "shorts", "live", "playlist", "embed", "results", "feed", "hashtag", "post", "clip",
                "gaming", "premium", "music", "tv", "podcasts", "trending", "watch_videos"}) {
            checkNone(SITE + page);
            checkNone(SITE + page + "/");
            checkNone(SITE + page + "/dQw4w9WgXcQ");
            checkNone(SITE + page + "/videos");
            checkNone(SITE + page + "?v=dQw4w9WgXcQ&c=TVHTML5");
        }
    }

    @Test
    public void otherLinksAreNotNames() {
        checkNone(SITE);
        checkNone("https://www.youtube.com");
        checkNone(SITE + "@");
        checkNone(SITE + "c/");
        checkNone(SITE + "user");
        checkNone(SITE + "channel/UCvN64FqCG5hi2cTsOLH2lqQ");
        checkNone(SITE + "howyoutubeworks/our-commitments");
        checkNone(SITE + "tv#/zylon-surface?c=FEsubscriptions");
        checkNone("https://youtu.be/lBeMDqcWTG8");
        checkNone("https://music.youtube.com/explore");
        checkNone("vnd.youtube:8kKDjRmHp0g");
        checkNone("vnd.youtube://8kKDjRmHp0g");
        checkNone("https://example.com/BahamasMusic");
        checkNone("https://notyoutube.com/BahamasMusic");
        checkNone("https://example.com/?u=https://www.youtube.com/@TheBrudiBrothers");
    }

    @Test
    public void idIsTakenFromCanonicalLink() {
        assertEquals("UCc2qrk-AzvcKwJMUnhVKb_g", ChannelLink.findChannelId(
                "<a href=\"https://www.youtube.com/channel/UCvN64FqCG5hi2cTsOLH2lqQ\"><link rel=\"canonical\" href=\"https://www.youtube.com/channel/UCc2qrk-AzvcKwJMUnhVKb_g\"><meta>"));
        assertNull(ChannelLink.findChannelId("<link rel=\"canonical\" href=\"https://www.youtube.com/@TheBrudiBrothers\">"));
        assertNull(ChannelLink.findChannelId("<link rel=\"canonical\" href=\"https://www.youtube.com/channel/UCshort\">"));
        assertNull(ChannelLink.findChannelId(""));
    }

    private static void check(String link, String name, String url) {
        ChannelLink result = ChannelLink.parse(link);
        assertNotNull(link, result);
        assertEquals(link, name, result.getName());
        assertEquals(link, url, result.getUrl());
    }

    private static void checkNone(String link) {
        assertNull(link, ChannelLink.parse(link));
    }
}
