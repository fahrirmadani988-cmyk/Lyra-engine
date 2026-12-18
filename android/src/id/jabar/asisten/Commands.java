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
    static String detect(java.util.List<String> candidates,boolean sensitive){
        if(candidates==null)return null;
        for(int i=0;i<Math.min(candidates.size(),sensitive?5:1);i++){
            String input=candidates.get(i);
            if(sensitive)input=normalize(input).replaceFirst("^halo ","hai ").replaceFirst("^((?:hai|hi|hay|hei|hey)) ja bar( |$)","$1 jabar$2");
            String result=wake(input);
            // Alternative transcripts may wake Jabar but never execute an action.
            if(result!=null)return i==0?result:"";
        }
        return null;
    }
    static String[] parse(String input){
        String spoken=wake(input);
        String s=(spoken==null?normalize(input):spoken).replaceFirst("^(tolong|coba) ","");
        if(s.isEmpty())return pair("hi","");
        if(s.matches("(sekarang )?(jam berapa( sekarang)?|waktu)"))return pair("clock","");
        if(s.matches("(cek |lihat |berapa )?(sisa )?baterai( saya| hp| sekarang| berapa| berapa persen)?"))return pair("battery","");
        if(s.matches("(kunci|matikan) (layar|hp|ponsel)( saya| ini| sekarang)?"))return pair("lock","");
        if(s.matches("(pindai|scan|cari|periksa) (virus|folder|file|berkas|malware)"))return pair("scan","");
        if(s.matches("(nyalakan|hidupkan|aktifkan|matikan|nonaktifkan) senter"))return pair("torch",s.startsWith("mati")||s.startsWith("non")?"off":"on");
        if(s.matches("(naikkan|naikin|turunkan|kecilkan|besarkan) volume( media)?"))return pair("volume",s.matches("(naikkan|naikin|besarkan).*")?"up":"down");
        if(s.matches("(lagu|musik|video|trek) (selanjutnya|berikutnya)|lewati lagu|skip lagu"))return pair("next","");
        if(s.matches("(lagu|musik|video|trek) sebelumnya|kembali ke lagu sebelumnya"))return pair("previous","");
        Matcher transport=Pattern.compile("(jeda|jedakan|pause|putar|lanjutkan|lanjut|skip|berikutnya|sebelumnya) (?:musik di |lagu di |video di |di )?([a-z0-9][a-z0-9 +_-]{0,39})").matcher(s);
        if(transport.matches()){
            String verb=transport.group(1),name=transport.group(2);
            if(name.matches("musik|lagu|video|media|pemutar"))name="";
            String action=verb.matches("jeda|jedakan|pause")?"pause":verb.matches("skip|berikutnya")?"next":verb.equals("sebelumnya")?"previous":"play";
            return pair(action,name);
        }
        Matcher m=Pattern.compile("(?:(?:pasang|atur|buat|setel) )?timer(?: selama)? ([0-9]{1,3}) (menit|detik|jam)").matcher(s);
        if(m.matches()){
            int secs=Integer.parseInt(m.group(1))*(m.group(2).equals("jam")?3600:m.group(2).equals("menit")?60:1);
            if(secs>0 && secs<=86400)return pair("timer",""+secs);
        }
        if(s.startsWith("arah ke "))return pair("maps",s.substring(8));
        if(s.startsWith("buka ") && s.length()<52)return pair("open",s.substring(5).replaceFirst("^aplikasi ",""));
        return pair("chat",input);
    }
    static boolean local(String action){
        return action.matches("play|pause|next|previous|toggle|volume|battery|clock|torch");
    }
    static String[] pair(String a,String b){return new String[]{a,b};}
}
