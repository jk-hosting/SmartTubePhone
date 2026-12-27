package com.jk.smarttubephone.cast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.DatagramPacket;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.net.NetworkInterface;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds SmartTube TVs on the same Wi-Fi over DIAL, the way the YouTube app finds TVs, and links one
 * without a TV code. SmartTube on the TV answers when Settings → Remote control → "Show in YouTube
 * cast list (DIAL)" is on (its {@code DialServer}).
 * <p>
 * The phone makes up a pairing code and launches the TV's "YouTube" app with it; the TV registers
 * that code with YouTube, after which {@link LoungeClient#pairWithCode} finds the TV with it, just
 * like a code typed in from the TV.
 * <p>
 * Plain Java (java.net only) so it can be checked on a desktop JVM.
 */
public final class DialClient {
    static final String SEARCH_TARGET = "urn:dial-multiscreen-org:service:dial:1";
    private static final String SSDP_ADDRESS = "239.255.255.250";
    private static final int SSDP_PORT = 1900;
    private static final String APP_NAME = "YouTube";
    /** What SmartTube's DialServer puts in its device description. */
    private static final String MANUFACTURER = "SmartTube";
    private static final int HTTP_TIMEOUT_MS = 3_000;
    private static final Charset UTF_8 = Charset.forName("UTF-8");

    /** A SmartTube TV that answered on this network. */
    public static final class Device {
        /** The TV's DIAL id (stays the same for the TV). */
        public final String id;
        public final String name;
        /** Where to launch the TV's YouTube app. */
        final String appUrl;

        Device(String id, String name, String appUrl) {
            this.id = id;
            this.name = name;
            this.appUrl = appUrl;
        }
    }

    private DialClient() {
    }

    /** A pairing code in the form the YouTube app sends. */
    public static String newPairingCode() {
        return UUID.randomUUID().toString();
    }

    /**
     * Asks every network this device is on for DIAL devices and returns the SmartTube TVs among
     * the ones that answer within {@code timeoutMs}. Blocks for about that long.
     */
    public static List<Device> discover(int timeoutMs) throws IOException {
        List<String> locations = search(timeoutMs);
        if (locations.isEmpty()) {
            return Collections.emptyList();
        }

        ExecutorService pool = Executors.newFixedThreadPool(Math.min(locations.size(), 6));
        try {
            List<Future<Device>> lookups = new ArrayList<>();
            for (final String location : locations) {
                lookups.add(pool.submit(() -> describe(location)));
            }
            Map<String, Device> devices = new LinkedHashMap<>();
            for (Future<Device> lookup : lookups) {
                try {
                    Device device = lookup.get(HTTP_TIMEOUT_MS * 2L, TimeUnit.MILLISECONDS);
                    if (device != null && !devices.containsKey(device.id)) {
                        devices.put(device.id, device);
                    }
                } catch (Exception e) {
                    // not a device we can use
                }
            }
            return new ArrayList<>(devices.values());
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * Starts YouTube on the TV with this pairing code. SmartTube then registers the code with
     * YouTube in the background, which takes a moment.
     */
    public static void launch(Device device, String pairingCode) throws IOException {
        byte[] body = ("pairingCode=" + encode(pairingCode) + "&theme=cl&dialLaunch=watch").getBytes(UTF_8);
        HttpURLConnection connection = (HttpURLConnection) new URL(device.appUrl).openConnection();
        try {
            connection.setConnectTimeout(HTTP_TIMEOUT_MS);
            connection.setReadTimeout(HTTP_TIMEOUT_MS);
            connection.setUseCaches(false);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "text/plain; charset=\"utf-8\"");
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }
            int code = connection.getResponseCode();
            if (code != 200 && code != 201) {
                throw new IOException("The TV answered HTTP " + code);
            }
        } finally {
            connection.disconnect();
        }
    }

    // SSDP

    /** Device description URLs of everything that answered the search, each once. */
    private static List<String> search(int timeoutMs) throws IOException {
        byte[] request = ("M-SEARCH * HTTP/1.1\r\n" +
                "HOST: " + SSDP_ADDRESS + ":" + SSDP_PORT + "\r\n" +
                "MAN: \"ssdp:discover\"\r\n" +
                "MX: 1\r\n" +
                "ST: " + SEARCH_TARGET + "\r\n" +
                "USER-AGENT: Android UPnP/1.1 SmartTubePhone/1.0\r\n" +
                "\r\n").getBytes(UTF_8);
        InetAddress group = InetAddress.getByName(SSDP_ADDRESS);
        List<String> locations = new ArrayList<>();

        try (MulticastSocket socket = new MulticastSocket(0)) {
            socket.setTimeToLive(4);
            long start = System.currentTimeMillis();
            long deadline = start + timeoutMs;
            // UDP gets lost: ask once more a little later
            long resendAt = start + Math.min(800, timeoutMs / 3);
            boolean resent = false;
            send(socket, request, group);

            byte[] buffer = new byte[2048];
            while (true) {
                long now = System.currentTimeMillis();
                if (now >= deadline) {
                    break;
                }
                if (!resent && now >= resendAt) {
                    resent = true;
                    send(socket, request, group);
                }
                long until = resent ? deadline : resendAt;
                socket.setSoTimeout((int) Math.max(1, until - now));
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(packet);
                } catch (SocketTimeoutException e) {
                    continue;
                }
                String reply = new String(packet.getData(), 0, packet.getLength(), UTF_8);
                if (!reply.startsWith("HTTP/1.1 200")) {
                    continue;
                }
                String location = header(reply, "LOCATION");
                if (location != null && isLocal(location, packet.getAddress()) && !locations.contains(location)) {
                    locations.add(location);
                }
            }
        }

        return locations;
    }

    /** Sends the search on every network that can multicast (Wi-Fi, Ethernet), or the default one. */
    private static void send(MulticastSocket socket, byte[] request, InetAddress group) throws IOException {
        DatagramPacket packet = new DatagramPacket(request, request.length, group, SSDP_PORT);
        boolean sent = false;
        for (NetworkInterface network : networks()) {
            try {
                socket.setNetworkInterface(network);
                socket.send(packet);
                sent = true;
            } catch (IOException e) {
                // try the others
            }
        }
        if (!sent) {
            socket.send(packet);
        }
    }

    private static List<NetworkInterface> networks() {
        List<NetworkInterface> result = new ArrayList<>();
        try {
            for (NetworkInterface network : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!network.isUp() || network.isLoopback() || network.isVirtual() || !network.supportsMulticast()) {
                    continue;
                }
                for (InetAddress address : Collections.list(network.getInetAddresses())) {
                    if (address instanceof Inet4Address) {
                        result.add(network);
                        break;
                    }
                }
            }
        } catch (IOException e) {
            // the default network only
        }
        return result;
    }

    // Device description

    /** The device behind this description URL, or null when it isn't a SmartTube TV. */
    private static Device describe(String location) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(location).openConnection();
        String appBase;
        String xml;
        try {
            connection.setConnectTimeout(HTTP_TIMEOUT_MS);
            connection.setReadTimeout(HTTP_TIMEOUT_MS);
            connection.setUseCaches(false);
            if (connection.getResponseCode() != 200) {
                return null;
            }
            appBase = connection.getHeaderField("Application-URL");
            xml = readAll(connection.getInputStream(), 64 * 1024);
        } finally {
            connection.disconnect();
        }

        if (appBase == null || !MANUFACTURER.equals(tag(xml, "manufacturer"))) {
            return null;
        }
        // The app has to live on the device that answered too
        if (!sameHost(appBase, location)) {
            return null;
        }

        String udn = tag(xml, "UDN");
        String name = tag(xml, "friendlyName");
        String id = udn != null && !udn.isEmpty() ? udn.replaceFirst("^uuid:", "") : location;
        String appUrl = (appBase.endsWith("/") ? appBase : appBase + "/") + APP_NAME;
        return new Device(id, name != null && !name.isEmpty() ? name : "TV", appUrl);
    }

    // Helpers

    static String header(String message, String name) {
        for (String line : message.split("\r\n")) {
            int colon = line.indexOf(':');
            if (colon > 0 && line.substring(0, colon).trim().equalsIgnoreCase(name)) {
                return line.substring(colon + 1).trim();
            }
        }
        return null;
    }

    static String tag(String xml, String name) {
        Matcher matcher = Pattern.compile("<" + name + "(?:\\s[^>]*)?>([^<]*)</" + name + ">", Pattern.CASE_INSENSITIVE).matcher(xml);
        return matcher.find() ? unescapeXml(matcher.group(1).trim()) : null;
    }

    private static String unescapeXml(String value) {
        return value.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&");
    }

    /**
     * Only talk to devices on this network: the URL must point at the device that answered, or at
     * least at a private address given as a number (never a name to look up or a host on the internet).
     */
    static boolean isLocal(String url, InetAddress sender) {
        try {
            URL parsed = new URL(url);
            if (!"http".equals(parsed.getProtocol().toLowerCase(Locale.ROOT))) {
                return false;
            }
            String host = parsed.getHost();
            if (sender != null && sender.getHostAddress().equals(host)) {
                return true;
            }
            if (!host.matches("\\d{1,3}(\\.\\d{1,3}){3}")) {
                return false;
            }
            InetAddress address = InetAddress.getByName(host); // a literal: no lookup
            return address.isSiteLocalAddress() || address.isLinkLocalAddress();
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean sameHost(String url, String other) {
        try {
            URL a = new URL(url);
            URL b = new URL(other);
            return "http".equals(a.getProtocol().toLowerCase(Locale.ROOT)) && a.getHost().equals(b.getHost());
        } catch (IOException e) {
            return false;
        }
    }

    private static String readAll(InputStream in, int limit) throws IOException {
        try (InputStream input = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1 && out.size() < limit) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), UTF_8);
        }
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
