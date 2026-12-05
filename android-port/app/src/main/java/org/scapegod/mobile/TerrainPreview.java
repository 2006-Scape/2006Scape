package org.scapegod.mobile;
import android.content.Context;
import android.graphics.*;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
final class TerrainPreview {
 final Map<Integer,Integer> objectIndex=new HashMap<>(); final Map<Integer,List<Placement>> objects=new HashMap<>(); WorldMeshes meshes; final File dir; final Map<Integer,Integer> index=new HashMap<>(); final Map<Integer,int[][][]> regions=new HashMap<>(); final int[] colors; final Map<Integer,int[][][]> heights=new HashMap<>();
 TerrainPreview(Context c)throws IOException{
 dir=new File(c.getFilesDir(),"cache");
 try(RandomAccessFile dat=open("dat");RandomAccessFile idx=open("idx0")){
 Decompressor d=new Decompressor(dat,idx,1);
 byte[] map=new StreamLoader(d.decompress(5)).getDataForName("map_index");
 DataInputStream m=new DataInputStream(new ByteArrayInputStream(map));
 while(m.available()>=7){int key=m.readUnsignedShort();index.put(key,m.readUnsignedShort());objectIndex.put(key,m.readUnsignedShort());m.readUnsignedByte();}
 DataInputStream f=new DataInputStream(new ByteArrayInputStream(new StreamLoader(d.decompress(2)).getDataForName("flo.dat")));
 colors=new int[f.readUnsignedShort()+1];
 for(int i=1;i<colors.length;i++){colors[i]=0xff555555;for(;;){int op=f.readUnsignedByte();if(op==0)break;if(op==1)colors[i]=0xff000000|f.readUnsignedByte()<<16|f.readUnsignedByte()<<8|f.readUnsignedByte();else if(op==2)f.readUnsignedByte();else if(op==6){while(f.readUnsignedByte()!=10){}}else if(op==7){f.readUnsignedByte();f.readUnsignedByte();f.readUnsignedByte();}else if(op!=3&&op!=5)throw new IOException("Unknown floor opcode "+op);}}
 }}
 RandomAccessFile open(String ext)throws IOException{return new RandomAccessFile(new File(dir,"main_file_cache."+ext),"r");}
 int[][][] region(int rx,int ry)throws IOException{
 int key=(rx<<8)|ry;if(regions.containsKey(key))return regions.get(key);
 Integer id=index.get(key);if(id==null)return null;
 try(RandomAccessFile dat=open("dat");RandomAccessFile idx=open("idx4")){
 byte[] raw=new Decompressor(dat,idx,5).decompress(id);if(raw==null)return null;
 int[][][] tiles=new int[4][64][64], h=new int[4][64][64];
 try(DataInputStream in=new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(raw)))){
 for(int p=0;p<4;p++)for(int x=0;x<64;x++)for(int y=0;y<64;y++){
 int under=0,over=0;while(true){int op=in.readUnsignedByte();if(op==0){h[p][x][y]=p==0?noise(rx*64+x+0xe3b7b,ry*64+y+0x87cce)*8:h[p-1][x][y]+240;break;}if(op==1){int v=in.readUnsignedByte();if(v==1)v=0;h[p][x][y]=(p==0?0:h[p-1][x][y])+v*8;break;}if(op<=49)over=in.readUnsignedByte();else if(op>81)under=op-81;}
 int floor=over>0&&over<colors.length&&colors[over]!=0xffff00ff?over:under;tiles[p][x][y]=floor>0&&floor<colors.length?colors[floor]:0xff202020;
 }}
 if(regions.size()>=16){regions.clear();heights.clear();}heights.put(key,h);regions.put(key,tiles);return tiles;
 }}
 static int hash(int x,int y){int k=x+y*57;k=(k<<13)^k;return ((k*(k*k*15731+0xc0ae5)+0x5208dd0d)&0x7fffffff)>>19&255;}
 static int smooth(int x,int y){return (hash(x-1,y-1)+hash(x+1,y-1)+hash(x-1,y+1)+hash(x+1,y+1))/16+(hash(x-1,y)+hash(x+1,y)+hash(x,y-1)+hash(x,y+1))/8+hash(x,y)/4;}
 static int mix(int a,int b,int n,int scale){double t=(1-Math.cos(Math.PI*n/scale))/2;return (int)(a*(1-t)+b*t);}
 static int interp(int x,int y,int s){int a=x/s,b=y/s;return mix(mix(smooth(a,b),smooth(a+1,b),x&(s-1),s),mix(smooth(a,b+1),smooth(a+1,b+1),x&(s-1),s),y&(s-1),s);}
 static int noise(int x,int y){return Math.max(10,Math.min(60,(int)((interp(x+45365,y+0x16713,4)-128+((interp(x+10294,y+37821,2)-128)>>1)+((interp(x,y,1)-128)>>2))*0.3)+35));}
 int height(int x,int y,int p)throws IOException{region(x>>6,y>>6);int[][][] h=heights.get((x>>6<<8)|(y>>6));return h==null?0:h[p][x&63][y&63];}
 static final class Placement {int id,x,y,p,type,rot; Placement(int id,int x,int y,int p,int type,int rot){this.id=id;this.x=x;this.y=y;this.p=p;this.type=type;this.rot=rot;}}
 static int smart(DataInputStream in)throws IOException{in.mark(2);int a=in.readUnsignedByte();if(a<128)return a;in.reset();return in.readUnsignedShort()-32768;}
 List<Placement> placements(int rx,int ry)throws IOException{
 int key=(rx<<8)|ry;if(objects.containsKey(key))return objects.get(key);
 List<Placement> list=new ArrayList<>();Integer file=objectIndex.get(key);
 if(file!=null&&file!=65535)try(RandomAccessFile dat=open("dat");RandomAccessFile idx=open("idx4")){
 byte[] raw=new Decompressor(dat,idx,5).decompress(file);
 if(raw!=null)try(DataInputStream in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(new ByteArrayInputStream(raw))))){
 int id=-1;for(int delta;(delta=smart(in))!=0;){id+=delta;int pos=0;for(int step;(step=smart(in))!=0;){pos+=step-1;int info=in.readUnsignedByte();list.add(new Placement(id,rx*64+((pos>>6)&63),ry*64+(pos&63),pos>>12,info>>2,info&3));}}
 }}
 if(objects.size()>=16)objects.clear();objects.put(key,list);return list;
 }
 void drawObjects(Canvas c,Paint paint,int x,int y,int p,int n,int rotation,int base,float scale,float facing,int stride,int[] gear)throws IOException{
 List<Placement> visible=new ArrayList<>();
 for(int rx=(x-n)>>6;rx<=(x+n)>>6;rx++)for(int ry=(y-n)>>6;ry<=(y+n)>>6;ry++)for(Placement o:placements(rx,ry))if(o.p==p&&Math.abs(o.x-x)<=n&&Math.abs(o.y-y)<=n)visible.add(o);
 final int inv=(4-rotation)&3;
 visible.sort((a,b)->Integer.compare(rotX(b.x-x,b.y-y,inv)+rotY(b.x-x,b.y-y,inv),rotX(a.x-x,a.y-y,inv)+rotY(a.x-x,a.y-y,inv)));
 if(meshes==null)meshes=new WorldMeshes(this);List<WorldMeshes.Face> faces=new ArrayList<>();int rendered=0;
 for(Placement o:visible){if(meshes.append(faces,o,x,y,rotation,base,scale)){rendered++;continue;}int u=rotX(o.x-x,o.y-y,inv),v=rotY(o.x-x,o.y-y,inv);float[] projected=project(u,v,(height(o.x,o.y,p)-base)/128f,scale);float sx=projected[0],sy=projected[1];
 if(o.type<=3){int dir=(o.rot-rotation)&3;float dx=(dir==0||dir==2?1:-1)*scale*.65f,dy=(dir==0||dir==2?-1:1)*scale*.32f;paint.setColor(0xff91877a);Path wall=new Path();wall.moveTo(sx,sy);wall.lineTo(sx+dx,sy+dy);wall.lineTo(sx+dx,sy+dy-scale*1.4f);wall.lineTo(sx,sy-scale*1.4f);wall.close();c.drawPath(wall,paint);}
 else if(o.type>=9&&o.type<=21){paint.setColor(0xff72604a);c.drawRect(sx-scale*.23f,sy-scale*.8f,sx+scale*.23f,sy,paint);paint.setColor(0xffa49473);c.drawOval(sx-scale*.35f,sy-scale, sx+scale*.35f,sy-scale*.55f,paint);}
 else if(o.type==22){paint.setColor(0xffb8ad80);c.drawCircle(sx,sy,Math.max(1,scale*.12f),paint);}
 }
 List<WorldMeshes.Face> avatar=new ArrayList<>();boolean player=meshes.appendPlayer(avatar,rotation,scale,facing,stride,gear);faces.addAll(avatar);WorldMeshes.draw(c,paint,faces);paint.setColor(0xffffd45a);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.5f);c.drawOval(260-scale*.35f,175-scale*.17f,260+scale*.35f,175+scale*.17f,paint);paint.setStyle(Paint.Style.FILL);if(!player)c.drawCircle(260,175,4,paint);
 }
 Bitmap scene(int x,int y,int p,int radius,int rotation,float facing,int stride,int[] gear)throws IOException{
 int n=Math.min(radius,18),base=height(x,y,p);Bitmap b=Bitmap.createBitmap(520,350,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(0xff303b35);Paint paint=new Paint(1);float scale=280f/(Math.min(radius,18)+1);int loaded=0;
 for(int depth=2*n;depth>=-2*n;depth--)for(int u=-n;u<=n;u++){int v=depth-u;if(v< -n||v>n)continue;int wx=x+rotX(u,v,rotation),wy=y+rotY(u,v,rotation);int[][][] reg=region(wx>>6,wy>>6);if(reg==null)continue;loaded++;int col=reg[p][wx&63][wy&63];Path path=new Path();int[] du={0,1,1,0},dv={0,0,1,1};for(int k=0;k<4;k++){int a=u+du[k],z=v+dv[k];int h=height(x+rotX(a,z,rotation),y+rotY(a,z,rotation),p);float[] projected=project(a,z,(h-base)/128f,scale);float sx=projected[0],sy=projected[1];if(k==0)path.moveTo(sx,sy);else path.lineTo(sx,sy);}path.close();int shade=Math.max(65,Math.min(120,105+(height(wx+1,wy,p)-height(wx,wy,p))/4+(height(wx,wy+1,p)-height(wx,wy,p))/8));paint.setColor(Color.rgb(Math.min(255,Color.red(col)*shade/100),Math.min(255,Color.green(col)*shade/100),Math.min(255,Color.blue(col)*shade/100)));c.drawPath(path,paint);}
 if(loaded==0)throw new IOException("No terrain");drawObjects(c,paint,x,y,p,n,rotation,base,scale,facing,stride,gear);return b;
 }
 // Perspective projection shared by terrain, objects and avatar.
 static float[] project(float u,float v,float elevation,float scale){
  float depth=u+v-elevation*.65f;
  float factor=1f/Math.max(.35f,1f+depth*scale/850f);
  return new float[]{260+(u-v)*scale*.65f*factor,175-((u+v)*scale*.32f+elevation*scale)*factor,depth};
 }
 static int rotX(int u,int v,int r){switch(r&3){case 1:return -v;case 2:return -u;case 3:return v;default:return u;}}
 static int rotY(int u,int v,int r){switch(r&3){case 1:return u;case 2:return -v;case 3:return -u;default:return v;}}
 Bitmap map(int x,int y,int plane,int radius)throws IOException{
 int n=radius*2+1;int[] pixels=new int[n*n];int loaded=0;
 for(int j=0;j<n;j++)for(int i=0;i<n;i++){int wx=x+i-radius,wy=y+radius-j;int[][][] r=region(wx>>6,wy>>6);if(r!=null){pixels[j*n+i]=r[plane][wx&63][wy&63];loaded++;}else pixels[j*n+i]=0xff181818;}
 if(loaded==0)throw new IOException("No cached terrain for this position");
 return Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888);
 }
}
