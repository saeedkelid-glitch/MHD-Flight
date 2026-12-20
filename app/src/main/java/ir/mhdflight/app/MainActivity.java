package ir.mhdflight.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.view.View;
import android.view.WindowInsets;

public class MainActivity extends Activity {
    private WebView web;
    static final String OFFICIAL = "https://fids.airport.ir/102/%D8%A7%D8%B7%D9%84%D8%A7%D8%B9%D8%A7%D8%AA-%D9%BE%D8%B1%D9%88%D8%A7%D8%B2-%D9%81%D8%B1%D9%88%D8%AF%DA%AF%D8%A7%D9%87-%D9%85%D8%B4%D9%87%D8%AF";
    static final String LEGACY = "https://fids.airport.ir/?public_airport_id=102";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(11,23,41));
        getWindow().setNavigationBarColor(Color.rgb(11,23,41));
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(11,23,41));
        if (android.os.Build.VERSION.SDK_INT >= 35) web.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return insets;
        });
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        setContentView(web);
        web.setWebViewClient(new WebViewClient() {
            @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("https".equals(u.getScheme()) && "mhdflight.local".equals(u.getHost())) {
                    String path = u.getPath();
                    if ("/index.html".equals(path)) {
                        try { return new android.webkit.WebResourceResponse("text/html", "UTF-8", getAssets().open("index.html")); }
                        catch (java.io.IOException ignored) { }
                    }
                    return new android.webkit.WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", java.util.Collections.emptyMap(), new java.io.ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(view,request);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if (request.isForMainFrame() && OfficialActivity.isBoard(u)) {
                    startActivity(new Intent(MainActivity.this, OfficialActivity.class).setData(u));
                }
                return true;
            }
        });
        web.loadUrl("https://mhdflight.local/index.html");
        if (state == null) startActivity(new Intent(this, OfficialActivity.class).setData(Uri.parse(OFFICIAL)));
    }
    @Override protected void onDestroy() { if (web != null) { web.stopLoading(); web.destroy(); } super.onDestroy(); }
}
