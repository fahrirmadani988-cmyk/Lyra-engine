package id.jabar.asisten;
public class CommandsTest {
    private static void expect(String command,String type,String value){
        String[] r=Commands.parse(command);
        if(!r[0].equals(type)||!r[1].equals(value))throw new AssertionError(command);
    }
    public static void main(String[] args){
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
        System.out.println("15 command checks passed");
    }
}
