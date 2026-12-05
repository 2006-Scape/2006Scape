package org.scapegod.mobile;
final class WorldState {
 int baseX=-1,baseY=-1,x=-1,y=-1,plane=-1;
 int[] levels=new int[25];
 static int u(byte[] a,int i){return a[i]&255;}
 static final int[] DX={-1,0,1,-1,1,-1,0,1},DY={1,1,1,0,0,-1,-1,-1};
 void step(int dir){if(x>=0){x+=DX[dir];y+=DY[dir];}}
 void packet(int op,byte[] a){
 if(op==73&&a.length==4){int bx=(((u(a,0)<<8)|((u(a,1)-128)&255))-6)*8,by=(((u(a,2)<<8)|u(a,3))-6)*8;if(baseX>=0&&x>=0){x+=baseX-bx;y+=baseY-by;}baseX=bx;baseY=by;}
 if(op==134&&a.length==6&&u(a,0)<levels.length)levels[u(a,0)]=u(a,5);
 if(op==81&&a.length>0){Bits b=new Bits(a);if(b.read(1)==0)return;int type=b.read(2);if(type==1&&b.remaining()>=4)step(b.read(3));if(type==2&&b.remaining()>=7){step(b.read(3));step(b.read(3));}if(type==3&&b.remaining()>=18){plane=b.read(2);b.read(2);y=b.read(7);x=b.read(7);}}
 }
 String summary(){return "Region "+baseX+","+baseY+" | Player "+(baseX>=0&&x>=0?(baseX+x)+","+(baseY+y):"waiting")+" | Plane "+plane+" | HP "+levels[3]+" | Levels "+levelString();}
 String levelString(){StringBuilder b=new StringBuilder();for(int i=0;i<levels.length;i++){if(i>0)b.append(",");b.append(levels[i]);}return b.toString();}
 static final class Bits{final byte[] a;int p;Bits(byte[] a){this.a=a;}int remaining(){return a.length*8-p;}int read(int n){if(n>remaining())throw new IllegalArgumentException("Short bit packet");int v=0;while(n-->0){v=(v<<1)|((a[p>>3]>>(7-(p&7)))&1);p++;}return v;}}
}
