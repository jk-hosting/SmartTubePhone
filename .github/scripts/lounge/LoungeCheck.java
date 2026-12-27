package com.jk.smarttubephone.cast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Protocol check for {@link LoungeClient}, run by CI against the real YouTube lounge servers.
 * <p>
 * A fake TV is set up exactly the way SmartTube's MediaServiceCore LoungeService does it (screen id,
 * lounge token, pairing code, LOUNGE_SCREEN bind, rpc stream, posted status), then the phone client
 * pairs with the code and drives it. Prints a PASS/FAIL line per step and exits 1 on a failure.
 */
public class LoungeCheck {
    private static final String BASE_BIND_URL = "https://www.youtube.com/api/lounge/bc/bind" +
            "?device=LOUNGE_SCREEN&theme=cl&capabilities=dsp%2Cmic%2Cdpa&mdxVersion=2&VER=8&v=2&t=1&app=lb-v4&AID=42&zx=xxxxxxxxxxxx";
    private static final long START = System.currentTimeMillis();
    private static int sFailures;

    public static void main(String[] args) throws Exception {
        FakeScreen tv = new FakeScreen();
        String code;
        try {
            tv.create();
            code = tv.pairingCode();
            log("screen id " + tv.screenId + ", pairing code " + code);
            tv.bind();
            tv.listen();
            check("TV side: bound and listening", tv.sid != null && tv.gsid != null);
        } catch (Exception e) {
            log("FAIL fake TV setup: " + e);
            System.exit(1);
            return;
        }

        // Pairing
        LoungeClient.Screen screen;
        try {
            screen = LoungeClient.pair(code);
            check("pair: screen found (" + screen.name + ")", tv.screenId.equals(screen.id) && screen.token != null);
        } catch (Exception e) {
            log("FAIL pair: " + e);
            System.exit(1);
            return;
        }

        try {
            LoungeClient.pair("000000000000");
            check("pair with a wrong code fails", false);
        } catch (LoungeClient.LoungeException e) {
            log("     wrong code -> " + e.getMessage());
            check("pair with a wrong code fails", true);
        } catch (Exception e) {
            log("     wrong code -> " + e);
            check("pair with a wrong code fails", true);
        }

        try {
            String old = screen.token;
            boolean ok = LoungeClient.refreshToken(screen);
            check("refresh token (" + (old.equals(screen.token) ? "same" : "new") + ", expires " + screen.expiration + ")", ok);
        } catch (Exception e) {
            log("FAIL refresh token: " + e);
            sFailures++;
        }

        // Linking over Wi-Fi (DIAL): the phone makes up the code, the TV registers it
        checkDialPairing(tv);

        // Session with the first command at ofs 1 (what the app uses), then ofs 0 for comparison
        runSession(tv, screen, 1, true);
        runSession(tv, screen, 0, false);
        runPlaylistSession(tv, screen);

        log(sFailures == 0 ? "ALL PASSED" : sFailures + " FAILED");
        System.exit(sFailures == 0 ? 0 : 1);
    }

    /**
     * What the app does after {@link DialClient#launch}: SmartTube's DialServer hands the code to
     * LoungeService.registerPairingCode, then the phone looks the TV up with that code.
     */
    private static void checkDialPairing(FakeScreen tv) {
        log("--- Wi-Fi (DIAL) pairing");
        try {
            LoungeClient.pairWithCode(DialClient.newPairingCode());
            check("DIAL: a code no TV registered isn't found", false);
        } catch (LoungeClient.LoungeException e) {
            log("     unregistered code -> " + e.getMessage());
            // the app keeps asking on these while the TV registers the code
            check("DIAL: a code no TV registered isn't found (HTTP " + e.code + ")", e.code == 404 || e.code == 400);
        } catch (Exception e) {
            log("FAIL DIAL unregistered code: " + e);
            sFailures++;
        }

        try {
            String code = DialClient.newPairingCode();
            tv.registerPairingCode(code);
            check("DIAL: TV registered the phone's code " + code, true);

            LoungeClient.Screen screen = null;
            Exception last = null;
            for (int attempt = 0; attempt < 10 && screen == null; attempt++) {
                try {
                    screen = LoungeClient.pairWithCode(code);
                } catch (Exception e) {
                    last = e;
                    Thread.sleep(1000);
                }
            }
            if (screen == null) {
                log("     last error: " + last);
            }
            check("DIAL: pair with the phone's code finds the TV", screen != null && tv.screenId.equals(screen.id) && screen.token != null);
        } catch (Exception e) {
            log("FAIL DIAL pairing: " + e);
            sFailures++;
        }
    }

