package org.scapegod.mobile;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

final class MobileAudio {
    private static final Object SYNTH_LOCK=new Object();
    private static boolean soundsLoaded;
    private final File cache, musicFile;
    private final HandlerThread thread=new HandlerThread("Scapegod audio");
    private final Handler handler;
    private final List<AudioTrack> sounds=new ArrayList<>();
    private final AudioAttributes attributes=new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    private MediaPlayer player;
    private int track=-1,playingTrack=-1;
    private int musicRevision;
    private float musicVolume=.5f,effectVolume=.7f;
    private boolean foreground=true;

    MobileAudio(Context context){
        cache=new File(context.getFilesDir(),"cache");
        musicFile=new File(context.getCacheDir(),"scapegod-playing.mid");
        thread.start();
        handler=new Handler(thread.getLooper());
    }

    void packet(int opcode,byte[] payload){
        Stream input=new Stream(payload);
        if(opcode==74&&payload.length==2){
            int song=input.method434();
            handler.post(()->{musicRevision++;track=song==65535?-1:song;playMusic(track);});
        }else if(opcode==121&&payload.length==4){
            // The server sends both quick-song fields little-endian.
            int song=input.method434(),delay=input.method434();
            handler.post(()->{
                int revision=++musicRevision;
                playMusic(song);
                handler.postDelayed(()->{if(revision==musicRevision)playMusic(track);},Math.max(600,delay*20L));
            });
        }else if(opcode==174&&payload.length==5){
            int id=input.readUnsignedWord(),repeats=input.readUnsignedByte(),delay=input.readUnsignedWord();
            handler.postDelayed(()->playEffect(id,100,Math.max(1,repeats)),delay*20L);
        }
    }

    void volume(float music,float effects){
        handler.post(()->{
            musicVolume=music;effectVolume=effects;
            for(AudioTrack sound:sounds)sound.setVolume(effects);
            if(player!=null)player.setVolume(music,music);
            else if(music>0)playMusic(track);
        });
    }

    void foreground(boolean value){
        handler.post(()->{
            foreground=value;
            if(value)playMusic(track);else stopAudio();
        });
    }

    void resetSession(){
        handler.removeCallbacksAndMessages(null);
        handler.post(()->{musicRevision++;track=-1;stopAudio();});
    }

    void destroy(){
        handler.removeCallbacksAndMessages(null);
        handler.post(()->{stopAudio();thread.quitSafely();});
    }

    private void playMusic(int song){
        if(player!=null&&playingTrack==song&&foreground&&musicVolume>0)return;
        releaseMusic();
        if(song<0||song==65535||!foreground||musicVolume==0)return;
        try(RandomAccessFile data=open("dat");RandomAccessFile index=open("idx3")){
            byte[] compressed=new Decompressor(data,index,4).decompress(song);
            if(compressed==null)return;
            try(GZIPInputStream source=new GZIPInputStream(new ByteArrayInputStream(compressed));
                FileOutputStream destination=new FileOutputStream(musicFile)){
                byte[] bytes=new byte[8192];
                for(int n;(n=source.read(bytes))>=0;)destination.write(bytes,0,n);
            }
            MediaPlayer next=new MediaPlayer();
            player=next;
            playingTrack=song;
            next.setAudioAttributes(attributes);
            next.setDataSource(musicFile.getPath());
            next.setVolume(musicVolume,musicVolume);
            next.setOnPreparedListener(ready->{if(player==ready&&foreground)ready.start();});
            next.prepareAsync();
        }catch(IOException|RuntimeException error){
            releaseMusic();
            Log.d("Scapegod","Cached music unavailable",error);
        }
    }

    void areaEffect(int id,int repeats){
        if(repeats>0)handler.post(()->playEffect(id,100,repeats));
    }

    private void playEffect(int id,int volume){playEffect(id,volume,1);}
    private void playEffect(int id,int volume,int repeats){
        if(effectVolume==0||!foreground||id<0||id>=5000)return;
        AudioTrack output=null;
        try{
            byte[] samples;
            synchronized(SYNTH_LOCK){
                if(!soundsLoaded){
                    try(RandomAccessFile data=open("dat");RandomAccessFile index=open("idx0")){
                        StreamLoader archive=new StreamLoader(new Decompressor(data,index,1).decompress(8));
                        Sounds.unpack(new Stream(archive.getDataForName("sounds.dat")));
                    }
                    soundsLoaded=true;
                }
                Stream wave=Sounds.method241(repeats,id);
                if(wave==null||wave.currentOffset<=44)return;
                samples=java.util.Arrays.copyOfRange(wave.buffer,44,wave.currentOffset);
            }
            if(sounds.size()>=4)sounds.remove(0).release();
            output=new AudioTrack.Builder().setAudioAttributes(attributes)
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(22050)
                            .setEncoding(AudioFormat.ENCODING_PCM_8BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(samples.length).build();
            output.write(samples,0,samples.length);
            output.setVolume(Math.min(1,volume/100f)*effectVolume);
            output.play();
            sounds.add(output);
            AudioTrack completed=output;
            handler.postDelayed(()->{if(sounds.remove(completed))completed.release();},samples.length/22L+150);
        }catch(IOException|RuntimeException error){
            if(output!=null)output.release();
            Log.d("Scapegod","Cached sound unavailable",error);
        }
    }

    private RandomAccessFile open(String suffix)throws IOException{
        return new RandomAccessFile(new File(cache,"main_file_cache."+suffix),"r");
    }

    private void releaseMusic(){
        playingTrack=-1;
        if(player!=null){
            player.release();
            player=null;
        }
    }

    private void stopAudio(){
        releaseMusic();
        for(AudioTrack sound:sounds)sound.release();
        sounds.clear();
    }
}
