package dev.riftboundvn;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** WebView chay ban PWA dong goi trong assets, phuc vu qua https://appassets.androidplatform.net/assets/. */
public class MainActivity extends Activity {
    private static final String ORIGIN = "https://appassets.androidplatform.net";
    private static final String START_URL = ORIGIN + "/assets/index.html";
    private static final int REQ_FILE = 1, REQ_SAVE = 2, REQ_CAMERA = 3;

    /** Chay o dau moi tai lieu: chuyen tai file blob va Web Share sang cau noi RBAndroid. */
    private static final String SHIM =
        "(function(){if(window.__rbShim)return;window.__rbShim=1;" +
        "if(!window.RBAndroid)return;" +
        "var oc=HTMLAnchorElement.prototype.click;" +
        "HTMLAnchorElement.prototype.click=function(){" +
          "var h=this.href||'',n=this.getAttribute('download');" +
          "if(n!==null&&h.indexOf('blob:')===0){" +
            "fetch(h).then(function(r){return r.text();})" +
              ".then(function(t){RBAndroid.saveText(n||'riftbound.txt',t);})" +
              ".catch(function(e){console.error('RBAndroid save',e);});" +
            "return;}" +
          "return oc.apply(this,arguments);};" +
        "if(!navigator.share){" +
          "navigator.canShare=function(d){return !!d&&(!!(d.files&&d.files.length)||!!d.text||!!d.title||!!d.url);};" +
          "navigator.share=function(d){d=d||{};" +
            "var f=d.files&&d.files[0];" +
            "var p=f?f.text():Promise.resolve([d.text,d.url].filter(Boolean).join('\\n'));" +
            "return p.then(function(t){RBAndroid.shareText(d.title||(f&&f.name)||'',t);});};" +
        "}})();";