    private static void runSession(FakeScreen tv, LoungeClient.Screen screen, int firstOfs, boolean full) {
        log("--- session, first ofs " + firstOfs);
        String tag = "[ofs " + firstOfs + "] ";
        LoungeClient phone = new LoungeClient(UUID.randomUUID().toString(), "SmartTube Phone CI", "android-phone-19.40.36");
        phone.firstOfs = firstOfs;
        BlockingQueue<JSONArray> phoneEvents = new LinkedBlockingQueue<>();
        tv.events.clear();

        try {
            List<JSONArray> initial = phone.connect(screen);
            for (JSONArray event : initial) {
                log("     phone <- " + shorten(event.toString()));
            }
            check(tag + "connect", phone.isConnected());
            boolean screenListed = false;
            for (JSONArray event : initial) {
                if ("loungeStatus".equals(event.optString(0)) && event.optJSONObject(1) != null) {
                    String devices = event.optJSONObject(1).optString("devices", "");
                    screenListed = devices.contains("LOUNGE_SCREEN");
                }
            }
            check(tag + "loungeStatus lists the TV", screenListed);
        } catch (Exception e) {
            log("FAIL " + tag + "connect: " + e);
            sFailures++;
            return;
        }

        Thread poller = new Thread(() -> {
            try {
                while (phone.isConnected()) {
                    phone.poll((name, event) -> {
                        log("     phone <- " + shorten(event.toString()));
                        phoneEvents.add(event);
                    });
                }
            } catch (Exception e) {
                log("     phone poll ended: " + e);
            }
        });
        poller.setDaemon(true);
        poller.start();

        expect(tv, tag + "TV sees the remote connect", "remoteConnected", null, 10);

        String videoId = firstOfs == 1 ? "jNQXAC9IVRw" : "dQw4w9WgXcQ";
        Map<String, String> playlist = new LinkedHashMap<>();
        playlist.put("videoId", videoId);
        playlist.put("currentTime", "42");
        sendOk(phone, tag + "send setPlaylist", "setPlaylist", playlist);
        JSONArray set = expect(tv, tag + "TV gets setPlaylist", "setPlaylist", videoId, 15);
        if (set != null) {
            JSONObject params = set.optJSONObject(1);
            check(tag + "setPlaylist carries currentTime 42", params != null && "42".equals(params.optString("currentTime")));
        }

        if (full) {
            // The TV reports, like SmartTube's RemoteController after loading the video
            try {
                Map<String, String> now = new LinkedHashMap<>();
                now.put("req0__sc", "nowPlaying");
                now.put("req0_videoId", videoId);
                now.put("req0_currentTime", "42.0");
                now.put("req0_duration", "19.0");
                now.put("req0_state", "1");
                now.put("req0_loadedTime", "0");
                now.put("req0_seekableStartTime", "0");
                now.put("req0_seekableEndTime", "19.0");
                tv.post(now);
                expectPhone(phoneEvents, tag + "phone gets nowPlaying", "nowPlaying", videoId, 15);
            } catch (Exception e) {
                log("FAIL " + tag + "TV nowPlaying: " + e);
                sFailures++;
            }

            sendOk(phone, tag + "send pause", "pause", null);
            expect(tv, tag + "TV gets pause", "pause", null, 10);

            Map<String, String> seek = new LinkedHashMap<>();
            seek.put("newTime", "100");
            sendOk(phone, tag + "send seekTo", "seekTo", seek);
            JSONArray seekEvent = expect(tv, tag + "TV gets seekTo", "seekTo", null, 10);
            if (seekEvent != null) {
                JSONObject params = seekEvent.optJSONObject(1);
                check(tag + "seekTo carries newTime 100", params != null && "100".equals(params.optString("newTime")));
            }

            try {
                Map<String, String> state = new LinkedHashMap<>();
                state.put("req0__sc", "onStateChange");
                state.put("req0_currentTime", "100.0");
                state.put("req0_duration", "19.0");
                state.put("req0_state", "2");
                state.put("req0_cpn", "foo");
                tv.post(state);
                expectPhone(phoneEvents, tag + "phone gets onStateChange", "onStateChange", null, 15);
            } catch (Exception e) {
                log("FAIL " + tag + "TV onStateChange: " + e);
                sFailures++;
            }

            sendOk(phone, tag + "send play", "play", null);
            expect(tv, tag + "TV gets play", "play", null, 10);

            Map<String, String> volume = new LinkedHashMap<>();
            volume.put("delta", "5");
            sendOk(phone, tag + "send setVolume", "setVolume", volume);
            expect(tv, tag + "TV gets setVolume", "setVolume", null, 10);

            sendOk(phone, tag + "send next", "next", null);
            expect(tv, tag + "TV gets next", "next", null, 10);

            sendOk(phone, tag + "send stopVideo", "stopVideo", null);
            expect(tv, tag + "TV gets stopVideo", "stopVideo", null, 10);
        }

        phone.disconnect();
        expect(tv, tag + "TV sees the remote leave", "remoteDisconnected", null, 15);
    }

