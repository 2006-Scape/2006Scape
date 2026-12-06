package org.scapegod.mobile;
final class WorldState {
 int baseX=-1,baseY=-1,x=-1,y=-1,plane=-1;
 int[] inv=new int[28], invQty=new int[28], equip=new int[14], equipQty=new int[14]; boolean invReady,equipReady;
 final LiveWorld live=new LiveWorld();
 final ServerUi widgets=new ServerUi();
 private LiveWorld.Entity local=new LiveWorld.Entity(LiveWorld.PLAYER,-1);
 int[] levels=new int[25];
 static int u(byte[] a,int i){return a[i]&255;}
 static final int[] DX={-1,0,1,-1,1,-1,0,1},DY={1,1,1,0,0,-1,-1,-1};
 void step(int dir){if(x>=0){x+=DX[dir];y+=DY[dir];}}
 void packet(int op,byte[] a){
 if(op==53||op==34||op==72)items(op,a);
 if(op==73&&a.length==4){int bx=(((u(a,0)<<8)|((u(a,1)-128)&255))-6)*8,by=(((u(a,2)<<8)|u(a,3))-6)*8;if(baseX>=0&&x>=0){x+=baseX-bx;y+=baseY-by;}baseX=bx;baseY=by;live.region(bx,by);}
 if(op==134&&a.length==6&&u(a,0)<levels.length)levels[u(a,0)]=u(a,5);
 try {
 if(op==81&&a.length>0)updateMovement(a);
 else if(op==65&&x>=0&&baseX>=0)live.npcs(a,baseX+x,baseY+y);
 else live.packet(op,a,baseX,baseY,plane);
 }catch(IndexOutOfBoundsException|IllegalArgumentException invalid){
 // Preserve the current world when a delta is malformed.
 }
 }
 Actor actor(){return new Actor(local.appearance,local.motion,local.animation,local.delay,local.revision,live.snapshot(),local.copy(),widgets.snapshot(),levels.clone());}
 static final class Actor {
 final PlayerAppearance appearance;
 final int motion,animation,delay,revision;
 final LiveWorld.Snapshot world;
 final LiveWorld.Entity local;
 final ServerUi.Snapshot widgets;
 final int[] skills;
 Actor(PlayerAppearance appearance,int motion,int animation,int delay,int revision){
 this(appearance,motion,animation,delay,revision,null,null,null,new int[0]);
 }
 Actor(PlayerAppearance appearance,int motion,int animation,int delay,int revision,LiveWorld.Snapshot world,LiveWorld.Entity local){
 this(appearance,motion,animation,delay,revision,world,local,null,new int[0]);
 }
 Actor(PlayerAppearance appearance,int motion,int animation,int delay,int revision,LiveWorld.Snapshot world,LiveWorld.Entity local,ServerUi.Snapshot widgets,int[] skills){
 this.widgets=widgets;this.skills=skills;
 this.appearance=appearance;this.motion=motion;this.animation=animation;this.delay=delay;this.revision=revision;
 this.world=world;this.local=local;
 }
 }
 private void updateMovement(byte[] data){
 Bits bits=new Bits(data);
 LiveWorld.Entity next=local.copy();
 next.motion=0;
 boolean update=false;
 if(bits.read(1)==1){
 int type=bits.read(2);
 update=type==0;
 // Original Entity.moveInDir/setPos cancel movement-interruptible actions before movement.
 if(type!=0)next.cancelMovementInterruptibleSequence();
 if(type==1||type==2){
 next.motion=type;
 next.x=baseX+x;next.y=baseY+y;
 for(int i=0;i<type;i++){int dir=bits.read(3);if(x>=0){next.move(dir);step(dir);}}
 update=bits.read(1)==1;
 }
 else if(type==3){
 plane=bits.read(2);boolean discard=bits.read(1)==1;update=bits.read(1)==1;
 y=bits.read(7);x=bits.read(7);
 int tx=baseX+x,ty=baseY+y;
 if(!discard&&Math.abs(tx-next.x)<=8&&Math.abs(ty-next.y)<=8){
 if(next.smallXYIndex==0){next.smallX[0]=next.x;next.smallY[0]=next.y;}
 if(next.smallXYIndex<9)next.smallXYIndex++;
 for(int i=next.smallXYIndex;i>0;i--){next.smallX[i]=next.smallX[i-1];next.smallY[i]=next.smallY[i-1];next.runningSteps[i]=next.runningSteps[i-1];}
 }else next.smallXYIndex=0;
 next.smallX[0]=tx;next.smallY[0]=ty;next.runningSteps[0]=false;next.movementRevision++;
 }
 }
 next.x=baseX+x;
 next.y=baseY+y;
 local=next.copy();
 live.players(bits,next,update,next.x,next.y);
 local=next;
 }

