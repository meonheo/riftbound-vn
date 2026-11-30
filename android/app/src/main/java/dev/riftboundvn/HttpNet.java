package dev.riftboundvn;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/** Tai file web tu GitHub Pages cua repo (HTTPS, timeout ~8 giay). */
public class HttpNet implements WebUpdater.Net {
    static final String BASE = "https://meonheo.github.io/riftbound-vn/";
    private static final int TIMEOUT_MS = 8000;
    private static final long MAX_BYTES = 40L << 20;   // chan file bat thuong qua lon

    private final String base;

    public HttpNet() { this(BASE); }
    public HttpNet(String base) { this.base = base; }

    private static String encode(String rel) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (String seg : rel.split("/")) {
            if (sb.length() > 0) sb.append('/');
            sb.append(URLEncoder.encode(seg, "UTF-8").replace("+", "%20"));
        }
        return sb.toString();
    }

    private HttpURLConnection open(String rel) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(base + encode(rel)).openConnection();
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(TIMEOUT_MS);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("Accept-Encoding", "identity");
        c.setRequestProperty("User-Agent", "RiftboundVN-APK");
        if (c.getResponseCode() != 200) { c.disconnect(); throw new IOException("HTTP " + c.getResponseCode() + " " + rel); }
        return c;
    }

    private static void pump(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[1 << 16];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > MAX_BYTES) throw new IOException("file qua lon");
            out.write(buf, 0, n);
        }
    }

    @Override
    public String getText(String rel) throws IOException {
        HttpURLConnection c = open(rel);
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            pump(in, out);
            return out.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    @Override
    public void download(String rel, File dest) throws IOException {
        HttpURLConnection c = open(rel);
        try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(dest)) {
            pump(in, out);
        } finally {
            c.disconnect();
        }
    }
}
