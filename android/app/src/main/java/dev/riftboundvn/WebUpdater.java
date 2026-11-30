package dev.riftboundvn;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Tu cap nhat phan web (assets) khong can cai lai APK.
 * - version.json = {"v": "<UTC ISO>", "files": {"<duong dan>": "<sha256>"}} (do tools/build_index.py sinh, Pages phuc vu).
 * - Ban dang dung = file trong webDir (filesDir/web) neu co, khong thi file dong goi trong assets (sha lay tu version.json dong goi).
 * - Tai file doi vao thu muc tam, kiem sha256; du va dung het moi chuyen sang webDir (co sao luu de hoan tac); loi bat ky -> giu nguyen ban cu.
 * Lop thuan Java (khong phu thuoc Android) de test bang JUnit.
 */
public class WebUpdater {
    /** Lay du lieu tu may chu; duong dan tuong doi goc trang (vd "version.json", "data/prices.json"). */
    public interface Net {
        String getText(String relPath) throws IOException;
        void download(String relPath, File dest) throws IOException;
    }
    /** Mo file dong goi trong assets; nem IOException neu khong co. */
    public interface Assets { InputStream open(String path) throws IOException; }
    /** Noi luu phien ban web dang dung (SharedPreferences). */
    public interface Store { String get(); void put(String v); }

    public enum Result { NO_UPDATE, UPDATED, FAILED }

    private static final Pattern SHA = Pattern.compile("^[0-9a-f]{64}$");

    private final File baseDir;   // filesDir
    private final File webDir;    // filesDir/web
    private final Net net;
    private final Assets assets;
    private final Store store;
    /** Chi de test: nem loi gia lap sau khi da chuyen N file (khi ap dung). */
    int failApplyAfter = -1;

    public WebUpdater(File baseDir, Net net, Assets assets, Store store) {
        this.baseDir = baseDir;
        this.webDir = new File(baseDir, "web");
        this.net = net;
        this.assets = assets;
        this.store = store;
    }

    public File webDir() { return webDir; }

    // ---------- tien ich ----------

    /** Duong dan tuong doi hop le de cap nhat: khong thoat khoi thu muc, bo qua desktop/ va briefs/. */
    public static boolean safePath(String p) {
        if (p == null || p.isEmpty() || p.length() > 300) return false;
        if (p.startsWith("/") || p.indexOf('\\') >= 0 || p.indexOf('\0') >= 0) return false;
        for (String seg : p.split("/", -1)) {
            if (seg.isEmpty() || seg.equals(".") || seg.equals("..")) return false;
        }
        return !(p.startsWith("desktop/") || p.startsWith("briefs/"));
    }

    /** File trong webDir ung voi duong dan phuc vu (chong ../); null neu khong hop le. */
    public static File resolve(File webDir, String path) {
        if (path == null || path.isEmpty() || path.startsWith("/") || path.indexOf('\\') >= 0) return null;
        for (String seg : path.split("/", -1)) {
            if (seg.isEmpty() || seg.equals(".") || seg.equals("..")) return null;
        }
        try {
            File f = new File(webDir, path);
            String root = webDir.getCanonicalPath() + File.separator;
            return f.getCanonicalPath().startsWith(root) ? f : null;
        } catch (IOException e) {
            return null;
        }
    }

