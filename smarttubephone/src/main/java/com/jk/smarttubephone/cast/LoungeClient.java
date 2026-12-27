package com.jk.smarttubephone.cast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * A remote control for a TV over YouTube's lounge protocol (the "Link with TV code" pairing the
 * YouTube phone app uses). SmartTube on the TV listens on the same protocol when its remote control
 * is switched on (TV: Settings, Remote control, Add device shows the code).
 * <p>
 * Plain Java (java.net and org.json) so the protocol check in CI can run it on a desktop JVM
 * against the real servers. Not thread-safe except for {@link #abort()}: the owner runs the
 * forward channel (connect, send) on one thread and {@link #poll} on another.
 */
public final class LoungeClient {
    static final String API = "https://www.youtube.com/api/lounge";
    private static final String BIND_URL = API + "/bc/bind";
    private static final Charset UTF_8 = Charset.forName("UTF-8");
    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 20_000;
    /** The server sends a "noop" event about every 30 s on an open poll, so this means a dead line. */
    private static final int POLL_READ_TIMEOUT_MS = 75_000;

    /** A paired TV. */
    public static final class Screen {
        public final String id;
        public final String name;
        public String token;
        /** When the lounge token expires (ms since the epoch), 0 when unknown. */
        public long expiration;

        public Screen(String id, String name, String token, long expiration) {
            this.id = id;
            this.name = name;
            this.token = token;
            this.expiration = expiration;
        }
    }

    /** An HTTP error from the lounge servers. */
    public static final class LoungeException extends IOException {
        public final int code;

        LoungeException(int code, String message) {
            super("HTTP " + code + (message != null && !message.isEmpty() ? ": " + message : ""));
            this.code = code;
        }

        /** The session is gone (unknown SID, expired): bind again. */
        public boolean isSessionLost() {
            return code == 400 || code == 404 || code == 410;
        }

        /** The lounge token is no longer accepted: get a new one, then bind again. */
        public boolean isAuthError() {
            return code == 401 || code == 403;
        }
    }

    public interface EventListener {
        /** One lounge event: {@code [name, args...]}, e.g. {@code ["onStateChange", {...}]}. */
        void onEvent(String name, JSONArray event);
    }

    private final String mDeviceId;
    private final String mName;
    private final String mApp;
    private final Random mRandom = new Random();
    private Screen mScreen;
    private volatile String mSid;
    private volatile String mGSessionId;
    private volatile long mLastEventId = -1;
    private volatile HttpURLConnection mPollConnection;
    private volatile boolean mAborted;
    private int mRid;
    private int mOfs;
    /** Index of the first command of a session. Package-private for the protocol check. */
    int firstOfs = 1;

    /**
     * @param deviceId stays the same for this phone, so the TV sees one remote
     * @param name     shown on the TV (e.g. when it reports a connected remote)
     */
    public LoungeClient(String deviceId, String name, String app) {
        mDeviceId = deviceId;
        mName = name;
        mApp = app;
    }

    // Pairing

    /** Looks up the TV that shows this code ("Link with TV code"). */
    public static Screen pair(String code) throws IOException {
        return getScreen(code != null ? code.replaceAll("[^0-9]", "") : "");
    }

    /**
     * Looks up the TV that registered this code for us, as is. Over DIAL the phone makes the code up
     * and the TV registers it with YouTube (see {@link DialClient}). Throws a 404
     * {@link LoungeException} while the TV hasn't registered it yet.
     */
    public static Screen pairWithCode(String code) throws IOException {
        return getScreen(code != null ? code.trim() : "");
    }

    private static Screen getScreen(String code) throws IOException {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("pairing_code", code);
        String body = post(API + "/pairing/get_screen", form, null);
        try {
            JSONObject screen = new JSONObject(body).getJSONObject("screen");
            String name = screen.optString("name", "");
            return new Screen(screen.getString("screenId"), name.isEmpty() ? "TV" : name,
                    screen.getString("loungeToken"), screen.optLong("expiration", 0));
        } catch (JSONException e) {
            throw new IOException("Unexpected pairing reply: " + snippet(body), e);
        }
    }

    /** A fresh lounge token for a paired TV. Updates the screen and returns true when one came back. */
    public static boolean refreshToken(Screen screen) throws IOException {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("screen_ids", screen.id);
        String body = post(API + "/pairing/get_lounge_token_batch", form, null);
        try {
            JSONArray screens = new JSONObject(body).getJSONArray("screens");
            for (int i = 0; i < screens.length(); i++) {
                JSONObject item = screens.getJSONObject(i);
                if (screen.id.equals(item.optString("screenId")) && item.has("loungeToken")) {
                    screen.token = item.getString("loungeToken");
                    screen.expiration = item.optLong("expiration", 0);
                    return true;
                }
            }
            return false;
        } catch (JSONException e) {
            throw new IOException("Unexpected token reply: " + snippet(body), e);
        }
    }

    // Session

    /** Opens a session with the TV. Returns the events the server sent with it (lounge status...). */
    public List<JSONArray> connect(Screen screen) throws IOException {
        mScreen = screen;
        mAborted = false;
        mSid = null;
        mGSessionId = null;
        mLastEventId = -1;
        mRid = 10_000 + mRandom.nextInt(80_000);
        mOfs = firstOfs;

        Map<String, String> query = new LinkedHashMap<>();
        query.put("RID", String.valueOf(mRid++));
        query.put("VER", "8");
        query.put("CVER", "1");
        query.put("auth_failure_option", "send_error");

        Map<String, String> form = new LinkedHashMap<>();
        form.put("app", mApp);
        form.put("mdx-version", "3");
        form.put("name", mName);
        form.put("id", mDeviceId);
        form.put("device", "REMOTE_CONTROL");
        form.put("capabilities", "que,dsdtr,atp");
        form.put("pairing_type", "cast");
        form.put("theme", "cl");
        form.put("ui", "false");
        form.put("loungeIdToken", screen.token);

        String body = post(BIND_URL + "?" + encode(query), form, screen.token);
        final List<JSONArray> events = new ArrayList<>();
        readChunks(new java.io.StringReader(body), (name, event) -> events.add(event));

        if (mSid == null || mGSessionId == null) {
            throw new IOException("No session in the bind reply: " + snippet(body));
        }

        return events;
    }

    public boolean isConnected() {
        return mSid != null && mGSessionId != null;
    }

    /** Sends one command, e.g. {@code setPlaylist} with {@code videoId}. */
    public void send(String command, Map<String, String> params) throws IOException {
        if (!isConnected()) {
            throw new LoungeException(410, "not connected");
        }

        Map<String, String> query = sessionQuery();
        query.put("RID", String.valueOf(mRid++));

        Map<String, String> form = new LinkedHashMap<>();
        form.put("count", "1");
        form.put("ofs", String.valueOf(mOfs));
        form.put("req0__sc", command);
        if (params != null) {
            for (Map.Entry<String, String> param : params.entrySet()) {
                if (param.getValue() != null) {
                    form.put("req0_" + param.getKey(), param.getValue());
                }
            }
        }

        post(BIND_URL + "?" + encode(query), form, mScreen.token);
        mOfs++;
    }

    /**
     * One long poll for events from the TV and the server. Returns when the server ends the
     * response (call again to carry on), throws when the session is gone.
     */
    public void poll(EventListener listener) throws IOException {
        if (!isConnected()) {
            throw new LoungeException(410, "not connected");
        }

        Map<String, String> query = sessionQuery();
        query.put("RID", "rpc");
        query.put("CI", "0");
        query.put("TYPE", "xmlhttp");

        HttpURLConnection connection = open(BIND_URL + "?" + encode(query), mScreen.token, POLL_READ_TIMEOUT_MS);
        mPollConnection = connection;
        try {
            if (mAborted) {
                return;
            }
            int code = connection.getResponseCode();
            if (code != 200) {
                throw new LoungeException(code, snippet(readAll(connection.getErrorStream())));
            }
            readChunks(new InputStreamReader(connection.getInputStream(), UTF_8), listener);
        } catch (IOException e) {
            if (mAborted) {
                return; // closed by abort()
            }
            throw e;
        } finally {
            mPollConnection = null;
            connection.disconnect();
        }
    }

    /** Ends the session on the server (the TV sees the remote leave). Best effort. */
    public void disconnect() {
        if (isConnected()) {
            try {
                Map<String, String> query = sessionQuery();
                query.put("RID", String.valueOf(mRid++));
                query.put("TYPE", "terminate");
                HttpURLConnection connection = open(BIND_URL + "?" + encode(query), mScreen.token, READ_TIMEOUT_MS);
                try {
                    connection.getResponseCode();
                } finally {
                    connection.disconnect();
                }
            } catch (IOException e) {
                // the session times out on the server anyway
            }
        }
        abort();
    }

    /** Drops the session locally and breaks an open poll. Safe from any thread. */
    public void abort() {
        mAborted = true;
        mSid = null;
        mGSessionId = null;
        HttpURLConnection poll = mPollConnection;
        if (poll != null) {
            poll.disconnect();
        }
    }

    private Map<String, String> sessionQuery() {
        Map<String, String> query = new LinkedHashMap<>();
        query.put("device", "REMOTE_CONTROL");
        query.put("name", mName);
        query.put("app", mApp);
        query.put("loungeIdToken", mScreen.token);
        query.put("id", mDeviceId);
        query.put("VER", "8");
        query.put("v", "2");
        query.put("CVER", "1");
        query.put("SID", mSid);
        query.put("gsessionid", mGSessionId);
        if (mLastEventId >= 0) {
            query.put("AID", String.valueOf(mLastEventId));
        }
        query.put("zx", zx());
        return query;
    }

    private String zx() {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder result = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            result.append(chars.charAt(mRandom.nextInt(chars.length())));
        }
        return result.toString();
    }

    // Event stream

    /**
     * Reads the BrowserChannel framing: {@code <length>\n[[id,[name,args...]],...]\n}, repeated.
     * Chunks are split by bracket depth rather than by the length line, which differs between
     * characters and bytes for non-ASCII titles.
     */
    private void readChunks(Reader reader, EventListener listener) throws IOException {
        StringBuilder chunk = new StringBuilder();
        int depth = 0;
        boolean inString = false;
        boolean escape = false;
        int c;

        while ((c = reader.read()) != -1) {
            if (depth == 0) {
                if (c == '[') {
                    depth = 1;
                    chunk.setLength(0);
                    chunk.append('[');
                }
                continue; // the length line and newlines between chunks
            }

            chunk.append((char) c);

            if (inString) {
                if (escape) {
                    escape = false;
                } else if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }

            if (c == '"') {
                inString = true;
            } else if (c == '[') {
                depth++;
            } else if (c == ']') {
                depth--;
                if (depth == 0) {
                    onChunk(chunk.toString(), listener);
                }
            }
        }
    }

    private void onChunk(String chunk, EventListener listener) {
        JSONArray items;
        try {
            items = new JSONArray(chunk);
        } catch (JSONException e) {
            return; // not an event list (e.g. the [1,0,0] reply of a command)
        }

        for (int i = 0; i < items.length(); i++) {
            JSONArray item = items.optJSONArray(i);
            if (item == null || item.length() < 2) {
                continue;
            }
            long id = item.optLong(0, -1);
            JSONArray event = item.optJSONArray(1);
            if (event == null || event.length() == 0) {
                continue;
            }
            if (id > mLastEventId) {
                mLastEventId = id;
            }
            String name = event.optString(0, "");
            if ("c".equals(name)) {
                mSid = event.optString(1, null);
            } else if ("S".equals(name)) {
                mGSessionId = event.optString(1, null);
            }
            listener.onEvent(name, event);
        }
    }

    // HTTP

    private static String post(String url, Map<String, String> form, String token) throws IOException {
        HttpURLConnection connection = open(url, token, READ_TIMEOUT_MS);
        try {
            byte[] body = encode(form).getBytes(UTF_8);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }
            int code = connection.getResponseCode();
            if (code != 200) {
                throw new LoungeException(code, snippet(readAll(connection.getErrorStream())));
            }
            return readAll(connection.getInputStream());
        } finally {
            connection.disconnect();
        }
    }

    private static HttpURLConnection open(String url, String token, int readTimeoutMs) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(readTimeoutMs);
        connection.setUseCaches(false);
        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        connection.setRequestProperty("Origin", "https://www.youtube.com");
        if (token != null) {
            connection.setRequestProperty("X-YouTube-LoungeId-Token", token);
        }
        return connection;
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        try (InputStream input = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), UTF_8);
        }
    }

    static String encode(Map<String, String> params) {
        StringBuilder result = new StringBuilder();
        try {
            for (Map.Entry<String, String> param : params.entrySet()) {
                if (param.getValue() == null) {
                    continue;
                }
                if (result.length() > 0) {
                    result.append('&');
                }
                result.append(URLEncoder.encode(param.getKey(), "UTF-8"))
                        .append('=')
                        .append(URLEncoder.encode(param.getValue(), "UTF-8"));
            }
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
        return result.toString();
    }

    private static String snippet(String text) {
        if (text == null) {
            return "";
        }
        text = text.trim();
        return text.length() > 200 ? text.substring(0, 200) + "…" : text;
    }
}