 boolean running(){return live.config(173)==1;}
 boolean accepts(WorldAction action){
 if(action.opcode==WorldAction.BUTTON)return action.id>=0&&action.id/1000<=255&&action.id%1000<=255;
 if(action.plane!=plane||baseX<0||baseY<0||x<0||y<0)return false;
 if(action.opcode==236 && Math.max(Math.abs(action.x-(baseX+x)),Math.abs(action.y-(baseY+y)))>25)
     return false; // PickupItem applies this same distance limit.
 return live.contains(action);
 }
 String summary(){return "Region "+baseX+","+baseY+" | Player "+(baseX>=0&&x>=0?(baseX+x)+","+(baseY+y):"waiting")+" | Plane "+plane+" | HP "+levels[3]+" | Levels "+levelString()+" | Inventory "+slots(inv,invQty,invReady)+" | Equipment "+slots(equip,equipQty,equipReady);}
 static String slots(int[] ids,int[] qty,boolean ready){if(!ready)return "pending";StringBuilder s=new StringBuilder();for(int i=0;i<ids.length;i++){if(i>0)s.append(",");s.append(ids[i]-1).append(":").append(qty[i]);}return s.toString();}
 void items(int op,byte[] a){if(a.length<2)return;int id=op==72?u(a,0)|(u(a,1)<<8):(u(a,0)<<8)|u(a,1);if(id!=3214&&id!=1688)return;int[] ids=id==3214?inv:equip,qty=id==3214?invQty:equipQty;int[] ii=ids.clone(),qq=qty.clone();int p=2;try{if(op==72){java.util.Arrays.fill(ii,0);java.util.Arrays.fill(qq,0);}else if(op==53){int n=(u(a,p++)<<8)|u(a,p++);java.util.Arrays.fill(ii,0);java.util.Arrays.fill(qq,0);for(int i=0;i<n;i++){int q=u(a,p++);if(q==255){q=(u(a,p+1)<<24)|(u(a,p)<<16)|(u(a,p+3)<<8)|u(a,p+2);p+=4;}int item=((u(a,p)-128)&255)|(u(a,p+1)<<8);p+=2;if(i<ii.length){ii[i]=item;qq[i]=q;}}}else{while(p<a.length){int i=u(a,p++);if(i>=128)i=((i<<8)|u(a,p++))-32768;int item=(u(a,p++)<<8)|u(a,p++);int q=u(a,p++);if(q==255){q=(u(a,p)<<24)|(u(a,p+1)<<16)|(u(a,p+2)<<8)|u(a,p+3);p+=4;}if(i<ii.length){ii[i]=item;qq[i]=q;}}}if(p!=a.length)return;System.arraycopy(ii,0,ids,0,ids.length);System.arraycopy(qq,0,qty,0,qty.length);if(id==3214)invReady=true;else equipReady=true;}catch(IndexOutOfBoundsException ignored){}}
 String levelString(){StringBuilder b=new StringBuilder();for(int i=0;i<levels.length;i++){if(i>0)b.append(",");b.append(levels[i]);}return b.toString();}
 static final class Bits{final byte[] a;int p;Bits(byte[] a){this.a=a;}int remaining(){return a.length*8-p;}int read(int n){if(n>remaining())throw new IllegalArgumentException("Short bit packet");int v=0;while(n-->0){v=(v<<1)|((a[p>>3]>>(7-(p&7)))&1);p++;}return v;}}
}
