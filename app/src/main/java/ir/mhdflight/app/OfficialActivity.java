package ir.mhdflight.app;

import android.app.Activity;
import android.content.Intent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowInsets;
import android.webkit.*;
import android.widget.*;

public class OfficialActivity extends Activity {
    private static final String FA = "https://www.flightera.net/en/airport/Mashhad/OIMM/arrival";
    private static final String FD = "https://www.flightera.net/en/airport/Mashhad/OIMM/departure";
    private static final String AA = "https://www.airportinformation.com/MHD/arrivals";
    private static final String AD = "https://www.airportinformation.com/MHD/departures";
    private static final String AJ_A = "https://asemanjoo.ir/airport/MHD/arrivals";
    private static final String AJ_D = "https://asemanjoo.ir/airport/MHD";
    private static final String[] URLS = {MainActivity.OFFICIAL, MainActivity.LEGACY, FA, FD, AA, AD, AJ_A, AJ_D};
    private static final String[] LABELS = {"FIDS مشهد • نشانی جدید", "FIDS • نشانی قبلی", "Flightera • ورودی", "Flightera • خروجی", "Airport Information • ورودی", "Airport Information • خروجی", "آسمان‌جو • ورودی", "آسمان‌جو • خروجی"};
    private WebView web;
    private FidsCards cards;
    private TextView status;
    private Spinner selector;
    private String selected = MainActivity.OFFICIAL;
    private boolean failed, initialized, active;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() { public void run() {
        // Do not reload the official page automatically: a full reload may reset the selected flight category.
        if (active && web != null && (selected.equals(AJ_A) || selected.equals(AJ_D)) && !failed) web.reload();
        if (active && cards != null && cards.isShowing()) cards.read();
        if (active) handler.postDelayed(this, 60000);
    }};
    static boolean isBoard(Uri u) {
        if (u == null) return false;
        for (String url: URLS) if (url.equals(u.toString())) return true;
        return false;
    }
    private boolean isOfficial() { return selected.equals(MainActivity.OFFICIAL) || selected.equals(MainActivity.LEGACY); }
    private boolean allowed(Uri u) {
        if (u == null || !"https".equals(u.getScheme()) || u.getUserInfo()!=null) return false;
        String host = u.getHost();
        return host != null && host.equalsIgnoreCase(Uri.parse(selected).getHost());
    }
    private void browser() {
        String current = web.getUrl();
        Uri u = current == null ? null : Uri.parse(current);
        try { startActivity(new Intent(Intent.ACTION_VIEW, allowed(u) ? u : Uri.parse(selected))); }
        catch (Exception e) { Toast.makeText(this,"مرورگر در دسترس نیست",Toast.LENGTH_SHORT).show(); }
    }
    private void copyDiagnostics() {
        if (web == null || !isOfficial() || web.getUrl() == null || !allowed(Uri.parse(web.getUrl()))) {
            Toast.makeText(this, "ابتدا تابلوی رسمی را باز کنید", Toast.LENGTH_SHORT).show(); return;
        }
        web.evaluateJavascript("(()=>{const labels=['شماره پرواز','زمان برنامه ای','ایرلاین','مبدا','مقصد','وضعیت','پروازهای ورودی داخلی','پروازهای خروجی داخلی','پروازهای ورودی خارجی','پروازهای خروجی خارجی'];const norm=s=>(s||'').replace(/[يى]/g,'ی').replace(/ك/g,'ک').replace(/[\\u200c\\s]+/g,' ').trim();const els=Array.from(document.querySelectorAll('body *')).slice(0,20000);const matches=labels.map(label=>{const hits=els.filter(e=>e.children.length===0&&norm(e.textContent)===norm(label));let e=hits[0];const structure=[];for(let i=0;e&&i<5;i++,e=e.parentElement)structure.push(e.tagName);return {label,count:hits.length,structure}});const paths=[...new Set(performance.getEntriesByType('resource').filter(r=>['fetch','xmlhttprequest'].includes(r.initiatorType)).map(r=>{try{const u=new URL(r.name);return u.origin===location.origin?u.pathname:null}catch{return null}}).filter(Boolean))].slice(0,25);return {host:location.host,path:location.pathname,ready:document.readyState,labels:matches,publicRequestPaths:paths};})()", result -> {
            if (result == null || "null".equals(result)) { Toast.makeText(this, "گزارش آماده نیست", Toast.LENGTH_SHORT).show(); return; }
            ClipboardManager cm = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) { cm.setPrimaryClip(ClipData.newPlainText("FIDS public page diagnostics", result)); Toast.makeText(this, "گزارش کپی شد؛ در گفتگو ارسال کنید", Toast.LENGTH_LONG).show(); }
        });
    }
    private void loadBoard(int i) {
        if(cards!=null)cards.hide();
        selected = URLS[i]; failed=false;
        web.stopLoading(); web.loadUrl(selected);
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(0xff0b1729);
        if (android.os.Build.VERSION.SDK_INT >= 35) root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets b = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()); v.setPadding(b.left,b.top,b.right,b.bottom); return insets;
        });
        LinearLayout bar = new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL); bar.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        Button back = new Button(this); back.setText("بازگشت"); back.setOnClickListener(v -> finish()); bar.addView(back);
        Button refresh = new Button(this); refresh.setText("تازه‌سازی"); refresh.setOnClickListener(v -> { if(failed) web.loadUrl(selected); else web.reload(); }); bar.addView(refresh);
        Button browser = new Button(this); browser.setText("مرورگر"); browser.setOnClickListener(v -> browser()); bar.addView(browser);
        root.addView(bar);
        Button diag = new Button(this); diag.setText("کپی گزارش اتصال FIDS"); diag.setOnClickListener(v -> copyDiagnostics()); root.addView(diag);
        Button custom = new Button(this); custom.setText("نمایش اختصاصی پروازها"); custom.setOnClickListener(v -> { if(cards!=null && isOfficial() && !failed) { if(cards.isShowing())cards.hide(); else cards.show(); } else Toast.makeText(this,"ابتدا تابلوی رسمی FIDS را باز کنید",Toast.LENGTH_SHORT).show(); }); root.addView(custom);
        selector = new Spinner(this); ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, LABELS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); selector.setAdapter(adapter); root.addView(selector);
        status = new TextView(this); status.setTextColor(Color.WHITE); status.setPadding(16,12,16,12); status.setGravity(Gravity.CENTER); root.addView(status);
        web = new WebView(this); WebSettings s = web.getSettings(); s.setJavaScriptEnabled(true); s.setUseWideViewPort(true); s.setLoadWithOverviewMode(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setSupportZoom(true); s.setBuiltInZoomControls(true); s.setDisplayZoomControls(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) { return !allowed(req.getUrl()); }
            @Override public void onPageStarted(WebView view,String url,android.graphics.Bitmap icon) { if(!allowed(Uri.parse(url)))return; if(cards!=null)cards.hide(); failed=false; status.setText("در حال اتصال به منبع انتخاب‌شده…"); }
            @Override public void onReceivedError(WebView view,WebResourceRequest req,WebResourceError error) { if(req.isForMainFrame() && allowed(req.getUrl())) { failed=true; status.setText("اتصال برقرار نشد؛ نشانی قبلی FIDS یا مرورگر را امتحان کنید. کد: "+error.getErrorCode()+""); } }
            @Override public void onReceivedHttpError(WebView view,WebResourceRequest req,WebResourceResponse error) { if(req.isForMainFrame() && allowed(req.getUrl())) { failed=true; status.setText("منبع پاسخ معتبر نداد؛ منبع دیگری را انتخاب کنید."); } }
            @Override public void onReceivedSslError(WebView view,SslErrorHandler h,android.net.http.SslError e) { h.cancel(); if(allowed(Uri.parse(e.getUrl()))) { failed=true; status.setText("خطای امنیتی اتصال؛ منبع دیگری را انتخاب کنید."); } }
            @Override public void onPageFinished(WebView view,String url) { if(!failed && allowed(Uri.parse(url))) status.setText(isOfficial()?"FIDS مشهد • چهار دسته را در خود تابلو انتخاب کنید.":"منبع غیررسمی • پوشش و تازگی داده تضمین نیست؛ در صورت نیاز مرورگر را باز کنید."); }
        });
        FrameLayout frame=new FrameLayout(this);frame.addView(web,new FrameLayout.LayoutParams(-1,-1));cards=new FidsCards(this,web,frame);root.addView(frame,new LinearLayout.LayoutParams(-1,0,1)); setContentView(root);
        Uri requested=getIntent().getData(); int initial=0;
        if(isBoard(requested)) for(int i=0;i<URLS.length;i++) if(URLS[i].equals(requested.toString())) initial=i;
        if(state!=null) initial=Math.max(0,Math.min(URLS.length-1,state.getInt("source",initial)));
        selector.setSelection(initial); loadBoard(initial); initialized=true;
        selector.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(AdapterView<?> parent,android.view.View v,int pos,long id){ if(initialized && !selected.equals(URLS[pos]))loadBoard(pos); }
            @Override public void onNothingSelected(AdapterView<?> parent){}
        });
    }
    @Override public void onBackPressed(){if(cards!=null&&cards.isShowing()){cards.hide();return;}super.onBackPressed();}
    @Override protected void onSaveInstanceState(Bundle out){out.putInt("source",selector.getSelectedItemPosition());super.onSaveInstanceState(out);}
    @Override protected void onResume() { super.onResume(); active=true; handler.removeCallbacks(tick); handler.postDelayed(tick,60000); }
    @Override protected void onPause() { active=false; handler.removeCallbacks(tick); super.onPause(); }
    @Override protected void onDestroy() { active=false; handler.removeCallbacks(tick); if(web!=null){web.stopLoading();web.destroy();web=null;} super.onDestroy(); }
}