    /** A video from a YouTube playlist, sent with the playlist's id (as the app does). */
    private static void runPlaylistSession(FakeScreen tv, LoungeClient.Screen screen) {
        log("--- session with a playlist");
        String tag = "[playlist] ";
        LoungeClient phone = new LoungeClient(UUID.randomUUID().toString(), "SmartTube Phone CI", "android-phone-19.40.36");
        tv.events.clear();
        try {
            phone.connect(screen);
            check(tag + "connect", phone.isConnected());
        } catch (Exception e) {
            log("FAIL " + tag + "connect: " + e);
            sFailures++;
            return;
        }
        String listId = "PLFgquLnL59alCl_2TQvOiD5Vgm1hCaGSI";
        Map<String, String> playlist = new LinkedHashMap<>();
        playlist.put("videoId", "kJQP7kiw5Fk");
        playlist.put("currentTime", "0");
        playlist.put("listId", listId);
        playlist.put("currentIndex", "3");
        sendOk(phone, tag + "send setPlaylist with listId", "setPlaylist", playlist);
        JSONArray set = expect(tv, tag + "TV gets setPlaylist", "setPlaylist", "kJQP7kiw5Fk", 15);
        if (set != null) {
            JSONObject params = set.optJSONObject(1);
            log("     listId on the TV: " + (params != null ? params.optString("listId") : null));
        }
        phone.disconnect();
    }

    // Checks

    private static void sendOk(LoungeClient phone, String label, String command, Map<String, String> params) {
        try {
            phone.send(command, params);
            check(label, true);
        } catch (Exception e) {
            log("FAIL " + label + ": " + e);
            sFailures++;
        }
    }

    private static JSONArray expect(FakeScreen tv, String label, String name, String videoId, int seconds) {
        return waitFor(tv.events, label, name, videoId, seconds);
    }

    private static JSONArray expectPhone(BlockingQueue<JSONArray> events, String label, String name, String videoId, int seconds) {
        return waitFor(events, label, name, videoId, seconds);
    }

