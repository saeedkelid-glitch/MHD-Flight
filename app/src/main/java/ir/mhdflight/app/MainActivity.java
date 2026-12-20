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
    private int BG,CARD,INK,MUTED,CYAN,GOLD,LINE,CONTROL,SELECTED;
    private boolean dark;
    private FrameLayout root;
    private LinearLayout panel,timeBox,segments;
    private TextView title,clockLabel,source,creatorLabel;
    private ImageView telegramIcon;
    private static final String CREATOR_URL="https://t.me/sss8913";
    private Button themeButton,refreshButton,diagButton;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private WebView web;
    private TextView status,clock,count;
    private EditText search;
    private Button airlineButton,airportButton;
    private String airportId="102",airportName="مشهد";
    private final LinkedHashMap<String,String> airports=new LinkedHashMap<>();
    private WebView directoryWeb;
    private boolean directoryLoading=false;
    private android.app.AlertDialog airportDialog;
    private ArrayAdapter<String> airportAdapter;
    private EditText airportSearch;
    private TextView airportMessage;
    private final ArrayList<String> airportKeys=new ArrayList<>();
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
    private final Runnable telegramBlink=new Runnable(){public void run(){
        if(!active||destroyed||telegramIcon==null)return;
        telegramIcon.animate().cancel();telegramIcon.setAlpha(1f);
        telegramIcon.animate().alpha(0.15f).setDuration(180).withEndAction(()->{
            if(active&&!destroyed)telegramIcon.animate().alpha(1f).setDuration(220).start();
        }).start();
        handler.postDelayed(this,2000);
    }};
    private void openCreator(){
        try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,Uri.parse(CREATOR_URL)));}
        catch(android.content.ActivityNotFoundException e){Toast.makeText(this,"برنامه‌ای برای باز کردن لینک تلگرام پیدا نشد.",Toast.LENGTH_SHORT).show();}
    }
    private LinearLayout.LayoutParams headerBox(boolean last){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(62),1f);
        if(!last)p.setMarginEnd(dp(6));return p;
    }
    private String themeLabel(){return dark?"☀\nحالت روشن":"☾\nحالت تیره";}
    private void palette(){
        BG=dark?0xff111113:0xfff2f2f7;CARD=dark?0xff242428:0xffffffff;
        INK=dark?0xfff5f5f7:0xff1c1c1e;MUTED=dark?0xffb5b5bf:0xff636366;
        CYAN=dark?0xff72b6ff:0xff0071e3;GOLD=dark?0xffffc46b:0xff9a5a00;
        LINE=dark?0xff404048:0xffe5e5ea;CONTROL=dark?0xff303036:0xffe5e5ea;
        SELECTED=0xff0071e3;
    }
    private int dialogStyle(){return dark?R.style.AirlineDialogDark:R.style.AirlineDialog;}
    private void systemBars(){
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(android.os.Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
        if(android.os.Build.VERSION.SDK_INT>=29){getWindow().setStatusBarContrastEnforced(false);getWindow().setNavigationBarContrastEnforced(false);}
    }
    private void recolorButton(Button b){b.setTextColor(CYAN);b.setBackground(ripple(CARD,LINE));}
    private void applyTheme(){
        palette();systemBars();
        root.setBackgroundColor(BG);panel.setBackgroundColor(BG);
        title.setTextColor(INK);creatorLabel.setTextColor(CYAN);clock.setTextColor(INK);clockLabel.setTextColor(MUTED);
        timeBox.setBackground(shape(CARD,LINE));segments.setBackground(shape(CONTROL,0));
        recolorButton(airportButton);recolorButton(airlineButton);recolorButton(refreshButton);recolorButton(themeButton);
        themeButton.setText(themeLabel());themeButton.setContentDescription(dark?"حالت روشن":"حالت تیره");
        search.setTextColor(INK);search.setHintTextColor(MUTED);search.setBackground(shape(CONTROL,0));
        status.setTextColor(MUTED);count.setTextColor(INK);source.setTextColor(MUTED);
        diagButton.setTextColor(CYAN);diagButton.setBackground(ripple(BG,0));
        updateTabs();
        // Keep the loaded rows, category, filters, search and scroll position.
        int pos=flightList.getFirstVisiblePosition();View first=flightList.getChildAt(0);int offset=first==null?0:first.getTop();
        adapter.notifyDataSetChanged();flightList.setSelectionFromTop(pos,offset);
    }
    private void toggleTheme(){dark=!dark;getPreferences(0).edit().putBoolean("darkTheme",dark).apply();applyTheme();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private String time(String format){SimpleDateFormat fmt=new SimpleDateFormat(format,Locale.US);fmt.setTimeZone(TimeZone.getTimeZone("Asia/Tehran"));return fmt.format(new Date());}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));t.setPadding(0,dp(2),0,dp(2));return t;}
    private GradientDrawable shape(int color,int border){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(17));if(border!=0)d.setStroke(dp(1),border);return d;}
    private android.graphics.drawable.RippleDrawable ripple(int color,int border){return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x190071e3),shape(color,border),shape(0xffffffff,0));}
    private Button button(String label){Button b=new Button(this);b.setText(label);b.setTextColor(CYAN);b.setTextSize(14);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setAllCaps(false);b.setMinHeight(0);b.setMinimumHeight(0);b.setMinWidth(0);b.setMinimumWidth(0);b.setStateListAnimator(null);b.setBackground(ripple(CARD,LINE));b.setPadding(dp(8),dp(8),dp(8),dp(8));return b;}
    private LinearLayout.LayoutParams spaced(int width,int height,int bottom){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(width,height);p.bottomMargin=dp(bottom);return p;}
    private static boolean officialHost(Uri u){if(u==null||!"https".equals(u.getScheme())||!"fids.airport.ir".equalsIgnoreCase(u.getHost())||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443))return false;return true;}
    private static String idFrom(Uri u){if(!officialHost(u))return "";String p=u.getPath();java.util.regex.Matcher m=java.util.regex.Pattern.compile("^/([1-9][0-9]{0,7})(?:/|$)").matcher(p==null?"":p);if(m.find())return m.group(1);String q=u.getQueryParameter("public_airport_id");return q!=null&&q.matches("[1-9][0-9]{0,7}")?q:"";}
    private boolean allowed(Uri u){return airportId.equals(idFrom(u));}
    private boolean validPage(){return web!=null&&web.getUrl()!=null&&allowed(Uri.parse(web.getUrl()));}
    @Override public void onCreate(Bundle state){
        dark=getPreferences(0).getBoolean("darkTheme",false);setTheme(dark?R.style.AppThemeDark:R.style.AppTheme);palette();super.onCreate(state);airports.put("102","مشهد");try{JSONObject saved=new JSONObject(getPreferences(0).getString("airports","{}"));Iterator<String> it=saved.keys();while(it.hasNext()){String id=it.next();if(id.matches("[1-9][0-9]{0,7}")&&!id.equals("102"))airports.put(id,saved.getString(id));}}catch(Exception ignored){}if(state!=null){airportId=state.getString("airportId","102");if(!airports.containsKey(airportId))airportId="102";airportName=airports.get(airportId);category=Math.max(0,Math.min(3,state.getInt("category",0)));airlineFilter=state.getString("airlineFilter",AirlineFilter.ALL);airlineLabel=state.getString("airlineLabel","همه ایرلاین‌ها");}
        systemBars();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        root=new FrameLayout(this);root.setBackgroundColor(BG);
        if(android.os.Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);return i;});
        // Keep a full-size, noninteractive browser behind an opaque native interface.
        web=new WebView(this);web.setFocusable(false);web.setFocusableInTouchMode(false);web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);web.setOnTouchListener((v,e)->true);
        WebSettings ws=web.getSettings();ws.setJavaScriptEnabled(true);ws.setDomStorageEnabled(true);ws.setUseWideViewPort(true);ws.setLoadWithOverviewMode(true);ws.setAllowFileAccess(false);ws.setAllowContentAccess(false);ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);ws.setJavaScriptCanOpenWindowsAutomatically(false);ws.setSupportMultipleWindows(false);
        root.addView(web,new FrameLayout.LayoutParams(-1,-1));
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);panel.setBackgroundColor(BG);panel.setClickable(true);panel.setPadding(dp(16),dp(8),dp(16),dp(5));root.addView(panel,new FrameLayout.LayoutParams(-1,-1));
        // Keep the credit on the physical left, regardless of the RTL panel.
        LinearLayout heading=new LinearLayout(this);heading.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);heading.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout credit=new LinearLayout(this);credit.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);credit.setGravity(Gravity.CENTER_VERTICAL);credit.setPadding(0,dp(5),dp(4),dp(5));
        creatorLabel=text("Creator : saeed kelidari",12,CYAN,true);creatorLabel.setTextDirection(View.TEXT_DIRECTION_LTR);creatorLabel.setSingleLine(true);creatorLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        credit.addView(creatorLabel,new LinearLayout.LayoutParams(-2,-2));
        telegramIcon=new ImageView(this);telegramIcon.setImageResource(R.drawable.ic_telegram);telegramIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);telegramIcon.setContentDescription("Telegram");
        LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(23),dp(23));iconParams.leftMargin=dp(5);credit.addView(telegramIcon,iconParams);
        credit.setClickable(true);credit.setFocusable(true);credit.setOnClickListener(v->openCreator());credit.setContentDescription("Creator : saeed kelidari — Telegram");
        heading.addView(credit,new LinearLayout.LayoutParams(-2,-2));
        title=text("MHD Flight",21,INK,true);title.setTextDirection(View.TEXT_DIRECTION_LTR);title.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        heading.addView(title,new LinearLayout.LayoutParams(0,-2,1));panel.addView(heading,spaced(-1,-2,8));
        // Three equal-width, equal-height tiles; no flight data or filter changes.
        LinearLayout header=new LinearLayout(this);header.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);header.setGravity(Gravity.CENTER_VERTICAL);header.setOrientation(LinearLayout.HORIZONTAL);
        timeBox=new LinearLayout(this);timeBox.setOrientation(LinearLayout.VERTICAL);timeBox.setGravity(Gravity.CENTER);timeBox.setBackground(shape(CARD,LINE));timeBox.setPadding(dp(3),dp(2),dp(3),dp(2));
        clock=text(time("HH:mm"),22,INK,true);clock.setTextDirection(View.TEXT_DIRECTION_LTR);timeBox.addView(clock);clockLabel=text("ساعت ایران",11,MUTED,false);timeBox.addView(clockLabel);header.addView(timeBox,headerBox(false));
        airportButton=button("✈  "+airportName+"  ▾");airportButton.setGravity(Gravity.CENTER);airportButton.setTextDirection(View.TEXT_DIRECTION_RTL);airportButton.setMaxLines(2);airportButton.setEllipsize(android.text.TextUtils.TruncateAt.END);airportButton.setPadding(dp(4),dp(3),dp(4),dp(3));airportButton.setOnClickListener(v->chooseAirport());header.addView(airportButton,headerBox(false));
        themeButton=button(themeLabel());themeButton.setTextSize(15);themeButton.setGravity(Gravity.CENTER);themeButton.setPadding(dp(3),dp(2),dp(3),dp(2));themeButton.setContentDescription(dark?"حالت روشن":"حالت تیره");themeButton.setOnClickListener(v->toggleTheme());header.addView(themeButton,headerBox(true));panel.addView(header,spaced(-1,-2,12));
        segments=new LinearLayout(this);segments.setOrientation(LinearLayout.VERTICAL);segments.setBackground(shape(CONTROL,0));segments.setPadding(dp(3),dp(3),dp(3),dp(3));
        for(int i=0;i<2;i++){LinearLayout line=new LinearLayout(this);for(int j=0;j<2;j++){final int k=i*2+j;Button b=button((k%2==0?"↘ ":"↗ ")+LABELS[k]);tabs[k]=b;b.setOnClickListener(v->select(k));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(43),1);lp.setMargins(dp(2),dp(2),dp(2),dp(2));line.addView(b,lp);}segments.addView(line);}panel.addView(segments,spaced(-1,-2,10));
        LinearLayout tools=new LinearLayout(this);refreshButton=button("↻  تازه‌سازی");refreshButton.setOnClickListener(v->reload());LinearLayout.LayoutParams refreshParams=new LinearLayout.LayoutParams(0,dp(43),1);refreshParams.setMarginEnd(dp(8));tools.addView(refreshButton,refreshParams);
        airlineButton=button(airlineLabel+" ▾");airlineButton.setOnClickListener(v->chooseAirline());airlineButton.setSingleLine(true);airlineButton.setEllipsize(android.text.TextUtils.TruncateAt.END);tools.addView(airlineButton,new LinearLayout.LayoutParams(0,dp(43),2));panel.addView(tools,spaced(-1,-2,8));
        search=new EditText(this);search.setSingleLine(true);search.setTextSize(14);search.setTextColor(INK);search.setHintTextColor(MUTED);search.setHint("⌕  جستجوی شماره، شهر یا ایرلاین");search.setBackground(shape(CONTROL,0));search.setPadding(dp(13),dp(8),dp(13),dp(8));search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);panel.addView(search,spaced(-1,dp(43),7));
        status=text("در حال اتصال به FIDS…",12,MUTED,false);panel.addView(status);
        count=text("",16,INK,true);panel.addView(count,spaced(-1,-2,3));
        flightList=new ListView(this);flightList.setDivider(null);flightList.setCacheColorHint(Color.TRANSPARENT);flightList.setClipToPadding(false);flightList.setPadding(dp(1),dp(2),dp(1),dp(5));flightList.setSelector(android.R.color.transparent);adapter=new FlightAdapter();flightList.setAdapter(adapter);panel.addView(flightList,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout footer=new LinearLayout(this);footer.setGravity(Gravity.CENTER_VERTICAL);source=text("FIDS  •  نسخه ۱٫۳",11,MUTED,false);footer.addView(source,new LinearLayout.LayoutParams(0,-2,1));diagButton=button("گزارش اتصال");diagButton.setTextSize(12);diagButton.setBackground(ripple(BG,0));diagButton.setOnClickListener(v->diagnostic());footer.addView(diagButton,new LinearLayout.LayoutParams(-2,dp(36)));panel.addView(footer);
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
    private void mergeAirports(JSONArray list){
        if(list==null)return;boolean changed=false;
        for(int i=0;i<list.length()&&airports.size()<200;i++){JSONObject a=list.optJSONObject(i);if(a==null)continue;String id=a.optString("id"),name=a.optString("name").trim();if(id.matches("[1-9][0-9]{0,7}")&&!name.isEmpty()&&name.length()<=100&&!airports.containsKey(id)){airports.put(id,name);changed=true;}}
        if(changed){getPreferences(0).edit().putString("airports",new JSONObject(airports).toString()).apply();updateAirportList();}
    }
    private void updateAirportList(){
        if(airportAdapter==null||airportSearch==null)return;
        String q=norm(airportSearch.getText().toString());airportKeys.clear();airportAdapter.clear();
        ArrayList<String> ids=new ArrayList<>(airports.keySet());ids.sort((a,b)->java.text.Collator.getInstance(new Locale("fa","IR")).compare(airports.get(a),airports.get(b)));
        for(String id:ids){String name=airports.get(id);if(!norm(name+" "+id).contains(q))continue;airportKeys.add(id);airportAdapter.add((id.equals(airportId)?"✓  ":"")+name);}
        airportAdapter.notifyDataSetChanged();
        if(airportMessage!=null)airportMessage.setText(directoryLoading?"در حال دریافت فهرست رسمی…":airports.size()+" فرودگاه شناسایی شده • فقط فهرست FIDS");
    }
    private void setAirport(String id){
        if(!airports.containsKey(id))return;airportId=id;airportName=airports.get(id);airportButton.setText("✈  "+airportName+"  ▾");category=0;updateTabs();if(airportDialog!=null)airportDialog.dismiss();reload();
    }
    private void chooseAirport(){
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(16),dp(8),dp(16),dp(8));body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        airportSearch=new EditText(this);airportSearch.setTextColor(INK);airportSearch.setHintTextColor(MUTED);airportSearch.setSingleLine(true);airportSearch.setHint("جستجوی شهر یا فرودگاه");body.addView(airportSearch);
        airportMessage=text("",12,MUTED,false);body.addView(airportMessage);
        ListView list=new ListView(this);airportAdapter=new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,new ArrayList<>()){@Override public View getView(int pos,View convert,ViewGroup parent){View v=super.getView(pos,convert,parent);if(v instanceof TextView)((TextView)v).setTextColor(INK);return v;}};list.setAdapter(airportAdapter);body.addView(list,new LinearLayout.LayoutParams(-1,dp(270)));
        list.setOnItemClickListener((p,v,pos,id)->{if(pos<airportKeys.size())setAirport(airportKeys.get(pos));});
        airportSearch.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){updateAirportList();}public void afterTextChanged(Editable e){}});
        Button refresh=button("دریافت فهرست از FIDS");refresh.setOnClickListener(v->loadDirectory());body.addView(refresh);
        Button manual=button("افزودن با لینک رسمی فرودگاه");manual.setOnClickListener(v->manualAirport());body.addView(manual);
        airportDialog=new android.app.AlertDialog.Builder(this,dialogStyle()).setTitle("انتخاب فرودگاه").setView(body).setNegativeButton("بستن",null).create();airportDialog.show();updateAirportList();loadDirectory();
    }
    private void manualAirport(){
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(16),dp(8),dp(16),dp(8));
        EditText link=new EditText(this);link.setTextColor(INK);link.setHintTextColor(MUTED);link.setHint("https://fids.airport.ir/...");link.setSingleLine(true);body.addView(link);
        EditText name=new EditText(this);name.setTextColor(INK);name.setHintTextColor(MUTED);name.setHint("نام فرودگاه");name.setSingleLine(true);body.addView(name);
        android.app.AlertDialog d=new android.app.AlertDialog.Builder(this,dialogStyle()).setTitle("لینک رسمی FIDS").setView(body).setPositiveButton("افزودن",null).setNegativeButton("لغو",null).create();d.show();
        d.getButton(-1).setOnClickListener(v->{String id=idFrom(Uri.parse(link.getText().toString().trim())),n=name.getText().toString().trim();if(id.isEmpty()||n.isEmpty()||n.length()>100){link.setError("لینک رسمی دارای شناسه فرودگاه و نام لازم است");return;}if(!airports.containsKey(id)){airports.put(id,n);getPreferences(0).edit().putString("airports",new JSONObject(airports).toString()).apply();}d.dismiss();setAirport(id);});
    }
    private void loadDirectory(){
        if(directoryLoading||destroyed||script==null)return;directoryLoading=true;updateAirportList();
        if(validPage())web.evaluateJavascript("("+script+")(0,\"directory\")",raw->{try{mergeAirports(new JSONObject(raw).optJSONArray("airports"));}catch(Exception ignored){}});
        // Separate hidden browser: never interrupt the working flight board.
        final WebView w=new WebView(this);directoryWeb=w;WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        w.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return r.isForMainFrame()&&!officialHost(r.getUrl());}
            @Override public void onPageFinished(WebView v,String url){if(!officialHost(Uri.parse(url)))return;handler.postDelayed(()->scanDirectory(w,0),800);}
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame())finishDirectory(w);}
        });
        w.loadUrl("https://fids.airport.ir/");handler.postDelayed(()->finishDirectory(w),18000);
    }
    private void scanDirectory(WebView w,int attempt){
        if(destroyed||directoryWeb!=w)return;
        w.evaluateJavascript("("+script+")(0,\"directory\")",raw->{if(directoryWeb!=w||destroyed)return;try{mergeAirports(new JSONObject(raw).optJSONArray("airports"));}catch(Exception ignored){}if(attempt<3)handler.postDelayed(()->scanDirectory(w,attempt+1),1200);else finishDirectory(w);});
    }
    private void finishDirectory(WebView w){if(directoryWeb!=w)return;directoryWeb=null;directoryLoading=false;w.stopLoading();w.destroy();updateAirportList();}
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
        new android.app.AlertDialog.Builder(this,dialogStyle()).setTitle("فیلتر ایرلاین")
            .setSingleChoiceItems(labels,selected,(dialog,which)->{airlineFilter=keys[which];airlineLabel=labels[which];airlineButton.setText(airlineLabel+" ▾");render();dialog.dismiss();})
            .setNegativeButton("بستن",null).show();
    }
    private void updateTabs(){for(int i=0;i<4;i++){boolean selected=i==category;tabs[i].setBackground(ripple(selected?SELECTED:CONTROL,0));tabs[i].setTextColor(selected?0xffffffff:INK);tabs[i].setElevation(selected?dp(2):0);tabs[i].setSelected(selected);}}
    private void select(int k){category=k;updateTabs();flightList.animate().cancel();flightList.setAlpha(0.65f);flightList.animate().alpha(1f).setDuration(180).start();if(!ready||!validPage()){reload();return;}int token=++generation;loading=true;rows=new JSONArray();render();status.setText("در حال انتخاب "+LABELS[k]+"…");handler.postDelayed(()->{if(token==generation&&loading)fail("زمان خواندن جدول FIDS به پایان رسید.");},30000);choose(token,0);}
    private void reload(){if(destroyed)return;generation++;ready=false;loading=true;rows=new JSONArray();render();status.setText("در حال دریافت اطلاعات "+LABELS[category]+"…");if(script==null){fail("فایل خواندن داده در دسترس نیست.");return;}web.stopLoading();web.loadUrl("102".equals(airportId)?OFFICIAL:"https://fids.airport.ir/?public_airport_id="+airportId);int token=generation;handler.postDelayed(()->{if(token==generation&&loading)fail("زمان اتصال به FIDS به پایان رسید.");},30000);}
    private void fail(String reason){generation++;loading=false;ready=validPage();rows=new JSONArray();lastError=reason;status.setText(reason+" • نبود داده به معنی نبود پرواز نیست.");render();}
    private boolean current(int token){return !destroyed&&token==generation&&validPage()&&loading;}
    private void call(String mode,int token,java.util.function.Consumer<JSONObject> result){
        if(!current(token))return;web.evaluateJavascript("("+script+")("+category+","+JSONObject.quote(mode)+","+JSONObject.quote(airportId)+")",raw->{if(!current(token))return;JSONObject parsed;try{parsed=new JSONObject(raw);}catch(Exception e){parsed=new JSONObject();try{parsed.put("reason","پاسخ خواندن جدول معتبر نبود.");}catch(JSONException ignored){}}result.accept(parsed);});
    }
    private void choose(int token,int attempt){
        if(!current(token))return;
        call("select",token,data->{if(data.optBoolean("ok"))handler.postDelayed(()->read(token,0),1000);else if(attempt<5)handler.postDelayed(()->choose(token,attempt+1),1000);else fail(data.optString("reason","کنترل دسته پیدا نشد."));});
    }
    private void read(int token,int attempt){
        if(!current(token))return;
        call("read",token,data->{JSONArray found=data.optJSONArray("rows");if(data.optBoolean("ok")&&data.optInt("category",-1)==category&&airportId.equals(data.optString("airportId"))&&found!=null){rows=found;mergeAirports(data.optJSONArray("airports"));loading=false;lastError="";status.setText("دریافت از FIDS: "+time("HH:mm:ss")+" • زمان به‌روزرسانی منبع نامشخص");render();}else if(attempt<8){lastError=data.optString("reason","جدول قابل خواندن نیست.");handler.postDelayed(()->read(token,attempt+1),900);}else fail(data.optString("reason","جدول قابل خواندن نیست."));});
    }
    private void diagnostic(){
        if(!validPage()||script==null){Toast.makeText(this,"اتصال هنوز برقرار نشده است.",Toast.LENGTH_SHORT).show();return;}
        web.evaluateJavascript("("+script+")("+category+",\"diagnostic\","+JSONObject.quote(airportId)+")",raw->{if(destroyed||!validPage())return;try{JSONObject d=new JSONObject(raw);d.put("airportId",airportId);d.put("airportName",airportName);d.put("airports",new JSONObject(airports));d.put("selected",LABELS[category]);d.put("lastError",lastError);ClipboardManager cm=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);if(cm!=null){cm.setPrimaryClip(ClipData.newPlainText("FIDS diagnostics",d.toString()));Toast.makeText(this,"گزارش کپی شد.",Toast.LENGTH_SHORT).show();}}catch(Exception e){Toast.makeText(this,"گزارش آماده نیست.",Toast.LENGTH_SHORT).show();}});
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
            LinearLayout brand=new LinearLayout(MainActivity.this);brand.setGravity(Gravity.CENTER_VERTICAL);
            ImageView logo=new ImageView(MainActivity.this);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);logo.setPadding(dp(3),dp(3),dp(3),dp(3));logo.setBackground(shape(CONTROL,LINE));logo.setContentDescription("لوگوی "+r.optString("airline"));
            boolean hasLogo=false;String encoded=r.optString("logo");if(!encoded.isEmpty()&&encoded.length()<=40000){try{byte[] bytes=android.util.Base64.decode(encoded,android.util.Base64.DEFAULT);android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);if(bitmap!=null&&bitmap.getWidth()<=96&&bitmap.getHeight()<=96){int[] pixels=new int[bitmap.getWidth()*bitmap.getHeight()];bitmap.getPixels(pixels,0,bitmap.getWidth(),0,0,bitmap.getWidth(),bitmap.getHeight());if(LogoContrast.hasVisiblePixels(pixels)){logo.setBackground(shape(LogoContrast.background(pixels),LINE));logo.setImageBitmap(bitmap);hasLogo=true;}}}catch(Exception ignored){}}
            if(!hasLogo){logo.setImageResource(android.R.drawable.ic_menu_directions);logo.setColorFilter(CYAN);logo.setContentDescription("آیکون عمومی ایرلاین");}
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(46),dp(46));lp.setMarginEnd(dp(10));brand.addView(logo,lp);
            LinearLayout brandText=new LinearLayout(MainActivity.this);brandText.setOrientation(LinearLayout.VERTICAL);brandText.addView(text(AirlineFilter.label(r.optString("airline")),17,INK,true));brandText.addView(text(r.optString("number"),13,MUTED,false));brand.addView(brandText,new LinearLayout.LayoutParams(0,-2,1));card.addView(brand,spaced(-1,-2,8));
            LinearLayout top=new LinearLayout(MainActivity.this);top.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout place=new LinearLayout(MainActivity.this);place.setOrientation(LinearLayout.VERTICAL);
            place.addView(text(category%2==0?"مبدأ":"مقصد",11,MUTED,false));
            place.addView(text(r.optString("origin",r.optString("destination")),22,INK,true));top.addView(place,new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout times=new LinearLayout(MainActivity.this);times.setOrientation(LinearLayout.VERTICAL);times.setGravity(Gravity.CENTER);
            times.addView(text("زمان برنامه‌ای",11,MUTED,false));TextView scheduled=text(r.optString("scheduled","—"),17,CYAN,true);scheduled.setGravity(Gravity.CENTER);times.addView(scheduled);top.addView(times,new LinearLayout.LayoutParams(-2,-2));card.addView(top);

            View divider=new View(MainActivity.this);divider.setBackgroundColor(LINE);card.addView(divider,spaced(-1,dp(1),7));
            String state=r.optString("status","—"),s=norm(state);
            int tint=CONTROL,fg=MUTED;
            if(s.contains("لغو")||s.contains("cancel")){tint=dark?0xff4a2428:0xffffe8e7;fg=dark?0xffffa7a4:0xffb42318;}
            else if(s.contains("تاخیر")||s.contains("تأخیر")||s.contains("delay")){tint=dark?0xff48351d:0xfffff0d7;fg=GOLD;}
            else if(s.contains("طبق برنامه")||s.contains("نشست")||s.contains("انجام")||s.contains("پرواز کرد")||s.contains("پروازکرد")){tint=dark?0xff203d2c:0xffe6f5eb;fg=dark?0xff91e4aa:0xff16743b;}
            TextView badge=text(state,13,fg,true);badge.setBackground(shape(tint,0));badge.setPadding(dp(11),dp(5),dp(11),dp(5));card.addView(badge,new LinearLayout.LayoutParams(-2,-2));
            if(!r.optString("actual").isEmpty())card.addView(text("زمان واقعی: "+r.optString("actual"),13,INK,false));
            if(!r.optString("estimated").isEmpty())card.addView(text("زمان تخمینی: "+r.optString("estimated"),13,INK,false));
            String details="";
            for(String[] pair:new String[][]{{"aircraft","هواپیما"},{"registration","رجیستر"},{ "counter","کانتر"},{"belt","نقاله"}}){String val=r.optString(pair[0]);if(!val.isEmpty()){if(!details.isEmpty())details+="  •  ";details+=pair[1]+": "+val;}}
            if(!details.isEmpty())card.addView(text(details,12,MUTED,false));
            return outer;
        }
    }
    @Override protected void onSaveInstanceState(Bundle out){out.putString("airportId",airportId);out.putInt("category",category);out.putString("airlineFilter",airlineFilter);out.putString("airlineLabel",airlineLabel);super.onSaveInstanceState(out);}
    @Override protected void onResume(){super.onResume();active=true;handler.removeCallbacks(periodic);handler.postDelayed(periodic,60000);handler.removeCallbacks(clockTick);handler.post(clockTick);handler.removeCallbacks(telegramBlink);handler.postDelayed(telegramBlink,2000);}
    @Override protected void onPause(){active=false;handler.removeCallbacks(periodic);handler.removeCallbacks(clockTick);handler.removeCallbacks(telegramBlink);if(telegramIcon!=null){telegramIcon.animate().cancel();telegramIcon.setAlpha(1f);}super.onPause();}
    @Override protected void onDestroy(){destroyed=true;generation++;handler.removeCallbacksAndMessages(null);if(directoryWeb!=null){directoryWeb.stopLoading();directoryWeb.destroy();directoryWeb=null;}if(web!=null){web.stopLoading();web.destroy();web=null;}super.onDestroy();}
}
