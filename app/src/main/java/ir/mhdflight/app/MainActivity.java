package ir.mhdflight.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    static final String OFFICIAL="https://fids.airport.ir/102/%D8%A7%D8%B7%D9%84%D8%A7%D8%B9%D8%A7%D8%AA-%D9%BE%D8%B1%D9%88%D8%A7%D8%B2-%D9%81%D8%B1%D9%88%D8%AF%DA%AF%D8%A7%D9%87-%D9%85%D8%B4%D9%87%D8%AF";
    private static final String[] LABELS={"ورودی داخلی","خروجی داخلی","ورودی خارجی","خروجی خارجی"};
    private static final int BG=0xff081522,CARD=0xff142b40,INK=0xfff0f7ff,MUTED=0xffa7bdd1,CYAN=0xff64e2e8,GOLD=0xffffcf80;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private WebView web;
    private TextView status,clock,count;
    private EditText search;
    private Button airlineButton;
    private String airlineFilter=AirlineFilter.ALL,airlineLabel="همه ایرلاین‌ها";
    private final Button[] tabs=new Button[4];
    private FlightAdapter adapter;
    private JSONArray rows=new JSONArray();
    private int category=0,generation=0;
    private boolean ready=false,active=false,destroyed=false,loading=false;
    private String script,lastError="";
    private final Runnable periodic=new Runnable(){public void run(){if(!active||destroyed)return;if(!loading)reload();handler.postDelayed(this,60000);}};
    private final Runnable clockTick=new Runnable(){public void run(){if(!active||destroyed)return;clock.setText("ساعت ایران  "+time("HH:mm"));handler.postDelayed(this,1000);}};
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private String time(String format){SimpleDateFormat fmt=new SimpleDateFormat(format,Locale.US);fmt.setTimeZone(TimeZone.getTimeZone("Asia/Tehran"));return fmt.format(new Date());}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(3),0,dp(3));return t;}
    private GradientDrawable shape(int color,int border){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(12));d.setStroke(dp(1),border);return d;}
    private Button button(String label){Button b=new Button(this);b.setText(label);b.setTextColor(INK);b.setTextSize(14);b.setAllCaps(false);b.setBackground(shape(CARD,0xff29465b));b.setPadding(dp(6),dp(9),dp(6),dp(9));return b;}
    private boolean allowed(Uri u){if(u==null||!"https".equals(u.getScheme())||!"fids.airport.ir".equalsIgnoreCase(u.getHost())||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443))return false;String p=u.getPath();return (p!=null&&(p.startsWith("/102/")||p.equals("/102")))||"102".equals(u.getQueryParameter("public_airport_id"));}
    private boolean validPage(){return web!=null&&web.getUrl()!=null&&allowed(Uri.parse(web.getUrl()));}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);if(state!=null){category=Math.max(0,Math.min(3,state.getInt("category",0)));airlineFilter=state.getString("airlineFilter",AirlineFilter.ALL);airlineLabel=state.getString("airlineLabel","همه ایرلاین‌ها");}
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        FrameLayout root=new FrameLayout(this);root.setBackgroundColor(BG);
        if(android.os.Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);return i;});
        // Keep a full-size, noninteractive browser behind an opaque native interface.
        web=new WebView(this);web.setFocusable(false);web.setFocusableInTouchMode(false);web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);web.setOnTouchListener((v,e)->true);
        WebSettings ws=web.getSettings();ws.setJavaScriptEnabled(true);ws.setDomStorageEnabled(true);ws.setUseWideViewPort(true);ws.setLoadWithOverviewMode(true);ws.setAllowFileAccess(false);ws.setAllowContentAccess(false);ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);ws.setJavaScriptCanOpenWindowsAutomatically(false);ws.setSupportMultipleWindows(false);
        root.addView(web,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);panel.setBackgroundColor(BG);panel.setClickable(true);panel.setPadding(dp(12),dp(10),dp(12),dp(8));root.addView(panel,new FrameLayout.LayoutParams(-1,-1));
        panel.addView(text("MHD FLIGHT",26,CYAN,true));panel.addView(text("فرودگاه بین‌المللی مشهد",16,INK,true));clock=text("",13,MUTED,false);panel.addView(clock);
        for(int i=0;i<2;i++){LinearLayout line=new LinearLayout(this);for(int j=0;j<2;j++){final int k=i*2+j;Button b=button((k%2==0?"↘ ":"↗ ")+LABELS[k]);tabs[k]=b;b.setOnClickListener(v->select(k));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(52),1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));line.addView(b,lp);}panel.addView(line);}
        LinearLayout tools=new LinearLayout(this);Button refresh=button("تازه‌سازی");refresh.setOnClickListener(v->reload());tools.addView(refresh,new LinearLayout.LayoutParams(0,-2,1));airlineButton=button(airlineLabel+" ▾");airlineButton.setOnClickListener(v->chooseAirline());tools.addView(airlineButton,new LinearLayout.LayoutParams(0,-2,2));panel.addView(tools);
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(INK);search.setHintTextColor(MUTED);search.setHint("جستجوی شماره، شهر یا ایرلاین");panel.addView(search);
        status=text("در حال اتصال به FIDS…",13,GOLD,false);panel.addView(status);
        count=text("",14,CYAN,true);panel.addView(count);
        ListView list=new ListView(this);list.setDivider(null);list.setCacheColorHint(Color.TRANSPARENT);adapter=new FlightAdapter();list.setAdapter(adapter);panel.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        Button diag=button("کپی گزارش اتصال");diag.setTextSize(12);diag.setOnClickListener(v->diagnostic());panel.addView(diag);
        panel.addView(text("منبع: FIDS • صرفاً اطلاعات مسافری • نسخه آزمایشی ۰٫۷",11,MUTED,false));
        setContentView(root);search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){render();}public void afterTextChanged(Editable e){}});
        try(InputStream in=getAssets().open("fids-category.js");ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);script=new String(out.toByteArray(),StandardCharsets.UTF_8);}catch(IOException e){script=null;}
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return r.isForMainFrame()&&!allowed(r.getUrl());}
            @Override public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon){if(!allowed(Uri.parse(url)))return;ready=false;loading=true;rows=new JSONArray();render();status.setText("در حال دریافت اطلاعات "+LABELS[category]+"…");int token=++generation;handler.postDelayed(()->{if(token==generation&&loading)fail("پاسخ سامانه در زمان مقرر دریافت نشد.");},30000);}
            @Override public void onPageFinished(WebView v,String url){if(destroyed||!allowed(Uri.parse(url))||!loading)return;ready=true;int token=generation;handler.postDelayed(()->choose(token,0),700);}
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame()&&allowed(r.getUrl()))fail("خطای اتصال FIDS: "+e.getErrorCode());}
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){if(r.isForMainFrame()&&allowed(r.getUrl()))fail("خطای پاسخ FIDS: "+e.getStatusCode());}
            @Override public void onReceivedSslError(WebView v,SslErrorHandler h,android.net.http.SslError e){h.cancel();if(allowed(Uri.parse(e.getUrl())))fail("خطای امنیتی اتصال FIDS.");}
        });
        updateTabs();reload();
    }
    private void chooseAirline(){
        LinkedHashMap<String,String> options=new LinkedHashMap<>();
        options.put(AirlineFilter.ALL,"همه ایرلاین‌ها");
        options.put(AirlineFilter.IRAN,"همه ایرلاین‌های ایرانی");
        TreeMap<String,String> present=new TreeMap<>();
        for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r==null)continue;String name=r.optString("airline");present.put(AirlineFilter.key(name),AirlineFilter.label(name));}
        ArrayList<Map.Entry<String,String>> sorted=new ArrayList<>(present.entrySet());
        java.text.Collator collator=java.text.Collator.getInstance(new Locale("fa","IR"));
        sorted.sort((a,b)->collator.compare(a.getValue(),b.getValue()));
        for(Map.Entry<String,String> e:sorted)options.put(e.getKey(),e.getValue());
        if(!options.containsKey(airlineFilter))options.put(airlineFilter,airlineLabel);
        String[] keys=options.keySet().toArray(new String[0]),labels=options.values().toArray(new String[0]);
        int selected=Arrays.asList(keys).indexOf(airlineFilter);
        new android.app.AlertDialog.Builder(this).setTitle("فیلتر ایرلاین")
            .setSingleChoiceItems(labels,selected,(dialog,which)->{airlineFilter=keys[which];airlineLabel=labels[which];airlineButton.setText(airlineLabel+" ▾");render();dialog.dismiss();})
            .setNegativeButton("بستن",null).show();
    }
    private void updateTabs(){for(int i=0;i<4;i++){tabs[i].setBackground(shape(i==category?0xff205565:CARD,i==category?CYAN:0xff29465b));tabs[i].setTextColor(i==category?CYAN:INK);tabs[i].setSelected(i==category);}}
    private void select(int k){category=k;updateTabs();if(!ready||!validPage()){reload();return;}int token=++generation;loading=true;rows=new JSONArray();render();status.setText("در حال انتخاب "+LABELS[k]+"…");choose(token,0);}
    private void reload(){if(destroyed)return;generation++;ready=false;loading=true;rows=new JSONArray();render();status.setText("در حال دریافت اطلاعات "+LABELS[category]+"…");if(script==null){fail("فایل خواندن داده در دسترس نیست.");return;}web.stopLoading();web.loadUrl(OFFICIAL);int token=generation;handler.postDelayed(()->{if(token==generation&&loading)fail("زمان اتصال به FIDS به پایان رسید.");},30000);}
    private void fail(String reason){generation++;loading=false;ready=validPage();rows=new JSONArray();lastError=reason;status.setText(reason+" • نبود داده به معنی نبود پرواز نیست.");render();}
    private boolean current(int token){return !destroyed&&token==generation&&validPage()&&loading;}
    private void call(String mode,int token,java.util.function.Consumer<JSONObject> result){
        if(!current(token))return;web.evaluateJavascript("("+script+")("+category+","+JSONObject.quote(mode)+")",raw->{if(!current(token))return;try{result.accept(new JSONObject(raw));}catch(Exception e){result.accept(new JSONObject());}});
    }
    private void choose(int token,int attempt){
        if(!current(token))return;
        call("select",token,data->{if(data.optBoolean("ok"))handler.postDelayed(()->read(token,0),1000);else if(attempt<5)handler.postDelayed(()->choose(token,attempt+1),1000);else fail(data.optString("reason","کنترل دسته پیدا نشد."));});
    }
    private void read(int token,int attempt){
        if(!current(token))return;
        call("read",token,data->{JSONArray found=data.optJSONArray("rows");if(data.optBoolean("ok")&&data.optInt("category",-1)==category&&found!=null){rows=found;loading=false;lastError="";status.setText("دریافت از FIDS: "+time("HH:mm:ss")+" • زمان به‌روزرسانی منبع نامشخص");render();}else if(attempt<8)handler.postDelayed(()->read(token,attempt+1),900);else fail(data.optString("reason","جدول قابل خواندن نیست."));});
    }
    private void diagnostic(){
        if(!validPage()||script==null){Toast.makeText(this,"اتصال هنوز برقرار نشده است.",Toast.LENGTH_SHORT).show();return;}
        web.evaluateJavascript("("+script+")("+category+",\"diagnostic\")",raw->{if(destroyed||!validPage())return;try{JSONObject d=new JSONObject(raw);d.put("selected",LABELS[category]);d.put("lastError",lastError);ClipboardManager cm=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);if(cm!=null){cm.setPrimaryClip(ClipData.newPlainText("FIDS diagnostics",d.toString()));Toast.makeText(this,"گزارش کپی شد.",Toast.LENGTH_SHORT).show();}}catch(Exception e){Toast.makeText(this,"گزارش آماده نیست.",Toast.LENGTH_SHORT).show();}});
    }
    private static String norm(String s){String a=s.toLowerCase(Locale.ROOT).replace('ي','ی').replace('ى','ی').replace('ك','ک').replace("\u200c","");for(int i=0;i<10;i++)a=a.replace((char)('۰'+i),(char)('0'+i)).replace((char)('٠'+i),(char)('0'+i));return a.trim();}
    private void render(){if(adapter==null)return;adapter.items.clear();String q=norm(search.getText().toString());for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r==null)continue;String airline=norm(r.optString("airline")),number=norm(r.optString("number"));if(!AirlineFilter.matches(airlineFilter,r.optString("airline")))continue;if(!q.isEmpty()&&!norm(r.optString("origin")+" "+r.optString("destination")+" "+airline+" "+number+" "+r.optString("status")).contains(q))continue;adapter.items.add(r);}adapter.notifyDataSetChanged();count.setText(LABELS[category]+" • "+(loading||rows.length()==0?"—":adapter.items.size()+" ردیف قابل نمایش"));}
    private class FlightAdapter extends BaseAdapter{
        final ArrayList<JSONObject> items=new ArrayList<>();
        public int getCount(){return items.size();}public Object getItem(int i){return items.get(i);}public long getItemId(int i){return i;}
        public View getView(int i,View convert,ViewGroup parent){JSONObject r=items.get(i);LinearLayout outer=new LinearLayout(MainActivity.this);outer.setPadding(0,dp(3),0,dp(5));LinearLayout card=new LinearLayout(MainActivity.this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(10),dp(14),dp(10));card.setBackground(shape(CARD,0xff29465b));outer.addView(card,new LinearLayout.LayoutParams(-1,-2));card.addView(text(r.optString("origin",r.optString("destination")),21,INK,true));card.addView(text(r.optString("airline")+" • "+r.optString("number"),15,MUTED,true));card.addView(text("زمان برنامه‌ای: "+r.optString("scheduled","—"),17,CYAN,true));card.addView(text("وضعیت: "+r.optString("status","—"),15,GOLD,false));if(!r.optString("actual").isEmpty())card.addView(text("زمان واقعی: "+r.optString("actual"),14,INK,false));if(!r.optString("estimated").isEmpty())card.addView(text("زمان تخمینی: "+r.optString("estimated"),14,INK,false));return outer;}
    }
    @Override protected void onSaveInstanceState(Bundle out){out.putInt("category",category);out.putString("airlineFilter",airlineFilter);out.putString("airlineLabel",airlineLabel);super.onSaveInstanceState(out);}
    @Override protected void onResume(){super.onResume();active=true;handler.removeCallbacks(periodic);handler.postDelayed(periodic,60000);handler.removeCallbacks(clockTick);handler.post(clockTick);}
    @Override protected void onPause(){active=false;handler.removeCallbacks(periodic);handler.removeCallbacks(clockTick);super.onPause();}
    @Override protected void onDestroy(){destroyed=true;generation++;handler.removeCallbacksAndMessages(null);if(web!=null){web.stopLoading();web.destroy();web=null;}super.onDestroy();}
}
