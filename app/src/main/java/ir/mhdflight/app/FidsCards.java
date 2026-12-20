package ir.mhdflight.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.webkit.WebView;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

final class FidsCards {
    private final Activity activity;
    private final WebView web;
    private final FrameLayout frame;
    private final LinearLayout panel, list;
    private final TextView message;
    private final EditText search;
    private final CheckBox taban;
    private JSONArray groups = new JSONArray();
    private boolean showing=false;
    private int generation=0;
    private String script;
    private static final int BG=0xff081522, CARD=0xff142b40, INK=0xfff0f7ff, MUTED=0xffa7bdd1, CYAN=0xff64e2e8;
    FidsCards(Activity activity, WebView web, FrameLayout frame) {
        this.activity=activity; this.web=web; this.frame=frame;
        panel=new LinearLayout(activity);panel.setOrientation(LinearLayout.VERTICAL);panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);panel.setBackgroundColor(BG);panel.setPadding(dp(12),dp(10),dp(12),dp(8));panel.setClickable(true);
        TextView title=label("MHD FLIGHT  •  FIDS",20,CYAN,true);panel.addView(title);
        TextView info=label("نمایش اختصاصی جدول فعال سامانه رسمی مشهد",13,MUTED,false);panel.addView(info);
        LinearLayout controls=new LinearLayout(activity);
        Button original=new Button(activity);original.setText("انتخاب دسته در FIDS");original.setOnClickListener(v->hide());
        Button reread=new Button(activity);reread.setText("بازخوانی");reread.setOnClickListener(v->read());
        controls.addView(original,new LinearLayout.LayoutParams(0,-2,1.4f));controls.addView(reread,new LinearLayout.LayoutParams(0,-2,1));panel.addView(controls);
        search=new EditText(activity);search.setSingleLine(true);search.setTextColor(INK);search.setHintTextColor(MUTED);search.setHint("جستجوی شماره، شهر یا ایرلاین");panel.addView(search);
        taban=new CheckBox(activity);taban.setText("فقط تابان");taban.setTextColor(INK);panel.addView(taban);
        message=label("",13,MUTED,false);panel.addView(message);
        ScrollView scroll=new ScrollView(activity);scroll.setFillViewport(true);list=new LinearLayout(activity);list.setOrientation(LinearLayout.VERTICAL);scroll.addView(list);panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        frame.addView(panel,new FrameLayout.LayoutParams(-1,-1));panel.setVisibility(View.GONE);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int b,int c){render();} public void afterTextChanged(Editable e){}});
        taban.setOnCheckedChangeListener((b,c)->render());
        try(InputStream in=activity.getAssets().open("fids-reader.js");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);script=new String(out.toByteArray(),StandardCharsets.UTF_8);
        }catch(IOException e){script=null;}
    }
    private int dp(int n){return Math.round(n*activity.getResources().getDisplayMetrics().density);}
    private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(activity);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(3),0,dp(3));return t;}
    private boolean validPage(){
        String url=web.getUrl();if(url==null)return false;Uri u=Uri.parse(url);String p=u.getPath();
        return "https".equals(u.getScheme())&&"fids.airport.ir".equalsIgnoreCase(u.getHost())&&u.getUserInfo()==null&&((p!=null&&(p.startsWith("/102/")||p.equals("/102")))||"102".equals(u.getQueryParameter("public_airport_id")));
    }
    boolean isShowing(){return showing;}
    void show(){
        if(!validPage()||script==null){Toast.makeText(activity,"ابتدا تابلوی رسمی مشهد را باز کنید",Toast.LENGTH_SHORT).show();return;}
        showing=true;panel.setVisibility(View.VISIBLE);read();
    }
    void hide(){generation++;showing=false;panel.setVisibility(View.GONE);groups=new JSONArray();list.removeAllViews();}
    void read(){
        if(!showing)return;
        if(!validPage()||script==null){hide();return;}
        final int request=++generation;
        message.setText("در حال خواندن جدول فعال FIDS…");groups=new JSONArray();list.removeAllViews();
        web.evaluateJavascript(script,result->{
            if(!showing||request!=generation||!validPage())return;
            try{
                JSONObject data=new JSONObject(result);
                if(!data.optBoolean("ok")){message.setText(data.optString("reason","جدول خوانده نشد.")+" برای تغییر دسته به تابلوی رسمی برگردید.");return;}
                JSONArray found=data.optJSONArray("groups");if(found==null)throw new JSONException("groups");
                groups=found;render();
                SimpleDateFormat fmt=new SimpleDateFormat("HH:mm:ss",Locale.US);fmt.setTimeZone(TimeZone.getTimeZone("Asia/Tehran"));
                message.setText("خواندن جدول: "+fmt.format(new Date())+" (ایران) • زمان به‌روزرسانی منبع نامشخص");
            }catch(Exception e){message.setText("جدول قابل خواندن نیست؛ تابلوی رسمی همچنان در دسترس است.");}
        });
    }
    private static String norm(String s){return s.toLowerCase(Locale.ROOT).replace('ي','ی').replace('ى','ی').replace('ك','ک').replace("\u200c","").trim();}
    private void render(){
        list.removeAllViews();String q=norm(search.getText().toString());int shown=0;
        for(int i=0;i<groups.length();i++){
            JSONObject group=groups.optJSONObject(i);if(group==null)continue;JSONArray rows=group.optJSONArray("rows");if(rows==null)continue;
            LinearLayout section=new LinearLayout(activity);section.setOrientation(LinearLayout.VERTICAL);int count=0;
            for(int j=0;j<rows.length();j++){
                JSONObject r=rows.optJSONObject(j);if(r==null)continue;
                String city=r.optString("origin",r.optString("destination",""));String airline=r.optString("airline","");String number=r.optString("number","");
                if(taban.isChecked()&&!norm(airline+" "+number).contains("تابان")&&!norm(airline).contains("taban")&&!norm(number).startsWith("hh"))continue;
                if(!q.isEmpty()&&!norm(city+" "+airline+" "+number+" "+r.optString("status")).contains(q))continue;
                LinearLayout card=new LinearLayout(activity);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(10),dp(14),dp(10));
                GradientDrawable shape=new GradientDrawable();shape.setColor(CARD);shape.setCornerRadius(dp(14));shape.setStroke(dp(1),0xff29465b);card.setBackground(shape);
                LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(8);
                card.addView(label(city,21,INK,true));card.addView(label(airline+"  •  "+number,15,MUTED,true));
                card.addView(label("زمان برنامه‌ای: "+r.optString("scheduled","—"),17,CYAN,true));
                card.addView(label("وضعیت: "+r.optString("status","—"),15,0xffffcf80,false));
                if(!r.optString("actual").isEmpty())card.addView(label("زمان واقعی: "+r.optString("actual"),14,INK,false));
                if(!r.optString("estimated").isEmpty())card.addView(label("زمان تخمینی: "+r.optString("estimated"),14,INK,false));
                section.addView(card,cp);count++;shown++;
            }
            if(count>0){list.addView(label(group.optString("direction")+" • "+count+" ردیف قابل نمایش",16,CYAN,true));list.addView(section);}
        }
        if(shown==0&&groups.length()>0)list.addView(label("نتیجه‌ای با این فیلتر پیدا نشد.",16,MUTED,false));
    }
}
