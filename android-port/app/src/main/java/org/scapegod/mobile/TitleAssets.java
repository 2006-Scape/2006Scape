package org.scapegod.mobile;
import android.content.Context;
import android.graphics.*;
import java.io.*;
final class TitleAssets {
 Bitmap background,box,button;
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
 a.box=sprite(archive,"titlebox");a.button=sprite(archive,"titlebutton");return a;
 }}
 // Original Background palette and row/column layout.
 static Bitmap sprite(StreamLoader archive,String name) throws IOException {
 byte[] data=archive.getDataForName(name+".dat"),index=archive.getDataForName("index.dat");
 if(data==null||index==null)throw new IOException("Missing "+name);
 ArchiveStream d=new ArchiveStream(data),i=new ArchiveStream(index);i.currentOffset=d.readUnsignedWord();
 int fullW=i.readUnsignedWord(),fullH=i.readUnsignedWord(),n=i.readUnsignedByte();int[] palette=new int[n];
 for(int k=1;k<n;k++)palette[k]=0xff000000|i.read3Bytes();
 int x=i.readUnsignedByte(),y=i.readUnsignedByte(),w=i.readUnsignedWord(),h=i.readUnsignedWord(),mode=i.readUnsignedByte();
 if(w<=0||h<=0||fullW>2048||fullH>2048||x+w>fullW||y+h>fullH||mode>1)throw new IOException("Invalid sprite "+name);
 int[] pixels=new int[fullW*fullH];
 for(int k=0;k<w*h;k++){int px=mode==0?k%w:k/h,py=mode==0?k/w:k%h;pixels[(y+py)*fullW+x+px]=palette[d.readUnsignedByte()];}
 return Bitmap.createBitmap(pixels,fullW,fullH,Bitmap.Config.ARGB_8888);
 }
}
