package org.scapegod.mobile;
final class WorldState {
 int baseX=-1,baseY=-1,x=-1,y=-1,plane=-1;
 int[] inv=new int[28], invQty=new int[28], equip=new int[14], equipQty=new int[14]; boolean invReady,equipReady;
 int[] levels=new int[25];
 static int u(byte[] a,int i){return a[i]&255;}
 static final int[] DX={-1,0,1,-1,1,-1,0,1},DY={1,1,1,0,0,-1,-1,-1};
 void step(int dir){if(x>=0){x+=DX[dir];y+=DY[dir];}}
 void packet(int op,byte[] a){
 if(op==53||op==34||op==72)items(op,a);
 if(op==73&&a.length==4){int bx=(((u(a,0)<<8)|((u(a,1)-128)&255))-6)*8,by=(((u(a,2)<<8)|u(a,3))-6)*8;if(baseX>=0&&x>=0){x+=baseX-bx;y+=baseY-by;}baseX=bx;baseY=by;}
 if(op==134&&a.length==6&&u(a,0)<levels.length)levels[u(a,0)]=u(a,5);
 if(op==81&&a.length>0){Bits b=new Bits(a);if(b.read(1)==0)return;int type=b.read(2);if(type==1&&b.remaining()>=4)step(b.read(3));if(type==2&&b.remaining()>=7){step(b.read(3));step(b.read(3));}if(type==3&&b.remaining()>=18){plane=b.read(2);b.read(2);y=b.read(7);x=b.read(7);}}
 }
 String summary(){return "Region "+baseX+","+baseY+" | Player "+(baseX>=0&&x>=0?(baseX+x)+","+(baseY+y):"waiting")+" | Plane "+plane+" | HP "+levels[3]+" | Levels "+levelString()+" | Inventory "+slots(inv,invQty,invReady)+" | Equipment "+slots(equip,equipQty,equipReady);}
 static String slots(int[] ids,int[] qty,boolean ready){if(!ready)return "pending";StringBuilder s=new StringBuilder();for(int i=0;i<ids.length;i++){if(i>0)s.append(",");s.append(ids[i]-1).append(":").append(qty[i]);}return s.toString();}
 void items(int op,byte[] a){if(a.length<2)return;int id=op==72?u(a,0)|(u(a,1)<<8):(u(a,0)<<8)|u(a,1);if(id!=3214&&id!=1688)return;int[] ids=id==3214?inv:equip,qty=id==3214?invQty:equipQty;int[] ii=ids.clone(),qq=qty.clone();int p=2;try{if(op==72){java.util.Arrays.fill(ii,0);java.util.Arrays.fill(qq,0);}else if(op==53){int n=(u(a,p++)<<8)|u(a,p++);java.util.Arrays.fill(ii,0);java.util.Arrays.fill(qq,0);for(int i=0;i<n;i++){int q=u(a,p++);if(q==255){q=(u(a,p+1)<<24)|(u(a,p)<<16)|(u(a,p+3)<<8)|u(a,p+2);p+=4;}int item=((u(a,p)-128)&255)|(u(a,p+1)<<8);p+=2;if(i<ii.length){ii[i]=item;qq[i]=q;}}}else{while(p<a.length){int i=u(a,p++);if(i>=128)i=((i<<8)|u(a,p++))-32768;int item=(u(a,p++)<<8)|u(a,p++);int q=u(a,p++);if(q==255){q=(u(a,p)<<24)|(u(a,p+1)<<16)|(u(a,p+2)<<8)|u(a,p+3);p+=4;}if(i<ii.length){ii[i]=item;qq[i]=q;}}}if(p!=a.length)return;System.arraycopy(ii,0,ids,0,ids.length);System.arraycopy(qq,0,qty,0,qty.length);if(id==3214)invReady=true;else equipReady=true;}catch(IndexOutOfBoundsException ignored){}}
 String levelString(){StringBuilder b=new StringBuilder();for(int i=0;i<levels.length;i++){if(i>0)b.append(",");b.append(levels[i]);}return b.toString();}
 static final class Bits{final byte[] a;int p;Bits(byte[] a){this.a=a;}int remaining(){return a.length*8-p;}int read(int n){if(n>remaining())throw new IllegalArgumentException("Short bit packet");int v=0;while(n-->0){v=(v<<1)|((a[p>>3]>>(7-(p&7)))&1);p++;}return v;}}
}
