package id.jabar.asisten;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.MediaPlayer;

final class Greeting {
    static final String TEXT="Ya, aku dengar. Ada yang bisa kubantu?";
    static MediaPlayer play(Context c,Runnable done)throws Exception{
        MediaPlayer p=new MediaPlayer();
        try(AssetFileDescriptor f=c.getAssets().openFd("greeting.mp3")){
            p.setDataSource(f.getFileDescriptor(),f.getStartOffset(),f.getLength());
            p.setOnPreparedListener(MediaPlayer::start);
            p.setOnCompletionListener(v->done.run());
            p.setOnErrorListener((v,a,b)->{done.run();return true;});
            p.prepareAsync();
            return p;
        }catch(Exception e){p.release();throw e;}
    }
}
