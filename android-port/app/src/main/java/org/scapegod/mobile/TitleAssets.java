package org.scapegod.mobile;
import android.content.Context;
import android.graphics.*;
import java.io.*;
final class TitleAssets {
 Bitmap background,box,button; Bitmap[] hitsplats=new Bitmap[4]; Bitmap[] skulls=new Bitmap[2], prayers=new Bitmap[6]; Bitmap[] tabs=new Bitmap[8]; Bitmap[] skills=new Bitmap[21];
 static TitleAssets load(Context c) throws IOException {
 File dir=new File(c.getFilesDir(),"cache");
 try(RandomAccessFile dat=new RandomAccessFile(new File(dir,"main_file_cache.dat"),"r");RandomAccessFile idx=new RandomAccessFile(new File(dir,"main_file_cache.idx0"),"r")){
 byte[] raw=new Decompressor(dat,idx,1).decompress(1);
 if(raw==null)throw new IOException("Missing title archive");
 StreamLoader archive=new StreamLoader(raw);
 TitleAssets a=new TitleAssets();byte[] jpeg=archive.getDataForName("title.dat");
 if(jpeg==null)throw new IOException("Missing title.dat");
 a.background=BitmapFactory.decodeByteArray(jpeg,0,jpeg.length);
 if(a.background==null)throw new IOException("Invalid title image");
 a.box=sprite(archive,"titlebox");a.button=sprite(archive,"titlebutton");
 try { StreamLoader media=new StreamLoader(new Decompressor(dat,idx,1).decompress(4)); for(int j=0;j<a.hitsplats.length;j++)try{a.hitsplats[j]=sprite(media,"hitmarks",j);}catch(Exception ignoredHit){} for(int j=0;j<a.skulls.length;j++)try{a.skulls[j]=sprite(media,"headicons_pk",j);}catch(Exception ignoredSkull){} for(int j=0;j<a.prayers.length;j++)try{a.prayers[j]=sprite(media,"headicons_prayer",j);}catch(Exception ignoredPrayer){} int[] ids={-1,1,3,4,0,5,6,2}; for(int k=0;k<ids.length;k++){if(ids[k]<0)continue;try{a.tabs[k]=sprite(media,"sideicons",ids[k]);}catch(Exception ignoredTab){}} int[] skillFrames={0,2,1,6,3,4,5,15,17,11,14,16,10,13,12,8,7,9,18,19,20}; for(int k=0;k<a.skills.length;k++){try{a.skills[k]=sprite(media,"staticons",skillFrames[k]);}catch(Exception ignoredSkill){}} } catch(Exception ignored){} return a;
 }}
 // Original Background palette and row/column layout.
 static Bitmap sprite(StreamLoader archive,String name) throws IOException {
 return sprite(archive,name,0);
 }
 static Bitmap sprite(StreamLoader archive,String name,int frame) throws IOException {
 byte[] data=archive.getDataForName(name+".dat"),index=archive.getDataForName("index.dat");
 if(data==null||index==null)throw new IOException("Missing "+name);
 ArchiveStream d=new ArchiveStream(data),i=new ArchiveStream(index);i.currentOffset=d.readUnsignedWord();
 int fullW=i.readUnsignedWord(),fullH=i.readUnsignedWord(),n=i.readUnsignedByte();int[] palette=new int[n];
 for(int k=1;k<n;k++)palette[k]=0xff000000|i.read3Bytes();
 for(int k=0;k<frame;k++){i.readUnsignedByte();i.readUnsignedByte();int sw=i.readUnsignedWord(),sh=i.readUnsignedWord();i.readUnsignedByte();d.currentOffset+=sw*sh;}
 int x=i.readUnsignedByte(),y=i.readUnsignedByte(),w=i.readUnsignedWord(),h=i.readUnsignedWord(),mode=i.readUnsignedByte();
 if(w<=0||h<=0||fullW>2048||fullH>2048||x+w>fullW||y+h>fullH||mode>1)throw new IOException("Invalid sprite "+name);
 int[] pixels=new int[fullW*fullH];
 for(int k=0;k<w*h;k++){int px=mode==0?k%w:k/h,py=mode==0?k/w:k%h;pixels[(y+py)*fullW+x+px]=palette[d.readUnsignedByte()];}
 return Bitmap.createBitmap(pixels,fullW,fullH,Bitmap.Config.ARGB_8888);
 }
}
