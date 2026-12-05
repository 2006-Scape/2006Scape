package org.scapegod.mobile;
import android.graphics.*;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
final class ItemIcons {
 static class R {byte[] b;int p;R(byte[] b,int p){this.b=b;this.p=p;}int u(){return b[p++]&255;}int w(){return u()*256+u();}int s(){return (short)w();}int smart(){return (b[p]&255)<128?u()-64:w()-49152;}void str(){while(u()!=10){}}}
 static class Mesh {int[][] v,f;int[] col,material;}
 final Map<Integer,Integer> textureColors=new HashMap<>();
 final CacheMap terrain;
 final StreamLoader textures;
 final Map<Integer,Mesh> models=new LinkedHashMap<Integer,Mesh>(128,.75f,true){
  protected boolean removeEldestEntry(Map.Entry<Integer,Mesh> entry){return size()>256;}
 };
 ItemIcons(CacheMap terrain)throws IOException{
  this.terrain=terrain;
  try(RandomAccessFile data=terrain.open("dat");RandomAccessFile index=terrain.open("idx0")){
   textures=new StreamLoader(new Decompressor(data,index,1).decompress(6));
  }
 }
 Mesh model(int id){if(models.containsKey(id))return models.get(id);Mesh m=null;try(RandomAccessFile dat=terrain.open("dat");RandomAccessFile idx=terrain.open("idx1")){byte[] raw=new Decompressor(dat,idx,2).decompress(id);if(raw!=null){ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=new GZIPInputStream(new ByteArrayInputStream(raw))){byte[] buf=new byte[4096];for(int n;(n=in.read(buf))!=-1;){out.write(buf,0,n);if(out.size()>2000000)throw new IOException("model too large");}}m=decode(out.toByteArray());}}catch(IOException|RuntimeException e){}models.put(id,m);return m;}
 static Mesh decode(byte[] b){R h=new R(b,b.length-18);int nv=h.w(),nf=h.w(),nt=h.u(),render=h.u(),priority=h.u(),alpha=h.u(),skin=h.u(),vs=h.u(),xl=h.w(),yl=h.w(),zl=h.w(),il=h.w();if(nv>12000||nf>24000)throw new IllegalArgumentException();int p=nv+nf+(priority==255?nf:0)+(skin==1?nf:0)+(render==1?nf:0)+(vs==1?nv:0)+(alpha==1?nf:0);int indices=p,colors=p+il,x=colors+nf*2+nt*6;if(x+xl+yl+zl!=b.length-18)throw new IllegalArgumentException();R flags=new R(b,0),rx=new R(b,x),ry=new R(b,x+xl),rz=new R(b,x+xl+yl),types=new R(b,nv),ix=new R(b,indices),co=new R(b,colors);Mesh m=new Mesh();m.v=new int[nv][3];m.f=new int[nf][3];m.col=new int[nf];m.material=new int[nf];R modes=new R(b,nv+nf+(priority==255?nf:0)+(skin==1?nf:0));int a=0,c=0,d=0;for(int i=0;i<nv;i++){int f=flags.u();if((f&1)!=0)a+=rx.smart();if((f&2)!=0)c+=ry.smart();if((f&4)!=0)d+=rz.smart();m.v[i]=new int[]{a,c,d};}a=c=d=0;int last=0;for(int i=0;i<nf;i++){switch(types.u()){case 1:a=last+ix.smart();c=a+ix.smart();d=c+ix.smart();break;case 2:c=d;d=last+ix.smart();break;case 3:a=d;d=last+ix.smart();break;case 4:int t=a;a=c;c=t;d=last+ix.smart();break;default:throw new IllegalArgumentException();}last=d;if(Math.min(a,Math.min(c,d))<0||Math.max(a,Math.max(c,d))>=nv)throw new IllegalArgumentException();m.f[i]=new int[]{a,c,d};m.col[i]=co.w();m.material[i]=render==1?modes.u():0;}return m;}
 static class Face {float[] x,y;float depth;int color;Face(float[] x,float[] y,float depth,int color){this.x=x;this.y=y;this.depth=depth;this.color=color;}}
 int textureColor(int id){if(textureColors.containsKey(id))return textureColors.get(id);int result=0xff968d79;try{R data=new R(textures.getDataForName(id+".dat"),0);R index=new R(textures.getDataForName("index.dat"),data.w());index.w();index.w();int n=index.u();int[] pal=new int[n];for(int i=1;i<n;i++)pal[i]=(index.u()<<16)|(index.u()<<8)|index.u();index.u();index.u();int w=index.w(),h=index.w();index.u();long r=0,g=0,b=0,count=0;for(int i=0;i<w*h;i++){int k=data.u();if(k==0)continue;int c=pal[k];r+=(c>>16)&255;g+=(c>>8)&255;b+=c&255;count++;}if(count>0)result=Color.rgb((int)(r/count),(int)(g/count),(int)(b/count));}catch(RuntimeException e){}textureColors.put(id,result);return result;}
 static int shadeRgb(int c,float s){return Color.rgb(Math.min(255,(int)(Color.red(c)*s)),Math.min(255,(int)(Color.green(c)*s)),Math.min(255,(int)(Color.blue(c)*s)));}
 static float light(int[] a,int[] b,int[] c){double ux=b[0]-a[0],uy=b[1]-a[1],uz=b[2]-a[2],vx=c[0]-a[0],vy=c[1]-a[1],vz=c[2]-a[2];double nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx,len=Math.sqrt(nx*nx+ny*ny+nz*nz);return len==0?1f:(float)(.78+.32*Math.abs((nx*.35-ny*.85+nz*.39)/len));}
 static int color(int h,float shade){float hue=((h>>10)&63)/64f,s=((h>>7)&7)/8f,l=(h&127)/127f;float v=l+s*Math.min(l,1-l);return Color.HSVToColor(new float[]{hue*360,v==0?0:2*(1-l/v),Math.min(1,(float)Math.pow(v,.85)*shade)});}
 Bitmap itemIcon(int id){Mesh m=model(id);if(m==null||m.v.length==0)return null;float[][] v=new float[m.v.length][3];float minX=Float.MAX_VALUE,minY=minX,maxX=-minX,maxY=-minX;for(int i=0;i<v.length;i++){int[] a=m.v[i];float x=(a[0]-a[2])*.707f,y=a[1]*.87f+(a[0]+a[2])*.35f;v[i]=new float[]{x,y,(a[0]+a[2])*.61f-a[1]*.5f};minX=Math.min(minX,x);maxX=Math.max(maxX,x);minY=Math.min(minY,y);maxY=Math.max(maxY,y);}float scale=28f/Math.max(1,Math.max(maxX-minX,maxY-minY));for(float[] a:v){a[0]=16+(a[0]-(minX+maxX)/2)*scale;a[1]=16+(a[1]-(minY+maxY)/2)*scale;}List<Face> faces=new ArrayList<>();for(int i=0;i<m.f.length;i++){int[] f=m.f[i];float[] a=v[f[0]],b=v[f[1]],c=v[f[2]];float l=light(m.v[f[0]],m.v[f[1]],m.v[f[2]]);faces.add(new Face(new float[]{a[0],b[0],c[0]},new float[]{a[1],b[1],c[1]},(a[2]+b[2]+c[2])/3,(m.material[i]&2)!=0?shadeRgb(textureColor(m.col[i]),l):color(m.col[i],l)));}Bitmap out=Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888);draw(new Canvas(out),new Paint(Paint.ANTI_ALIAS_FLAG),faces);return out;}
 static void draw(Canvas canvas,Paint paint,List<Face> faces){
  faces.sort((a,b)->Float.compare(b.depth,a.depth));
  Path path=new Path();
  for(Face face:faces){
   path.rewind();
   path.moveTo(face.x[0],face.y[0]);
   path.lineTo(face.x[1],face.y[1]);
   path.lineTo(face.x[2],face.y[2]);
   path.close();
   paint.setColor(face.color);
   canvas.drawPath(path,paint);
  }
 }
}
