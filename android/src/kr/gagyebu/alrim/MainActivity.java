package kr.gagyebu.alrim;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.OutputStream;

/** 가계부 화면. 웹앱을 그대로 띄우므로 화면은 앱을 다시 설치하지 않아도 새로워진다. */
public class MainActivity extends Activity {
    static final String URL = "https://csd123074-byte.github.io/YJ-SI/";
    static final int PICK = 1, SAVE = 2;
    WebView web;
    private ValueCallback<Uri[]> picking;
    private String saving;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.setBackgroundColor(0xfffffaf5);
        setContentView(web);
        WebSettings w = web.getSettings();
        w.setJavaScriptEnabled(true); w.setDomStorageEnabled(true); w.setDatabaseEnabled(true);
        w.setAllowFileAccess(false); w.setAllowContentAccess(false); w.setTextZoom(100);
        web.addJavascriptInterface(new Bridge(), "GagyebuApp");
        web.setWebViewClient(new WebViewClient() {
            // 가계부 말고 다른 주소는 이 앱 안에서 열지 않는다. 그래서 Bridge는 가계부만 쓸 수 있다
            @Override public boolean shouldOverrideUrlLoading(WebView v, String u) { if (ours(u)) return false; outside(u); return true; }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) { if (r.isForMainFrame()) offline(); }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (picking != null) picking.onReceiveValue(null);
                picking = cb;
                try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), PICK); }
                catch (android.content.ActivityNotFoundException e) { picking = null; return false; }
                return true;
            }
        });
        web.setDownloadListener(new DownloadListener() { public void onDownloadStart(String u, String a, String d, String m, long n) { outside(u); } });
        web.loadUrl(URL);
    }
    static boolean ours(String u) { return u.startsWith(URL); }
    private void outside(String u) {
        if (!u.startsWith("https://")) return;
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (android.content.ActivityNotFoundException e) { /* 열 앱이 없으면 그대로 둔다 */ }
    }
    private void offline() {
        web.loadDataWithBaseURL(null, "<meta name=viewport content='width=device-width'><body style='background:#fffaf5;color:#4a352b;font:18px/1.6 sans-serif;padding:30vh 24px;text-align:center'>가계부를 열지 못했어요.<br>인터넷 연결을 확인해 주세요.<p><a href='" + URL + "' style='display:inline-block;padding:14px 28px;border-radius:24px;background:#ffb57d;color:#4a2c18;text-decoration:none'>다시 열기</a>", "text/html", "UTF-8", null);
    }

    @Override protected void onActivityResult(int q, int r, Intent d) {
        Uri u = r == RESULT_OK && d != null ? d.getData() : null;
        if (q == PICK && picking != null) { picking.onReceiveValue(u == null ? null : new Uri[]{u}); picking = null; }
        if (q == SAVE && u != null && saving != null) {
            try { OutputStream o = getContentResolver().openOutputStream(u, "wt"); o.write(saving.getBytes("UTF-8")); o.close(); toast("파일로 저장했어요"); }
            catch (Exception e) { toast("파일을 저장하지 못했어요"); }
        }
        if (q == SAVE) saving = null;
    }
    private void toast(String t) { android.widget.Toast.makeText(this, t, android.widget.Toast.LENGTH_SHORT).show(); }

    /** 뒤로: 열린 창을 먼저 닫고, 앞 화면이 있으면 돌아가고, 없으면 앱을 나간다. */
    @Override public void onBackPressed() {
        web.evaluateJavascript("(()=>{const d=document.querySelector('dialog[open]');if(!d)return 0;d.close();return 1})()", new ValueCallback<String>() {
            public void onReceiveValue(String v) { if ("1".equals(v)) return; if (web.canGoBack()) web.goBack(); else finish(); }
        });
    }
    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }

    /** 가계부 화면이 폰 기능을 부르는 통로 */
    final class Bridge {
        private final Store s = new Store(MainActivity.this);
        @JavascriptInterface public int version() {
            try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; } catch (android.content.pm.PackageManager.NameNotFoundException e) { return 0; }
        }
        @JavascriptInterface public String code() { return s.home().isEmpty() ? "" : s.project() + "." + s.home(); }
        /** 가계부에 연결되면 알림 기록도 같은 가계부로 맞춘다. 끊으면 빈 값이 온다. */
        @JavascriptInterface public void connect(String c) {
            if (c.equals(code())) return;
            String[] x = c.split("\\.");
            synchronized (Store.LOCK) {
                android.content.SharedPreferences.Editor e = s.p.edit().remove("project").remove("home").remove("by").remove("queue").remove("seen").remove("stuck");
                if (x.length == 2) e.putString("project", x[0]).putString("home", x[1]);
                e.commit();
            }
        }
        @JavascriptInterface public String status() { return AlarmActivity.status(MainActivity.this, s); }
        @JavascriptInterface public void openAlarm() { startActivity(new Intent(MainActivity.this, AlarmActivity.class)); }
        @JavascriptInterface public void share(String t) { startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), null)); }
        @JavascriptInterface public void save(final String name, final String text) {
            runOnUiThread(new Runnable() { public void run() {
                saving = text;
                startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/csv").putExtra(Intent.EXTRA_TITLE, name), SAVE);
            } });
        }
    }
}
