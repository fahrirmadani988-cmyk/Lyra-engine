package id.jabar.asisten;

import java.util.Locale;
import java.util.regex.*;

final class Commands {
    static String normalize(String text){
        return text.toLowerCase(Locale.ROOT).trim().replaceAll("[.!?,]+"," ").trim().replaceAll("\\s+"," ");
    }
    static String wake(String input){
        String s=normalize(input);
        return s.matches("(hai|hi|hay|hei|hey) jabar( .*)?") ? s.substring(s.indexOf("jabar")+5).trim() : null;
    }
    static String[] parse(String input){
        String spoken=wake(input);
        String s=(spoken==null?normalize(input):spoken).replaceFirst("^(tolong|coba) ","");
        if(s.isEmpty())return pair("hi","");
        if(s.matches("(sekarang )?(jam berapa( sekarang)?|waktu)"))return pair("clock","");
        if(s.matches("(cek |lihat |berapa )?(sisa )?baterai( saya| hp| sekarang)?"))return pair("battery","");
        if(s.matches("(kunci|matikan) (layar|hp|ponsel)( saya| ini| sekarang)?"))return pair("lock","");
        if(s.matches("(pindai|scan|cari|periksa) (virus|folder|file|berkas|malware)"))return pair("scan","");
        if(s.matches("(nyalakan|hidupkan|aktifkan|matikan|nonaktifkan) senter"))return pair("torch",s.startsWith("mati")||s.startsWith("non")?"off":"on");
        if(s.matches("(naikkan|turunkan|kecilkan|besarkan) volume( media)?"))return pair("volume",s.matches("(naikkan|besarkan).*")?"up":"down");
        Matcher m=Pattern.compile("(?:(?:pasang|atur|buat|setel) )?timer(?: selama)? ([0-9]{1,3}) (menit|detik|jam)").matcher(s);
        if(m.matches()){
            int secs=Integer.parseInt(m.group(1))*(m.group(2).equals("jam")?3600:m.group(2).equals("menit")?60:1);
            if(secs>0 && secs<=86400)return pair("timer",""+secs);
        }
        if(s.startsWith("arah ke "))return pair("maps",s.substring(8));
        if(s.startsWith("buka ") && s.length()<52)return pair("open",s.substring(5).replaceFirst("^aplikasi ",""));
        return pair("chat",input);
    }
    static String[] pair(String a,String b){return new String[]{a,b};}
}
