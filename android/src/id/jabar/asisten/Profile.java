package id.jabar.asisten;

import java.nio.charset.StandardCharsets;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.util.Arrays;

final class Profile {
    static String[] open(String input, byte[] data) throws Exception {
        String code=input.replaceAll("[-\\s]","");
        if(!code.matches("[a-fA-F0-9]{32}") || data.length<29)throw new IllegalArgumentException();
        byte[] k=new byte[16];
        try{
            for(int i=0;i<16;i++) k[i]=(byte)Integer.parseInt(code.substring(i*2,i*2+2),16);
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(k,"AES"),new GCMParameterSpec(128,data,0,12));
            c.updateAAD("id.jabar.asisten/v1".getBytes(StandardCharsets.UTF_8));
            byte[] raw=c.doFinal(data,12,data.length-12);
            try{
                String[] pair=new String(raw,StandardCharsets.UTF_8).split("\n");
                if(pair.length!=2||!pair[0].startsWith("sk-or-")||!pair[1].startsWith("sk-or-"))throw new IllegalArgumentException();
                return pair;
            }finally{Arrays.fill(raw,(byte)0);}
        }finally{Arrays.fill(k,(byte)0);}
    }
}
