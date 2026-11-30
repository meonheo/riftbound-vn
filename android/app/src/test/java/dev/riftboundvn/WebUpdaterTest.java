package dev.riftboundvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class WebUpdaterTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    // ---- gia lap: assets dong goi, may chu, noi luu phien ban ----
    static class FakeNet implements WebUpdater.Net {
        final Map<String, byte[]> files = new HashMap<>();
        boolean offline;
        String failOn;                       // duong dan se nem loi khi tai
        final java.util.List<String> downloaded = new java.util.ArrayList<>();
        @Override public String getText(String p) throws IOException {
            if (offline) throw new IOException("offline");
            byte[] b = files.get(p);
            if (b == null) throw new FileNotFoundException(p);
            return new String(b, StandardCharsets.UTF_8);
        }
        @Override public void download(String p, File dest) throws IOException {
            if (offline) throw new IOException("offline");
            if (p.equals(failOn)) throw new IOException("loi mang giua chung");
            byte[] b = files.get(p);
            if (b == null) throw new FileNotFoundException(p);
            Files.write(dest.toPath(), b);
            downloaded.add(p);
        }
    }
    static class MemStore implements WebUpdater.Store {
        String v;
        @Override public String get() { return v; }
        @Override public void put(String x) { v = x; }
    }

    static String sha(String s) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest(s.getBytes(StandardCharsets.UTF_8))) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    static String versionJson(String v, Map<String, String> content) throws Exception {
        StringBuilder sb = new StringBuilder("{\"v\":\"" + v + "\",\"files\":{");
        boolean first = true;
        for (Map.Entry<String, String> e : content.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            sb.append('"').append(e.getKey()).append("\":\"").append(sha(e.getValue())).append('"');
        }
        return sb.append("}}").toString();
    }

    File base;
    Map<String, String> bundled;           // noi dung assets dong goi
    FakeNet net;
    MemStore store;
    WebUpdater up;

    WebUpdater.Assets assets() {
        return path -> {
            String c = bundled.get(path);
            if (c == null) throw new FileNotFoundException(path);
            return new ByteArrayInputStream(c.getBytes(StandardCharsets.UTF_8));
        };
    }

    @Before
    public void setUp() throws Exception {
        base = tmp.newFolder("files");
        bundled = new LinkedHashMap<>();
        bundled.put("index.html", "<html>v1</html>");
        bundled.put("data/prices.json", "{\"d\":\"2026-11-27\"}");
        bundled.put("data/cards.js", "cards-v1");
        bundled.put("version.json", versionJson("2026-11-27T00:00:00Z", new LinkedHashMap<String, String>() {{
            put("index.html", "<html>v1</html>"); put("data/prices.json", "{\"d\":\"2026-11-27\"}"); put("data/cards.js", "cards-v1");
        }}));
        net = new FakeNet();
        store = new MemStore();
        up = new WebUpdater(base, net, assets(), store);
        up.reconcile();
    }

    /** Dat ban tren may chu: cac file moi + version.json khop. */
    void serve(String v, Map<String, String> content) throws Exception {
        net.files.clear();
        for (Map.Entry<String, String> e : content.entrySet()) net.files.put(e.getKey(), e.getValue().getBytes(StandardCharsets.UTF_8));
        net.files.put("version.json", versionJson(v, content).getBytes(StandardCharsets.UTF_8));
    }

    Map<String, String> remoteV2() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("index.html", "<html>v1</html>");                 // khong doi
        m.put("data/prices.json", "{\"d\":\"2026-11-28\"}");     // doi
        m.put("data/cards.js", "cards-v1");                      // khong doi
        m.put("data/extra_cards.js", "extra-v1");                // file moi
        return m;
    }

    String read(String rel) throws IOException {
        File f = new File(up.webDir(), rel);
        return f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : null;
    }

    boolean noTempLeft() {
        for (String n : base.list()) if (n.startsWith("web.tmp-") || n.startsWith("web.bak-")) return false;
        return true;
    }

    @Test public void firstRunStoresBundledVersion() {
        assertEquals("2026-11-27T00:00:00Z", store.get());
    }

    @Test public void sameVersionDoesNothing() throws Exception {
        serve("2026-11-27T00:00:00Z", remoteV2());
        assertEquals(WebUpdater.Result.NO_UPDATE, up.run());
        assertTrue(net.downloaded.isEmpty());
    }

    @Test public void downloadsOnlyChangedFilesAndApplies() throws Exception {
        serve("2026-11-28T00:00:00Z", remoteV2());
        assertEquals(WebUpdater.Result.UPDATED, up.run());
        assertEquals(new java.util.HashSet<>(java.util.Arrays.asList("data/prices.json", "data/extra_cards.js")), new java.util.HashSet<>(net.downloaded));   // chi file doi/moi
        assertEquals("{\"d\":\"2026-11-28\"}", read("data/prices.json"));
        assertEquals("extra-v1", read("data/extra_cards.js"));
        assertNull(read("index.html"));                           // khong doi -> van lay tu assets
        assertEquals("2026-11-28T00:00:00Z", store.get());
        assertTrue(noTempLeft());
        // lan sau cung ban: khong tai lai
        net.downloaded.clear();
        assertEquals(WebUpdater.Result.NO_UPDATE, up.run());
        assertTrue(net.downloaded.isEmpty());
    }

    @Test public void shaMismatchLeavesEverythingUntouched() throws Exception {
        serve("2026-11-28T00:00:00Z", remoteV2());
        net.files.put("data/extra_cards.js", "bi-sua-tren-duong".getBytes(StandardCharsets.UTF_8));   // noi dung khong khop sha
        assertEquals(WebUpdater.Result.FAILED, up.run());
        assertNull(read("data/prices.json"));                     // file tot tai truoc do cung KHONG duoc ap dung
        assertNull(read("data/extra_cards.js"));
        assertEquals("2026-11-27T00:00:00Z", store.get());        // phien ban khong doi
        assertTrue(noTempLeft());
    }

    @Test public void networkErrorMidwayDoesNotApply() throws Exception {
        serve("2026-11-28T00:00:00Z", remoteV2());
        net.failOn = "data/extra_cards.js";
        assertEquals(WebUpdater.Result.FAILED, up.run());
        assertNull(read("data/prices.json"));
        assertEquals("2026-11-27T00:00:00Z", store.get());
        assertTrue(noTempLeft());
    }

    @Test public void offlineIsHarmless() {
        net.offline = true;
        assertEquals(WebUpdater.Result.FAILED, up.run());
        assertEquals("2026-11-27T00:00:00Z", store.get());
    }

    @Test public void failureWhileApplyingRollsBack() throws Exception {
        // dua san mot ban da tai (v2) vao webDir, roi cap nhat len v3 va gay loi sau khi da chuyen 1 file
        serve("2026-11-28T00:00:00Z", remoteV2());
        assertEquals(WebUpdater.Result.UPDATED, up.run());
        Map<String, String> v3 = remoteV2();
        v3.put("data/prices.json", "{\"d\":\"2026-11-29\"}");
        v3.put("data/extra_cards.js", "extra-v2");
        serve("2026-11-29T00:00:00Z", v3);
        up.failApplyAfter = 1;                                    // da chuyen 1 file thi loi
        assertEquals(WebUpdater.Result.FAILED, up.run());
        assertEquals("{\"d\":\"2026-11-28\"}", read("data/prices.json"));   // hoan tac ve ban v2
        assertEquals("extra-v1", read("data/extra_cards.js"));
        assertEquals("2026-11-28T00:00:00Z", store.get());
        assertTrue(noTempLeft());
        // thu lai khong loi -> len v3
        up.failApplyAfter = -1;
        assertEquals(WebUpdater.Result.UPDATED, up.run());
        assertEquals("{\"d\":\"2026-11-29\"}", read("data/prices.json"));
        assertEquals("extra-v2", read("data/extra_cards.js"));
    }

    @Test public void ignoresDesktopBriefsAndTraversal() throws Exception {
        Map<String, String> m = remoteV2();
        m.put("desktop/index.html", "x");
        m.put("briefs/a.md", "x");
        m.put("../evil.js", "x");
        m.put("data/../../evil2.js", "x");
        serve("2026-11-28T00:00:00Z", m);
        assertEquals(WebUpdater.Result.UPDATED, up.run());
        assertFalse(net.downloaded.contains("desktop/index.html"));
        assertFalse(net.downloaded.contains("briefs/a.md"));
        assertFalse(net.downloaded.contains("../evil.js"));
        assertFalse(new File(base, "evil.js").exists());
        assertFalse(new File(base.getParentFile(), "evil.js").exists());
        assertFalse(new File(base, "evil2.js").exists());
    }

    @Test public void bogusVersionJsonIsRejected() throws Exception {
        net.files.put("version.json", "{\"v\":\"2030-01-01T00:00:00Z\",\"files\":{\"x.js\":\"abc\"}}".getBytes(StandardCharsets.UTF_8));
        assertEquals(WebUpdater.Result.FAILED, up.run());
        net.files.put("version.json", "khong phai json".getBytes(StandardCharsets.UTF_8));
        assertEquals(WebUpdater.Result.FAILED, up.run());
        assertEquals("2026-11-27T00:00:00Z", store.get());
    }

    @Test public void newerBundledApkWipesStaleDownloads() throws Exception {
        serve("2026-11-28T00:00:00Z", remoteV2());
        assertEquals(WebUpdater.Result.UPDATED, up.run());
        assertEquals("{\"d\":\"2026-11-28\"}", read("data/prices.json"));
        // cai APK moi hon (assets dong goi v 2026-12-01) de len ban cu: file da tai khong duoc che assets moi
        bundled.put("version.json", versionJson("2026-12-01T00:00:00Z", new LinkedHashMap<String, String>() {{ put("index.html", "<html>v9</html>"); }}));
        new WebUpdater(base, net, assets(), store).reconcile();
        assertNull(read("data/prices.json"));
        assertEquals("2026-12-01T00:00:00Z", store.get());
    }

    @Test public void resolveBlocksTraversal() throws Exception {
        File web = new File(base, "web");
        assertTrue(WebUpdater.resolve(web, "data/cards.js") != null);
        assertNull(WebUpdater.resolve(web, "../x"));
        assertNull(WebUpdater.resolve(web, "data/../../x"));
        assertNull(WebUpdater.resolve(web, "/etc/passwd"));
        assertNull(WebUpdater.resolve(web, ""));
        assertFalse(WebUpdater.safePath("desktop/index.html"));
        assertFalse(WebUpdater.safePath("a//b"));
        assertTrue(WebUpdater.safePath("img/ogn-001-298.webp"));
    }

    @Test public void sha256MatchesKnownVector() throws Exception {
        InputStream in = new ByteArrayInputStream("abc".getBytes(StandardCharsets.UTF_8));
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", WebUpdater.sha256(in));
    }
}
