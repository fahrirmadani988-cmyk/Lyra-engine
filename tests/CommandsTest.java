package id.jabar.asisten;
public class CommandsTest {
    private static void expect(String command,String type,String value){
        String[] r=Commands.parse(command);
        if(!r[0].equals(type)||!r[1].equals(value))throw new AssertionError(command);
    }
    public static void main(String[] args){
        if(!"jam berapa".equals(Commands.detect(java.util.Arrays.asList("Halo Ja Bar, jam berapa"),true)))throw new AssertionError();
        if(Commands.detect(java.util.Arrays.asList("halo jabar"),false)!=null)throw new AssertionError();
        if(Commands.detect(java.util.Arrays.asList("ini hai jabar"),true)!=null)throw new AssertionError();
        if(!"".equals(Commands.detect(java.util.Arrays.asList("salah","hai jabar buka kamera"),true)))throw new AssertionError();
        expect("Hai Jabar, kunci layar!","lock","");
        expect("Hai Jabar","hi","");
        expect("Buka Kamera","open","kamera");
        expect("Tolong nyalakan senter","torch","on");
        expect("Matikan senter","torch","off");
        expect("Atur timer 5 menit","timer","300");
        expect("Cek baterai","battery","");
        expect("Jam berapa sekarang?","clock","");
        expect("Pindai folder","scan","");
        expect("Arah ke Bandung","maps","bandung");
        expect("Bagaimana cara kunci layar?","chat","Bagaimana cara kunci layar?");
        expect("jangan kunci layar","chat","jangan kunci layar");
        expect("timer 0 detik","chat","timer 0 detik");
        expect("hapus semua data","chat","hapus semua data");
        if(Commands.wake("bukan hai jabar")!=null)throw new AssertionError();
        expect("Hai Jabar, jeda Spotify","pause","spotify");
        expect("putar musik di YouTube Music","play","youtube music");
        expect("lanjutkan musik","play","");
        expect("lagu berikutnya","next","");
        expect("lagu sebelumnya","previous","");
        expect("jeda video","pause","");
        expect("tolong naikkan volume","volume","up");
        expect("jangan jeda musik","chat","jangan jeda musik");
        expect("Bagaimana cara jeda musik?","chat","Bagaimana cara jeda musik?");
        for(String k:new String[]{"open","lock","timer","chat","scan","maps","admin","unknown"}){
            if(Commands.local(k))throw new AssertionError(k);
        }
        for(String k:new String[]{"pause","play","next","previous","toggle","volume","torch","clock","battery"}){
            if(!Commands.local(k))throw new AssertionError(k);
        }
        System.out.println("41 command and background routing checks passed");
    }
}
