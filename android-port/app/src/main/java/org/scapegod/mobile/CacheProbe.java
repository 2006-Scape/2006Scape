package org.scapegod.mobile;
import android.content.Context;
import java.io.*;
public final class CacheProbe {
 public static String inspect(Context c) throws IOException {
 File dir=new File(c.getFilesDir(),"cache"); if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cache directory");
 for(String ext:new String[]{"dat","idx0","idx1","idx2","idx3","idx4"}){String name="main_file_cache."+ext;File f=new File(dir,name);try(InputStream in=c.getAssets().open("cache/"+name);OutputStream out=new FileOutputStream(f)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}}
 StringBuilder result=new StringBuilder();
 try(RandomAccessFile data=new RandomAccessFile(new File(dir,"main_file_cache.dat"),"r")){
 for(int i=0;i<5;i++){try(RandomAccessFile idx=new RandomAccessFile(new File(dir,"main_file_cache.idx"+i),"r")){
 Decompressor reader=new Decompressor(data,idx,i+1);int count=0;long bytes=0;
 for(int id=0;id<idx.length()/6;id++){byte[] entry=reader.decompress(id);if(entry!=null&&entry.length>0){count++;bytes+=entry.length;}}
 result.append("Index ").append(i).append(": ").append(count).append(" entries, ").append(bytes).append(" bytes\n");
 }}}
 return result.toString();
 }
}
