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
    private static final int BG=0xfff2f2f7,CARD=0xffffffff,INK=0xff1c1c1e,MUTED=0xff636366,CYAN=0xff0071e3,GOLD=0xff9a5a00,LINE=0xffe5e5ea;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private WebView web;
    private TextView status,clock,count;
    private EditText search;
    private Button airlineButton;
    private String airlineFilter=AirlineFilter.ALL,airlineLabel="همه ایرلاین‌ها";
    private final Button[] tabs=new Button[4];
    private FlightAdapter adapter;
    private ListView flightList;
    private JSONArray rows=new JSONArray();
    private int category=0,generation=0;
    private boolean ready=false,active=false,destroyed=false,loading=false;
    private String script,lastError="";
    private final Runnable periodic=new Runnable(){public void run(){if(!active||destroyed)return;if(!loading)reload();handler.postDelayed(this,60000);}};
    private final Runnable clockTick=new Runnable(){public void run(){if(!active||destroyed)return;clock.setText(time("HH:mm"));handler.postDelayed(this,1000);}};
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private String time(String format){SimpleDateFormat fmt=new SimpleDateFormat(format,Locale.US);fmt.setTimeZone(TimeZone.getTimeZone("Asia/Tehran"));return fmt.format(new Date());}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));t.setPadding(0,dp(2),0,dp(2));return t;}
    private GradientDrawable shape(int color,int border){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(17));if(border!=0)d.setStroke(dp(1),border);return d;}
    private android.graphics.drawable.RippleDrawable ripple(int color,int border){return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x190071e3),shape(color,border),shape(0xffffffff,0));}
    private Button button(String label){Button b=new Button(this);b.setText(label);b.setTextColor(CYAN);b.setTextSize(14);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setAllCaps(false);b.setMinHeight(0);b.setMinimumHeight(0);b.setMinWidth(0);b.setMinimumWidth(0);b.setStateListAnimator(null);b.setBackground(ripple(CARD,LINE));b.setPadding(dp(8),dp(8),dp(8),dp(8));return b;}
    private LinearLayout.LayoutParams spaced(int width,int height,int bottom){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(width,height);p.bottomMargin=dp(bottom);return p;}
    private boolean allowed(Uri u){if(u==null||!"https".equals(u.getScheme())||!"fids.airport.ir".equalsIgnoreCase(u.getHost())||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443))return false;String p=u.getPath();return (p!=null&&(p.startsWith("/102/")||p.equals("/102")))||"102".equals(u.getQueryParameter("public_airport_id"));}
    private boolean validPage(){return web!=null&&web.getUrl()!=null&&allowed(Uri.parse(web.getUrl()));}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);if(state!=null){category=Math.max(0,Math.min(3,state.getInt("category",0)));airlineFilter=state.getString("airlineFilter",AirlineFilter.ALL);airlineLabel=state.getString("airlineLabel","همه ایرلاین‌ها");}
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(android.os.Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
        if(android.os.Build.VERSION.SDK_INT>=29){getWindow().setStatusBarContrastEnforced(false);getWindow().setNavigationBarContrastEnforced(false);}
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        FrameLayout root=new FrameLayout(this);root.setBackgroundColor(BG);
        if(android.os.Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);return i;});
        // Keep a full-size, noninteractive browser behind an opaque native interface.
        web=new WebView(this);web.setFocusable(false);web.setFocusableInTouchMode(false);web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);web.setOnTouchListener((v,e)->true);
        WebSettings ws=web.getSettings();ws.setJavaScriptEnabled(true);ws.setDomStorageEnabled(true);ws.setUseWideViewPort(true);ws.setLoadWithOverviewMode(true);ws.setAllowFileAccess(false);ws.setAllowContentAccess(false);ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);ws.setJavaScriptCanOpenWindowsAutomatically(false);ws.setSupportMultipleWindows(false);
        root.addView(web,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);panel.setBackgroundColor(BG);panel.setClickable(true);panel.setPadding(dp(16),dp(8),dp(16),dp(5));root.addView(panel,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout titles=new LinearLayout(this);titles.setOrientation(LinearLayout.VERTICAL);
        TextView title=text("MHD Flight",30,INK,true);title.setTextDirection(View.TEXT_DIRECTION_LTR);title.setGravity(Gravity.RIGHT);titles.addView(title);
        titles.addView(text("فرودگاه بین‌المللی مشهد",13,MUTED,false));header.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout timeBox=new LinearLayout(this);timeBox.setOrientation(LinearLayout.VERTICAL);timeBox.setGravity(Gravity.CENTER);timeBox.setBackground(shape(CARD,LINE));timeBox.setPadding(dp(13),dp(5),dp(13),dp(5));
        clock=text(time("HH:mm"),24,INK,true);clock.setTextDirection(View.TEXT_DIRECTION_LTR);timeBox.addView(clock);timeBox.addView(text("ساعت ایران",11,MUTED,false));header.addView(timeBox);panel.addView(header,spaced(-1,-2,12));
        LinearLayout segments=new LinearLayout(this);segments.setOrientation(LinearLayout.VERTICAL);segments.setBackground(shape(0xffe5e5ea,0));segments.setPadding(dp(3),dp(3),dp(3),dp(3));
        for(int i=0;i<2;i++){LinearLayout line=new LinearLayout(this);for(int j=0;j<2;j++){final int k=i*2+j;Button b=button((k%2==0?"↘ ":"↗ ")+LABELS[k]);tabs[k]=b;b.setOnClickListener(v->select(k));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(43),1);lp.setMargins(dp(2),dp(2),dp(2),dp(2));line.addView(b,lp);}segments.addView(line);}panel.addView(segments,spaced(-1,-2,10));
        LinearLayout tools=new LinearLayout(this);Button refresh=button("↻  تازه‌سازی");refresh.setOnClickListener(v->reload());LinearLayout.LayoutParams refreshParams=new LinearLayout.LayoutParams(0,dp(43),1);refreshParams.setMarginEnd(dp(8));tools.addView(refresh,refreshParams);
        airlineButton=button(airlineLabel+" ▾");airlineButton.setOnClickListener(v->chooseAirline());airlineButton.setSingleLine(true);airlineButton.setEllipsize(android.text.TextUtils.TruncateAt.END);tools.addView(airlineButton,new LinearLayout.LayoutParams(0,dp(43),2));panel.addView(tools,spaced(-1,-2,8));
        search=new EditText(this);search.setSingleLine(true);search.setTextSize(14);search.setTextColor(INK);search.setHintTextColor(MUTED);search.setHint("⌕  جستجوی شماره، شهر یا ایرلاین");search.setBackground(shape(0xffe5e5ea,0));search.setPadding(dp(13),dp(8),dp(13),dp(8));search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);panel.addView(search,spaced(-1,dp(43),7));
        status=text("در حال اتصال به FIDS…",12,MUTED,false);panel.addView(status);
        count=text("",16,INK,true);panel.addView(count,spaced(-1,-2,3));
        flightList=new ListView(this);flightList.setDivider(null);flightList.setCacheColorHint(Color.TRANSPARENT);flightList.setClipToPadding(false);flightList.setPadding(dp(1),dp(2),dp(1),dp(5));flightList.setSelector(android.R.color.transparent);adapter=new FlightAdapter();flightList.setAdapter(adapter);panel.addView(flightList,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout footer=new LinearLayout(this);footer.setGravity(Gravity.CENTER_VERTICAL);TextView source=text("FIDS  •  نسخه ۱٫۰",11,MUTED,false);footer.addView(source,new LinearLayout.LayoutParams(0,-2,1));Button diag=button("گزارش اتصال");diag.setTextSize(12);diag.setBackground(ripple(BG,0));diag.setOnClickListener(v->diagnostic());footer.addView(diag,new LinearLayout.LayoutParams(-2,dp(36)));panel.addView(footer);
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
        new android.app.AlertDialog.Builder(this,R.style.AirlineDialog).setTitle("فیلتر ایرلاین")
            .setSingleChoiceItems(labels,selected,(dialog,which)->{airlineFilter=keys[which];airlineLabel=labels[which];airlineButton.setText(airlineLabel+" ▾");render();dialog.dismiss();})
            .setNegativeButton("بستن",null).show();
    }
    private void updateTabs(){for(int i=0;i<4;i++){boolean selected=i==category;tabs[i].setBackground(ripple(selected?CYAN:0xffe5e5ea,0));tabs[i].setTextColor(selected?CARD:INK);tabs[i].setElevation(selected?dp(2):0);tabs[i].setSelected(selected);}}
    private void select(int k){category=k;updateTabs();flightList.animate().cancel();flightList.setAlpha(0.65f);flightList.animate().alpha(1f).setDuration(180).start();if(!ready||!validPage()){reload();return;}int token=++generation;loading=true;rows=new JSONArray();render();status.setText("در حال انتخاب "+LABELS[k]+"…");handler.postDelayed(()->{if(token==generation&&loading)fail("زمان خواندن جدول FIDS به پایان رسید.");},30000);choose(token,0);}
    private void reload(){if(destroyed)return;generation++;ready=false;loading=true;rows=new JSONArray();render();status.setText("در حال دریافت اطلاعات "+LABELS[category]+"…");if(script==null){fail("فایل خواندن داده در دسترس نیست.");return;}web.stopLoading();web.loadUrl(OFFICIAL);int token=generation;handler.postDelayed(()->{if(token==generation&&loading)fail("زمان اتصال به FIDS به پایان رسید.");},30000);}
    private void fail(String reason){generation++;loading=false;ready=validPage();rows=new JSONArray();lastError=reason;status.setText(reason+" • نبود داده به معنی نبود پرواز نیست.");render();}
    private boolean current(int token){return !destroyed&&token==generation&&validPage()&&loading;}
    private void call(String mode,int token,java.util.function.Consumer<JSONObject> result){
        if(!current(token))return;web.evaluateJavascript("("+script+")("+category+","+JSONObject.quote(mode)+")",raw->{if(!current(token))return;JSONObject parsed;try{parsed=new JSONObject(raw);}catch(Exception e){parsed=new JSONObject();try{parsed.put("reason","پاسخ خواندن جدول معتبر نبود.");}catch(JSONException ignored){}}result.accept(parsed);});
    }
    private void choose(int token,int attempt){
        if(!current(token))return;
        call("select",token,data->{if(data.optBoolean("ok"))handler.postDelayed(()->read(token,0),1000);else if(attempt<5)handler.postDelayed(()->choose(token,attempt+1),1000);else fail(data.optString("reason","کنترل دسته پیدا نشد."));});
    }
    private void read(int token,int attempt){
        if(!current(token))return;
        call("read",token,data->{JSONArray found=data.optJSONArray("rows");if(data.optBoolean("ok")&&data.optInt("category",-1)==category&&found!=null){rows=found;loading=false;lastError="";status.setText("دریافت از FIDS: "+time("HH:mm:ss")+" • زمان به‌روزرسانی منبع نامشخص");render();}else if(attempt<8){lastError=data.optString("reason","جدول قابل خواندن نیست.");handler.postDelayed(()->read(token,attempt+1),900);}else fail(data.optString("reason","جدول قابل خواندن نیست."));});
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
        public View getView(int i,View convert,ViewGroup parent){
            JSONObject r=items.get(i);
            LinearLayout outer=new LinearLayout(MainActivity.this);outer.setPadding(dp(2),dp(3),dp(2),dp(7));outer.setClipChildren(false);outer.setClipToPadding(false);
            LinearLayout card=new LinearLayout(MainActivity.this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(15),dp(12),dp(15),dp(12));card.setBackground(shape(CARD,LINE));card.setElevation(dp(2));outer.addView(card,new LinearLayout.LayoutParams(-1,-2));
            LinearLayout top=new LinearLayout(MainActivity.this);top.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout place=new LinearLayout(MainActivity.this);place.setOrientation(LinearLayout.VERTICAL);
            place.addView(text(category%2==0?"مبدأ":"مقصد",11,MUTED,false));
            place.addView(text(r.optString("origin",r.optString("destination")),22,INK,true));top.addView(place,new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout times=new LinearLayout(MainActivity.this);times.setOrientation(LinearLayout.VERTICAL);times.setGravity(Gravity.CENTER);
            times.addView(text("زمان برنامه‌ای",11,MUTED,false));TextView scheduled=text(r.optString("scheduled","—"),17,CYAN,true);scheduled.setGravity(Gravity.CENTER);times.addView(scheduled);top.addView(times,new LinearLayout.LayoutParams(-2,-2));card.addView(top);
            TextView airline=text(r.optString("airline")+"  •  "+r.optString("number"),14,MUTED,false);card.addView(airline,spaced(-1,-2,7));
            View divider=new View(MainActivity.this);divider.setBackgroundColor(LINE);card.addView(divider,spaced(-1,dp(1),7));
            String state=r.optString("status","—"),s=norm(state);
            int tint=0xfff2f2f7,fg=MUTED;
            if(s.contains("لغو")||s.contains("cancel")){tint=0xffffe8e7;fg=0xffb42318;}
            else if(s.contains("تاخیر")||s.contains("تأخیر")||s.contains("delay")){tint=0xfffff0d7;fg=GOLD;}
            else if(s.contains("طبق برنامه")||s.contains("نشست")||s.contains("انجام")||s.contains("پرواز کرد")||s.contains("پروازکرد")){tint=0xffe6f5eb;fg=0xff16743b;}
            TextView badge=text(state,13,fg,true);badge.setBackground(shape(tint,0));badge.setPadding(dp(11),dp(5),dp(11),dp(5));card.addView(badge,new LinearLayout.LayoutParams(-2,-2));
            if(!r.optString("actual").isEmpty())card.addView(text("زمان واقعی: "+r.optString("actual"),13,INK,false));
            if(!r.optString("estimated").isEmpty())card.addView(text("زمان تخمینی: "+r.optString("estimated"),13,INK,false));
            String details="";
            for(String[] pair:new String[][]{{"aircraft","هواپیما"},{"registration","رجیستر"},{ "counter","کانتر"},{"belt","نقاله"}}){String val=r.optString(pair[0]);if(!val.isEmpty()){if(!details.isEmpty())details+="  •  ";details+=pair[1]+": "+val;}}
            if(!details.isEmpty())card.addView(text(details,12,MUTED,false));
            return outer;
        }
    }
    @Override protected void onSaveInstanceState(Bundle out){out.putInt("category",category);out.putString("airlineFilter",airlineFilter);out.putString("airlineLabel",airlineLabel);super.onSaveInstanceState(out);}
    @Override protected void onResume(){super.onResume();active=true;handler.removeCallbacks(periodic);handler.postDelayed(periodic,60000);handler.removeCallbacks(clockTick);handler.post(clockTick);}
    @Override protected void onPause(){active=false;handler.removeCallbacks(periodic);handler.removeCallbacks(clockTick);super.onPause();}
    @Override protected void onDestroy(){destroyed=true;generation++;handler.removeCallbacksAndMessages(null);if(web!=null){web.stopLoading();web.destroy();web=null;}super.onDestroy();}
}
