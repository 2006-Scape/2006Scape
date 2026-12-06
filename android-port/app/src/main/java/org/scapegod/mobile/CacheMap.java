package org.scapegod.mobile;
import android.content.Context;
import android.graphics.*;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
final class CacheMap {
 final File dir; final Map<Integer,Integer> index=new HashMap<>(); final Map<Integer,int[][][]> regions=new HashMap<>(); final int[] colors;
 CacheMap(Context c)throws IOException{this(new File(c.getFilesDir(),"cache"));}
 CacheMap(File directory)throws IOException{
 dir=directory;
 try(RandomAccessFile dat=open("dat");RandomAccessFile idx=open("idx0")){
 Decompressor d=new Decompressor(dat,idx,1);
 byte[] map=new StreamLoader(d.decompress(5)).getDataForName("map_index");
 DataInputStream m=new DataInputStream(new ByteArrayInputStream(map));
 while(m.available()>=7){int key=m.readUnsignedShort();index.put(key,m.readUnsignedShort());m.readUnsignedShort();m.readUnsignedByte();}
 DataInputStream f=new DataInputStream(new ByteArrayInputStream(new StreamLoader(d.decompress(2)).getDataForName("flo.dat")));
 colors=new int[f.readUnsignedShort()+1];
 for(int i=1;i<colors.length;i++){colors[i]=0xff555555;for(;;){int op=f.readUnsignedByte();if(op==0)break;if(op==1)colors[i]=0xff000000|f.readUnsignedByte()<<16|f.readUnsignedByte()<<8|f.readUnsignedByte();else if(op==2)f.readUnsignedByte();else if(op==6){while(f.readUnsignedByte()!=10){}}else if(op==7){f.readUnsignedByte();f.readUnsignedByte();f.readUnsignedByte();}else if(op!=3&&op!=5)throw new IOException("Unknown floor opcode "+op);}}
 }}
 java.util.List<WorldAtlas.Destination> destinations(){return WorldAtlas.destinations(index.keySet());}
 Bitmap preview(WorldAtlas.Destination destination,int plane)throws IOException{
 int[][][] tiles=region(destination.x>>6,destination.y>>6);
 if(tiles==null)throw new IOException("Terrain missing from the cache");
 int[] pixels=new int[64*64];
 for(int y=0;y<64;y++)for(int x=0;x<64;x++)pixels[y*64+x]=tiles[plane][x][63-y];
 return Bitmap.createBitmap(pixels,64,64,Bitmap.Config.ARGB_8888);
 }
 RandomAccessFile open(String ext)throws IOException{return new RandomAccessFile(new File(dir,"main_file_cache."+ext),"r");}
 int[][][] region(int rx,int ry)throws IOException{
 int key=(rx<<8)|ry;if(regions.containsKey(key))return regions.get(key);
 Integer id=index.get(key);if(id==null)return null;
 try(RandomAccessFile dat=open("dat");RandomAccessFile idx=open("idx4")){
 byte[] raw=new Decompressor(dat,idx,5).decompress(id);if(raw==null)return null;
 int[][][] tiles=new int[4][64][64];
 try(DataInputStream in=new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(raw)))){
 for(int p=0;p<4;p++)for(int x=0;x<64;x++)for(int y=0;y<64;y++){
 int under=0,over=0;while(true){int op=in.readUnsignedByte();if(op==0)break;if(op==1){in.readUnsignedByte();break;}if(op<=49)over=in.readUnsignedByte();else if(op>81)under=op-81;}
 int floor=over>0&&over<colors.length&&colors[over]!=0xffff00ff?over:under;tiles[p][x][y]=floor>0&&floor<colors.length?colors[floor]:0xff202020;
 }}
 if(regions.size()>=16)regions.clear();regions.put(key,tiles);return tiles;
 }}
 Bitmap map(int x,int y,int plane,int radius)throws IOException{
 int n=radius*2+1;int[] pixels=new int[n*n];int loaded=0;
 for(int j=0;j<n;j++)for(int i=0;i<n;i++){int wx=x+i-radius,wy=y+radius-j;int[][][] r=region(wx>>6,wy>>6);if(r!=null){pixels[j*n+i]=r[plane][wx&63][wy&63];loaded++;}else pixels[j*n+i]=0xff181818;}
 if(loaded==0)throw new IOException("No cached terrain for this position");
 return Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888);
 }
}
