package id.jabar.asisten;
import java.nio.file.*;
import java.io.*;
public class ProfileTest {
    public static void main(String[] args)throws Exception{
        byte[] bytes=Files.readAllBytes(Paths.get("android/profile.bin"));
        String code=new BufferedReader(new InputStreamReader(System.in)).readLine();
        if(Profile.open(code,bytes).length!=2)throw new AssertionError();
        bytes[20]^=1;
        try{Profile.open(code,bytes);throw new AssertionError();}
        catch(javax.crypto.AEADBadTagException expected){}
        System.out.println("Local decryption and tamper rejection verified.");
    }
}
