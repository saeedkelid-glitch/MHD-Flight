package ir.mhdflight.app;

import java.util.*;

final class AirlineFilter {
    static final String ALL="all", IRAN="iran";
    private static final Map<String,String> aliases=new HashMap<>();
    static {
        add("ایران ایر (هما)","ایران ایر","ایران‌ایر","هواپیمایی جمهوری اسلامی ایران","هما","Iran Air","Homa","IR","IRA");
        add("ماهان","ماهان ایر","Mahan Air","Mahan","W5","IRM");
        add("آسمان","ایران آسمان","Iran Aseman Airlines","Aseman","Aseman Airlines","EP","IRC");
        add("ایران ایرتور","ایران ایر تور","ایرتور","Iran Airtour","Iran Air Tour","B9","IRB");
        add("تابان","تابان ایر","Taban Air","Taban","HH","TBN");
        add("وارش","وارش ایر","Varesh Airlines","Varesh","VRH");
        add("زاگرس","زاگرس ایر","Zagros Airlines","Zagros","ZV","IZG");
        add("معراج","معراج ایر","Meraj Airlines","Meraj","JI","MRJ");
        add("کاسپین","Caspian Airlines","Caspian","CPN","RV");
        add("کیش ایر","کیش","Kish Air","Kish Airlines","Y9","IRK");
        add("قشم ایر","قشم","Qeshm Air","Qeshm Airlines","QB","QSM");
        add("آتا","آتا ایر","ATA Airlines","ATA Air","I3","TBZ");
        add("سپهران","سپهران ایر","Sepehran Airlines","Sepehran","IS","SHI");
        add("کارون","نفت","هواپیمایی نفت","Karun Airlines","Karun","Iranian Naft Airlines","IRG");
        add("پارس ایر","پارس","Pars Air","Pars Airlines","PRZ");
        add("فلای پرشیا","فلای‌پرشیا","Fly Persia","FlyPersia","FPI");
        add("چابهار","چابهار ایر","Chabahar Airlines","Chabahar","IRU");
        add("ساها","Saha Airlines","Saha Air","IRZ");
        add("پویا","پویا ایر","Pouya Air","Pouya Airlines","PYA");
        add("نسیم ایر","نسیم","Nasim Air","Nasim Airlines","NSN");
        add("یزد ایر","یزد","Yazd Air","Yazd Airways","YZD");
        add("آوا ایر","آوا","AVA Airlines","AVA Air","AVZ");
        add("رایان ایر","رایان","Rayan Air","Rayan Airlines");
        add("آرمان","آرمان ایر","Arman Air","Arman Airlines");
        add("آساجت","آسا جت","Asa Jet");
        add("فارس ایر قشم","Fars Air Qeshm","QFZ");
        add("پارس گلدن اسکای","Pars Golden Sky");
    }
    private static void add(String canonical,String... names){
        aliases.put(normalize(canonical),canonical);
        for(String name:names)aliases.put(normalize(name),canonical);
    }
    static String normalize(String s){
        if(s==null)return "";
        String n=s.toLowerCase(Locale.ROOT).replace('ي','ی').replace('ى','ی').replace('ك','ک').replace('آ','ا').replace('أ','ا').replace('إ','ا');
        n=n.replaceAll("[\\u200c\\u200e\\u200f\\u0640\\u064b-\\u065f]","").trim();
        n=n.replaceFirst("^(شرکت\\s*)?هواپیمایی\\s*","");
        return n.replaceAll("[\\s\\-_.()]+","");
    }
    static String iranianName(String airline){return aliases.get(normalize(airline));}
    static String key(String airline){
        String canonical=iranianName(airline);
        return "airline:"+(canonical==null?normalize(airline):normalize(canonical));
    }
    static String label(String airline){
        String canonical=iranianName(airline);
        return canonical!=null?canonical:airline==null||airline.trim().isEmpty()?"ایرلاین نامشخص":airline.trim();
    }
    static boolean matches(String filter,String airline){
        return ALL.equals(filter)|| (IRAN.equals(filter)?iranianName(airline)!=null:key(airline).equals(filter));
    }
}
