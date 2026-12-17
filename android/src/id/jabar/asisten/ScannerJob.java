package id.jabar.asisten;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import static android.provider.DocumentsContract.Document.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

final class ScannerJob {
    private final Context context;
    private final ContentResolver resolver;
    private final HashSet<String> hashes=new HashSet<>();
    private int checked,skipped,hits,deleted;
    private final StringBuilder log=new StringBuilder();
    volatile boolean cancelled;
    ScannerJob(Context c){context=c;resolver=c.getContentResolver();}
    private String digest(Uri uri) throws Exception{
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        try(InputStream in=resolver.openInputStream(uri)){
            byte[] buffer=new byte[32768];int n;long size=0;
            while((n=in.read(buffer))!=-1){
                size+=n;
                if(size>256L*1024*1024||cancelled)throw new IOException();
                md.update(buffer,0,n);
            }
        }
        StringBuilder b=new StringBuilder();
        for(byte v:md.digest()){b.append(Character.forDigit((v&255)>>4,16));b.append(Character.forDigit(v&15,16));}
        return b.toString();
    }
    String run(Uri tree,boolean auto){
        try(BufferedReader r=new BufferedReader(new InputStreamReader(context.getAssets().open("hashes.txt")))){
            String h;while((h=r.readLine())!=null)if(h.matches("[0-9a-f]{64}"))hashes.add(h);
        }catch(Exception e){return "Daftar deteksi tidak bisa dibuka.";}
        if(hashes.isEmpty())return "Daftar deteksi kosong.";
        ArrayDeque<String> queue=new ArrayDeque<>();HashSet<String> seen=new HashSet<>();
        queue.add(DocumentsContract.getTreeDocumentId(tree));
        while(!queue.isEmpty()&&!cancelled){
            String dir=queue.remove();
            if(!seen.add(dir))continue;
            Uri list=DocumentsContract.buildChildDocumentsUriUsingTree(tree,dir);
            try(Cursor c=resolver.query(list,new String[]{COLUMN_DOCUMENT_ID,COLUMN_MIME_TYPE,COLUMN_DISPLAY_NAME,COLUMN_SIZE},null,null,null)){
                if(c==null){skipped++;continue;}
                while(!cancelled&&c.moveToNext()){
                    String id=c.getString(0);
                    if(MIME_TYPE_DIR.equals(c.getString(1))){queue.add(id);continue;}
                    if(c.getLong(3)>256L*1024*1024){skipped++;continue;}
                    Uri file=DocumentsContract.buildDocumentUriUsingTree(tree,id);
                    try{
                        String hash=digest(file);checked++;
                        if(!hashes.contains(hash))continue;
                        hits++;boolean removed=false;
                        if(auto&&!cancelled)try{
                            if(hash.equals(digest(file))&&!cancelled)removed=DocumentsContract.deleteDocument(resolver,file);
                        }catch(Exception ignored){}
                        if(removed)deleted++;
                        if(hits<=20)log.append("\n").append(removed?"Dihapus · ":"Periksa · ").append(c.getString(2));
                    }catch(Exception e){skipped++;}
                }
            }catch(Exception e){skipped++;}
        }
        return (cancelled?"Dihentikan. ":"Pemindaian selesai. ")+checked+" berkas diperiksa, "+hits+" cocok, "+deleted+" dihapus, "+skipped+" dilewati.\n"+hashes.size()+" sidik jari lokal. Berkas yang tidak cocok masih bisa berbahaya."+log.toString()+(hits>20?"\nHanya 20 hasil pertama ditampilkan.":"");
    }
}