    private WebView web;
    private WebUpdater updater;
    private ExecutorService bg;
    private volatile boolean pageDone, updatePending;
    private ValueCallback<Uri[]> fileCallback;
    private String pendingSaveText;
    private PermissionRequest pendingCam;   // yeu cau camera cua trang dang cho nguoi dung tra loi hop thoai quyen

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        // tu cap nhat phan web: file da tai nam trong filesDir/web, uu tien hon assets dong goi (origin giu nguyen -> khong mat localStorage)
        final SharedPreferences prefs = getSharedPreferences("web", MODE_PRIVATE);
        updater = new WebUpdater(getFilesDir(), new HttpNet(),
                path -> getAssets().open(path),
                new WebUpdater.Store() {
                    @Override public String get() { return prefs.getString("v", null); }
                    @Override public void put(String v) { prefs.edit().putString("v", v).apply(); }
                });
        updater.reconcile();
        final WebViewAssetLoader.AssetsPathHandler packed = new WebViewAssetLoader.AssetsPathHandler(this);
        final File webDir = updater.webDir();
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", path -> {
                    File f = WebUpdater.resolve(webDir, path);
                    if (f != null && f.isFile()) {
                        try {
                            return new WebResourceResponse(mimeOf(path), null, new FileInputStream(f));
                        } catch (IOException e) { /* roi xuong assets */ }
                    }
                    return packed.handle(path);
                })
                .build();

        web = new WebView(this);
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        web.setBackgroundColor(night ? Color.BLACK : Color.rgb(0xF2, 0xF2, 0xF7));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);      // localStorage: bulk, deck, cai dat
        s.setAllowFileAccess(false);       // assets di qua WebViewAssetLoader, khong can file://
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        // Quet the: video camera (getUserMedia) phai tu phat. WebView mac dinh doi luot cham moi cho play(),
        // ma play() chi chay SAU khi xin quyen + mo camera -> luot cham da het -> khung ngam den, OCR khong co anh.
        s.setMediaPlaybackRequiresUserGesture(false);
        // trang tu lo mau sang/toi: khong de WebView tu lam toi
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(s, false);
        }

        web.addJavascriptInterface(new Bridge(), "RBAndroid");
        final boolean docStart = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT);
        if (docStart) {
            WebViewCompat.addDocumentStartJavaScript(web, SHIM, Collections.singleton(ORIGIN));
        }

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                return loader.shouldInterceptRequest(req.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if (isAppUrl(u.toString())) return false;
                // link ngoai app: mo bang trinh duyet
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(MainActivity.this, "Không mở được liên kết", Toast.LENGTH_SHORT).show();
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                pageDone = true;
                if (updatePending && isAppUrl(url)) notifyUpdate();
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                if (!docStart && isAppUrl(url)) view.evaluateJavascript(SHIM, null);
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try {
                    startActivityForResult(params.createIntent(), REQ_FILE);
                } catch (ActivityNotFoundException e) {
                    fileCallback = null;
                    cb.onReceiveValue(null);
                    Toast.makeText(MainActivity.this, "Không có ứng dụng chọn file", Toast.LENGTH_SHORT).show();
                }
                return true;
            }

            /** Quet the: getUserMedia({video}) tu trang app → xin quyen CAMERA cua he thong roi moi cap cho WebView. */
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> handleWebPermission(request));
            }

            @Override
            public void onPermissionRequestCanceled(PermissionRequest request) {
                if (pendingCam == request) pendingCam = null;
            }
        });

        setContentView(web);

        if (state == null || web.restoreState(state) == null) web.loadUrl(START_URL);

        // nen: co mang thi tai ban moi; xong thi bao trang hien nut "Tai lai" (khong tu tai lai khi nguoi dung dang thao tac)
        bg = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "web-updater"); t.setDaemon(true); return t; });
        bg.execute(() -> {
            if (updater.run() == WebUpdater.Result.UPDATED) {
                updatePending = true;
                runOnUiThread(() -> { if (pageDone) notifyUpdate(); });
            }
        });
    }

    /** Chi cap CAMERA (RESOURCE_VIDEO_CAPTURE) cho trang thuoc origin appassets; mic va moi quyen khac bi tu choi. */
    private void handleWebPermission(PermissionRequest req) {
        boolean video = false;
        for (String r : req.getResources()) if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(r)) video = true;
        if (!video || web == null || !isAppUrl(req.getOrigin().toString()) || !isAppUrl(web.getUrl())) { req.deny(); return; }
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            req.grant(new String[] { PermissionRequest.RESOURCE_VIDEO_CAPTURE });
            return;
        }
        if (pendingCam != null) pendingCam.deny();
        pendingCam = req;
        requestPermissions(new String[] { Manifest.permission.CAMERA }, REQ_CAMERA);   // ket qua o onRequestPermissionsResult
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        if (req == REQ_CAMERA) {
            PermissionRequest p = pendingCam;
            pendingCam = null;
            if (p != null) {
                // tu choi → deny: getUserMedia trong trang bao NotAllowedError, trang hien huong dan bat quyen
                if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) p.grant(new String[] { PermissionRequest.RESOURCE_VIDEO_CAPTURE });
                else p.deny();
            }
            return;
        }
        super.onRequestPermissionsResult(req, perms, results);
    }

    private void notifyUpdate() {
        updatePending = false;
        if (web != null && isAppUrl(web.getUrl())) web.evaluateJavascript("window.rbUpdateReady&&window.rbUpdateReady()", null);
    }

    private static String mimeOf(String path) {
        String p = path.toLowerCase(java.util.Locale.ROOT);
        if (p.endsWith(".html")) return "text/html";
        if (p.endsWith(".js")) return "application/javascript";
        if (p.endsWith(".json")) return "application/json";
        if (p.endsWith(".webmanifest")) return "application/manifest+json";
        if (p.endsWith(".css")) return "text/css";
        if (p.endsWith(".webp")) return "image/webp";
        if (p.endsWith(".png")) return "image/png";
        if (p.endsWith(".jpg") || p.endsWith(".jpeg")) return "image/jpeg";
        if (p.endsWith(".svg")) return "image/svg+xml";
        if (p.endsWith(".woff2")) return "font/woff2";
        return "application/octet-stream";
    }

    private static boolean isAppUrl(String url) {
        return url != null && (url.equals(ORIGIN) || url.startsWith(ORIGIN + "/"));
    }

    /** Cau noi JS -> Android; chi chay khi trang hien tai thuoc origin appassets. */
    private class Bridge {
        @JavascriptInterface
        public void saveText(final String name, final String text) {
            runOnUiThread(() -> {
                if (!isAppUrl(web.getUrl())) return;
                pendingSaveText = text;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TITLE, name);
                try {
                    startActivityForResult(i, REQ_SAVE);
                } catch (ActivityNotFoundException e) {
                    pendingSaveText = null;
                    Toast.makeText(MainActivity.this, "Không lưu được file", Toast.LENGTH_SHORT).show();
                }
            });
        }

        /** Dat mau + mau icon thanh trang thai/dieu huong theo nen hien tai cua trang. */
        @JavascriptInterface
        public void setBars(final String color, final boolean darkBg) {
            final int c;
            try { c = Color.parseColor(color); } catch (Exception e) { return; }
            runOnUiThread(() -> {
                if (web == null || !isAppUrl(web.getUrl())) return;
                Window w = getWindow();
                w.setStatusBarColor(c);
                w.setNavigationBarColor(c);
                if (Build.VERSION.SDK_INT >= 30) {
                    WindowInsetsController ic = w.getInsetsController();
                    if (ic != null) {
                        int m = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                        ic.setSystemBarsAppearance(darkBg ? 0 : m, m);
                    }
                } else {
                    View d = w.getDecorView();
                    int f = d.getSystemUiVisibility();
                    int m = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                    d.setSystemUiVisibility(darkBg ? (f & ~m) : (f | m));
                }
            });
        }

        /** Phien ban APK dang cai: {"code":<versionCode>,"name":"<versionName>"}; trang web so voi Release moi nhat de bao co ban moi. */
        @JavascriptInterface
        public String appVersion() {
            try {
                android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
                long code = Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode;
                return new org.json.JSONObject().put("code", code).put("name", pi.versionName == null ? "" : pi.versionName).toString();
            } catch (Exception e) {
                return "{}";
            }
        }

        @JavascriptInterface
        public void shareText(final String title, final String text) {
            runOnUiThread(() -> {
                if (!isAppUrl(web.getUrl())) return;
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, text);
                if (title != null && !title.isEmpty()) i.putExtra(Intent.EXTRA_SUBJECT, title);
                startActivity(Intent.createChooser(i, title != null && !title.isEmpty() ? title : null));
            });
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == REQ_FILE) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
                fileCallback = null;
            }
            return;
        }
        if (req == REQ_SAVE) {
            String text = pendingSaveText;
            pendingSaveText = null;
            Uri uri = (res == RESULT_OK && data != null) ? data.getData() : null;
            if (uri == null || text == null) return;
            try (OutputStream os = getContentResolver().openOutputStream(uri, "wt")) {
                if (os == null) throw new java.io.IOException("no stream");
                os.write(text.getBytes(StandardCharsets.UTF_8));
                Toast.makeText(this, "Đã lưu", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Không lưu được file", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        super.onActivityResult(req, res, data);
    }

    @Override
    public void onBackPressed() {
        // app dung history.pushState cho lop chi tiet/sheet: Back cua Android lui mot buoc
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onDestroy() {
        if (pendingCam != null) { pendingCam.deny(); pendingCam = null; }
        if (bg != null) bg.shutdownNow();
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