    private static JSONArray waitFor(BlockingQueue<JSONArray> events, String label, String name, String videoId, int seconds) {
        long deadline = System.currentTimeMillis() + seconds * 1000L;
        try {
            while (System.currentTimeMillis() < deadline) {
                JSONArray event = events.poll(deadline - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
                if (event == null) {
                    break;
                }
                if (!name.equals(event.optString(0))) {
                    continue;
                }
                JSONObject params = event.optJSONObject(1);
                if (videoId != null && (params == null || !videoId.equals(params.optString("videoId")))) {
                    continue;
                }
                check(label, true);
                return event;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        check(label + " (nothing in " + seconds + " s)", false);
        return null;
    }

    private static void check(String label, boolean ok) {
        log((ok ? "PASS " : "FAIL ") + label);
        if (!ok) {
            sFailures++;
        }
    }

    static synchronized void log(String line) {
        System.out.printf("%6.1fs %s%n", (System.currentTimeMillis() - START) / 1000f, line);
        System.out.flush();
    }

    private static String shorten(String text) {
        return text.length() > 600 ? text.substring(0, 600) + "…" : text;
    }

    // A TV, the way SmartTube's LoungeService talks to the servers

    static class FakeScreen {
        final String deviceId = UUID.randomUUID().toString();
        final String name = "CI TV (SmartTube)";
        final BlockingQueue<JSONArray> events = new LinkedBlockingQueue<>();
        String screenId;
        String token;
        String sid;
        String gsid;
        int ofs;

        void create() throws IOException {
            screenId = request("GET", "https://www.youtube.com/api/lounge/pairing/generate_screen_id", null).trim();
            Map<String, String> form = new LinkedHashMap<>();
            form.put("screen_ids", screenId);
            JSONObject tokens = new JSONObject(request("POST", "https://www.youtube.com/api/lounge/pairing/get_lounge_token_batch", form));
            token = tokens.getJSONArray("screens").getJSONObject(0).getString("loungeToken");
        }

        String pairingCode() throws IOException {
            Map<String, String> form = new LinkedHashMap<>();
            form.put("lounge_token", token);
            form.put("screen_id", screenId);
            form.put("screen_name", name);
            form.put("access_type", "permanent");
            form.put("app", "lb-v4");
            form.put("device_id", deviceId);
            form.put("qr", "1");
            String reply = request("POST", "https://www.youtube.com/api/lounge/pairing/get_pairing_code?ctx=pair", form).trim();
            return reply.startsWith("{") ? new JSONObject(reply).getString("code") : reply;
        }

        /** MediaServiceCore's InfoManager.registerPairingCode, with LoungeService's values. */
        void registerPairingCode(String code) throws IOException {
            Map<String, String> form = new LinkedHashMap<>();
            form.put("access_type", "permanent");
            form.put("app", "lb-v4");
            form.put("pairing_code", code);
            form.put("screen_id", screenId);
            form.put("screen_name", name);
            form.put("device_id", deviceId);
            request("POST", "https://www.youtube.com/api/lounge/pairing/register_pairing_code", form);
        }

        void bind() throws IOException {
            Map<String, String> form = new LinkedHashMap<>();
            form.put("count", "0");
            String reply = request("POST", BASE_BIND_URL + "&RID=1337&" + LoungeClient.encode(identity()), form);
            sid = find(reply, "\"c\",\"");
            gsid = find(reply, "\"S\",\"");
        }

        void listen() {
            Thread thread = new Thread(() -> {
                while (true) {
                    try {
                        Map<String, String> query = identity();
                        query.put("SID", sid);
                        query.put("gsessionid", gsid);
                        String url = BASE_BIND_URL + "&RID=rpc&CI=0&" + LoungeClient.encode(query);
                        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
                        connection.setReadTimeout(90_000);
                        Reader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8);
                        StringBuilder text = new StringBuilder();
                        int depth = 0;
                        boolean inString = false;
                        boolean escape = false;
                        int c;
                        while ((c = reader.read()) != -1) {
                            if (depth == 0 && c != '[') {
                                continue;
                            }
                            text.append((char) c);
                            if (inString) {
                                if (escape) escape = false;
                                else if (c == '\\') escape = true;
                                else if (c == '"') inString = false;
                                continue;
                            }
                            if (c == '"') inString = true;
                            else if (c == '[') depth++;
                            else if (c == ']' && --depth == 0) {
                                JSONArray items = new JSONArray(text.toString());
                                text.setLength(0);
                                for (int i = 0; i < items.length(); i++) {
                                    JSONArray event = items.getJSONArray(i).getJSONArray(1);
                                    if (!"noop".equals(event.optString(0))) {
                                        log("     TV    <- " + shorten(event.toString()));
                                    }
                                    events.add(event);
                                }
                            }
                        }
                        log("     TV stream closed, reopening");
                    } catch (Exception e) {
                        log("     TV stream error: " + e);
                        try {
                            Thread.sleep(2000);
                        } catch (InterruptedException ie) {
                            return;
                        }
                    }
                }
            });
            thread.setDaemon(true);
            thread.start();
        }

        void post(Map<String, String> command) throws IOException {
            Map<String, String> query = identity();
            query.put("SID", sid);
            query.put("gsessionid", gsid);
            Map<String, String> form = new LinkedHashMap<>();
            form.put("count", "1");
            form.put("ofs", String.valueOf(ofs++));
            form.putAll(command);
            request("POST", BASE_BIND_URL + "&RID=1337&" + LoungeClient.encode(query), form);
        }

        private Map<String, String> identity() {
            Map<String, String> query = new LinkedHashMap<>();
            query.put("name", name);
            query.put("id", deviceId);
            query.put("loungeIdToken", token);
            return query;
        }

        private static String find(String text, String prefix) throws IOException {
            int start = text.indexOf(prefix);
            if (start < 0) {
                throw new IOException("no " + prefix + " in " + text);
            }
            start += prefix.length();
            return text.substring(start, text.indexOf('"', start));
        }

        private static String request(String method, String url, Map<String, String> form) throws IOException {
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(20_000);
            connection.setRequestMethod(method);
            if (form != null) {
                byte[] body = LoungeClient.encode(form).getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body);
                }
            }
            int code = connection.getResponseCode();
            InputStream in = code < 400 ? connection.getInputStream() : connection.getErrorStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (in != null) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
            }
            String text = new String(out.toByteArray(), StandardCharsets.UTF_8);
            if (code != 200) {
                throw new IOException(method + " " + url.replaceAll("loungeIdToken=[^&]*", "loungeIdToken=…") + " -> HTTP " + code + ": " + shorten(text));
            }
            return text;
        }
    }
}