    public static String sha256(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) { return sha256(in); }
    }

    public static String sha256(InputStream in) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[1 << 16];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    static void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.isDirectory() ? f.listFiles() : null;
        if (kids != null) for (File k : kids) deleteRecursive(k);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }

    private static void move(File from, File to) throws IOException {
        File parent = to.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) throw new IOException("khong tao duoc " + parent);
        try {
            Files.move(from.toPath(), to.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String readAssetText(String name) {
        try (InputStream in = assets.open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        } catch (IOException e) {
            return null;
        }
    }

    private static Map<String, String> filesOf(JSONObject o) throws Exception {
        Map<String, String> m = new LinkedHashMap<>();
        JSONObject fs = o.getJSONObject("files");
        Iterator<String> it = fs.keys();
        while (it.hasNext()) { String k = it.next(); m.put(k, fs.getString(k)); }
        return m;
    }

    private String bundledVersion;
    private Map<String, String> bundledFiles = new LinkedHashMap<>();

    private void loadBundled() {
        String t = readAssetText("version.json");
        if (t == null) return;
        try {
            JSONObject o = new JSONObject(t);
            bundledVersion = o.getString("v");
            bundledFiles = filesOf(o);
        } catch (Exception e) {
            bundledVersion = null;
        }
    }

    // ---------- khoi dong ----------

    /**
     * Goi truoc khi WebView tai trang. APK moi cai de len (ban dong goi moi hon ban da tai) thi bo file da tai
     * de khong che mat assets moi hon; dong thoi dat phien ban ban dau = ban dong goi.
     */
    public void reconcile() {
        loadBundled();
        if (bundledVersion == null) return;
        String cur = store.get();
        if (cur == null || cur.compareTo(bundledVersion) < 0) {
            deleteRecursive(webDir);
            store.put(bundledVersion);
        }
    }

    // ---------- cap nhat ----------

    private String currentSha(String path) throws IOException {
        File f = resolve(webDir, path);
        if (f != null && f.isFile()) return sha256(f);
        return bundledFiles.get(path);
    }

    /** Chay mot lan cap nhat (goi tu luong nen). Khong nem loi: moi su co -> FAILED/NO_UPDATE, ban cu nguyen ven. */
    public Result run() {
        File tmp = null, bak = null;
        try {
            loadBundled();
            String cur = store.get();
            if (cur == null) cur = bundledVersion;

            JSONObject remote = new JSONObject(net.getText("version.json"));
            String rv = remote.getString("v");
            Map<String, String> rf = filesOf(remote);
            if (!rf.containsKey("index.html")) return Result.FAILED;               // version.json la: khong ap dung
            for (String sha : rf.values()) if (!SHA.matcher(sha).matches()) return Result.FAILED;
            if (cur != null && rv.compareTo(cur) <= 0) return Result.NO_UPDATE;

            List<String> todo = new ArrayList<>();
            for (Map.Entry<String, String> e : rf.entrySet()) {
                if (!safePath(e.getKey())) continue;
                if (!e.getValue().equals(currentSha(e.getKey()))) todo.add(e.getKey());
            }
            if (todo.isEmpty()) { store.put(rv); return Result.NO_UPDATE; }

            String tag = rv.replaceAll("[^0-9A-Za-z]", "");
            tmp = new File(baseDir, "web.tmp-" + tag);
            bak = new File(baseDir, "web.bak-" + tag);
            deleteRecursive(tmp);
            deleteRecursive(bak);

            // 1) tai het vao thu muc tam, kiem sha256 tung file
            for (String p : todo) {
                File dest = new File(tmp, p);
                File parent = dest.getParentFile();
                if (parent != null && !parent.isDirectory() && !parent.mkdirs()) throw new IOException("khong tao duoc " + parent);
                net.download(p, dest);
                if (!rf.get(p).equals(sha256(dest))) throw new IOException("sai sha256: " + p);
            }

            // 2) du va dung het -> chuyen tung file sang webDir, co sao luu de hoan tac neu loi giua chung
            List<String> done = new ArrayList<>();
            try {
                for (String p : todo) {
                    if (failApplyAfter >= 0 && done.size() >= failApplyAfter) throw new IOException("loi gia lap");
                    File dest = new File(webDir, p);
                    if (dest.exists()) move(dest, new File(bak, p));
                    done.add(p);
                    move(new File(tmp, p), dest);
                }
            } catch (IOException | RuntimeException ex) {
                for (int i = done.size() - 1; i >= 0; i--) {
                    String p = done.get(i);
                    File dest = new File(webDir, p), saved = new File(bak, p);
                    //noinspection ResultOfMethodCallIgnored
                    dest.delete();
                    if (saved.exists()) { try { move(saved, dest); } catch (IOException ignore) { /* het cach */ } }
                }
                throw ex;
            }
            store.put(rv);
            return Result.UPDATED;
        } catch (Exception e) {
            return Result.FAILED;
        } finally {
            deleteRecursive(tmp);
            deleteRecursive(bak);
        }
    }

    /** Doc noi dung text da dong goi (dung cho test). */
    static byte[] utf8(String s) { return s.getBytes(StandardCharsets.UTF_8); }
}
