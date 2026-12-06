package org.scapegod.mobile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Decodes the 317 world deltas on the socket thread. Scene snapshots cross threads. */
final class LiveWorld {
    static final int NPC = 1, PLAYER = 2, OBJECT = 3, LOOT = 4;
    static final int[] OBJECT_GROUP = {0,0,0,0,1,1,1,1,1,2,2,2,2,2,2,2,2,2,2,2,2,2,3};

    static final class Entity {
        final int index, kind;
        int id, x, y, direction, motion, animation = -1, delay, revision, damage, hp, maxHp, hitRevision;
        int hitType, target=-1;
        final int[] hitArray=new int[4],hitMarkTypes=new int[4];
        final long[] hitsLoopCycle=new long[4];
        long healthUntil;

        String overheadText="";
        int overheadRevision,overheadColor,overheadEffect;
        int graphic=-1,graphicHeight,graphicDelay,graphicRevision;
        long graphicReceived;
        PlayerAppearance appearance;
        final int[] smallX = new int[10], smallY = new int[10];
        final boolean[] runningSteps = new boolean[10];
        int smallXYIndex, movementRevision;

        Entity(int kind, int index) {
            this.kind = kind;
            this.index = index;
        }

        Entity copy() {
            Entity copy = new Entity(kind, index);
            copy.id=id; copy.x=x; copy.y=y; copy.direction=direction; copy.motion=motion;
            System.arraycopy(smallX,0,copy.smallX,0,10);
            System.arraycopy(smallY,0,copy.smallY,0,10);
            System.arraycopy(runningSteps,0,copy.runningSteps,0,10);
            copy.smallXYIndex=smallXYIndex; copy.movementRevision=movementRevision;
            copy.sequenceReceived=sequenceReceived;
            copy.repeatResetElapsed=repeatResetElapsed; copy.repeatRevision=repeatRevision;
            copy.animation=animation; copy.delay=delay; copy.revision=revision; copy.appearance=appearance;
            copy.hitType=hitType;copy.target=target;copy.overheadText=overheadText;copy.overheadRevision=overheadRevision;copy.overheadColor=overheadColor;copy.overheadEffect=overheadEffect;
            copy.damage=damage; copy.hp=hp; copy.maxHp=maxHp; copy.hitRevision=hitRevision;
            System.arraycopy(hitArray,0,copy.hitArray,0,4);
            System.arraycopy(hitMarkTypes,0,copy.hitMarkTypes,0,4);
            System.arraycopy(hitsLoopCycle,0,copy.hitsLoopCycle,0,4);
            copy.healthUntil=healthUntil;
            copy.graphic=graphic;copy.graphicHeight=graphicHeight;copy.graphicDelay=graphicDelay;
            copy.graphicRevision=graphicRevision;copy.graphicReceived=graphicReceived;
            return copy;
        }

        void cancelMovementInterruptibleSequence() {
            Animation[] sequences = Animation.anims;
            if (sequences != null && animation >= 0 && animation < sequences.length
                    && sequences[animation] != null && sequences[animation].anInt364 == 1) {
                sequence(65535, 0);
            }
        }

        void move(int direction) {
            cancelMovementInterruptibleSequence();
            this.direction = direction;
            if (smallXYIndex == 0) { smallX[0]=x; smallY[0]=y; }
            x += WorldState.DX[direction];
            y += WorldState.DY[direction];
            if (smallXYIndex < 9) smallXYIndex++;
            for (int i=smallXYIndex;i>0;i--) {
                smallX[i]=smallX[i-1]; smallY[i]=smallY[i-1]; runningSteps[i]=runningSteps[i-1];
            }
            smallX[0]=x; smallY[0]=y; runningSteps[0]=motion==2;
            movementRevision++;
        }

        private long sequenceReceived;
        int repeatResetElapsed = -1, repeatRevision;
        void sequence(int id, int delay) {
            int next = id == 65535 ? -1 : id;
            Animation[] sequences = Animation.anims;
            long now = System.nanoTime();
            if (sequences != null && animation >= 0 && animation < sequences.length
                    && sequences[animation] != null) {
                int elapsed = (int)Math.min(Integer.MAX_VALUE,
                        Math.max(0L, (now - sequenceReceived) / 20_000_000L)) - this.delay;
                boolean active = elapsed < 0 || OriginalScene.actionFrameAt(animation, elapsed, repeatResetElapsed) != -1;
                if (active && next >= 0 && next < sequences.length && sequences[next] != null) {
                    if (next == animation) {
                        int mode = sequences[next].anInt365;
                        if (mode == 0) return;
                        if (mode == 2) {
                            repeatResetElapsed = Math.max(0, elapsed);
                            repeatRevision++;
                            return;
                        }
                    } else if (sequences[next].anInt359 < sequences[animation].anInt359) {
                        return;
                    }
                }
            }
            animation = next;
            this.delay = delay;
            sequenceReceived = now;
            repeatResetElapsed = -1;
            revision++;
        }

        void graphic(int id,int packed){
            graphic=id==65535?-1:id;
            graphicHeight=packed>>>16;
            graphicReceived=System.nanoTime();
            graphicDelay=packed&65535;
            graphicRevision++;
        }

        void hit(int amount, int current, int maximum) {
            long cycle=System.nanoTime()/20_000_000L;
            for(int i=0;i<4;i++){
                if(hitsLoopCycle[i]<=cycle){hitArray[i]=amount;hitMarkTypes[i]=hitType;hitsLoopCycle[i]=cycle+70;break;}
            }
            healthUntil=cycle+300;
            damage = amount;
            hp = current;
            maxHp = maximum;
            hitRevision++;
        }
    }

    static final class TileEntity {
        final int id, x, y, plane, type, rotation, quantity;
        TileEntity(int id, int x, int y, int plane, int type, int rotation, int quantity) {
            this.id=id; this.x=x; this.y=y; this.plane=plane;
            this.type=type; this.rotation=rotation; this.quantity=quantity;
        }
    }

    static final class Projectile {
        final int x,y,endX,endY,plane,target,id,startHeight,endHeight,delay,duration,slope,offset;
        final long received=System.nanoTime();
        Projectile(int x,int y,int endX,int endY,int plane,int target,int id,int startHeight,int endHeight,int delay,int duration,int slope,int offset){
            this.x=x;this.y=y;this.endX=endX;this.endY=endY;this.plane=plane;this.target=target;this.id=id;
            this.startHeight=startHeight;this.endHeight=endHeight;this.delay=delay;this.duration=duration;this.slope=slope;this.offset=offset;
        }
    }

    static final class GroundGraphic {
        final int x,y,plane,id,height,delay;
        final long received=System.nanoTime();
        GroundGraphic(int x,int y,int plane,int id,int height,int delay){
            this.x=x;this.y=y;this.plane=plane;this.id=id;this.height=height;this.delay=delay;
        }
    }
    static final class Snapshot {
        List<GroundGraphic> graphics=java.util.Collections.emptyList();
        List<Projectile> projectiles=java.util.Collections.emptyList();
        final List<Entity> entities;
        final List<TileEntity> objects, items;
        final Map<Integer,Integer> settings;
        final Map<Integer,String> labels;
        final int objectRevision;
        int localPlayerIndex=-1;
        Snapshot(List<Entity> entities, List<TileEntity> objects, List<TileEntity> items,
                 Map<Integer,Integer> settings, Map<Integer,String> labels, int objectRevision) {
            this.entities=entities; this.objects=objects; this.items=items;
            this.settings=settings; this.labels=labels; this.objectRevision=objectRevision;
        }
    }

    private Map<Integer,Entity> npcs = new LinkedHashMap<>(), players = new LinkedHashMap<>();
    private final Map<Long,TileEntity> objects = new LinkedHashMap<>();
    private final List<TileEntity> items = new ArrayList<>();
    private final List<Projectile> projectiles=new ArrayList<>();
    private final List<GroundGraphic> graphics=new ArrayList<>();
    private final Map<Integer,Integer> settings = new LinkedHashMap<>();
    private final Map<Integer,String> labels = new LinkedHashMap<>();
    private int zoneX, zoneY, objectRevision, localIndex = -1;
    final List<int[]> areaSounds=new ArrayList<>();

    int config(int id){return settings.getOrDefault(id,0);}

    Snapshot snapshot() {
        List<Entity> entities = new ArrayList<>(npcs.size() + players.size());
        entities.addAll(npcs.values());
        entities.addAll(players.values());
        Snapshot result=new Snapshot(entities, new ArrayList<>(objects.values()), new ArrayList<>(items),
                new LinkedHashMap<>(settings), new LinkedHashMap<>(labels), objectRevision);
        result.localPlayerIndex=localIndex;
        projectiles.removeIf(p->System.nanoTime()-p.received>(p.duration+1L)*20_000_000L);
        result.projectiles=new ArrayList<>(projectiles);
        graphics.removeIf(g->System.nanoTime()-g.received>(g.delay+1500L)*20_000_000L);
        result.graphics=new ArrayList<>(graphics);
        return result;
    }

    WorldAction refreshTarget(WorldAction action){
        Entity entity;
        switch(action.opcode){
            case 155: case 17: case 21: case 72: case 131: entity=npcs.get(action.id);break;
            case 39: case 73: case 249: case 139: case 128: entity=players.get(action.id);break;
            default:return action;
        }
        if(entity==null)return action;
        return new WorldAction(action.opcode,action.id,entity.x,entity.y,action.plane,action.spell);
    }

    boolean contains(WorldAction action) {
        switch(action.opcode) {
            case 155: case 17: case 21: case 72: case 131:
                return npcs.containsKey(action.id);
            case 39: case 73: case 249:
            case 139:
            case 128:
                return players.containsKey(action.id);
            case 236:
                for(TileEntity item:items)
                    if(item.id==action.id&&item.x==action.x&&item.y==action.y&&item.plane==action.plane)return true;
                return false;
            default:
                return true;
        }
    }

    void region(int x, int y) {
        zoneX=x; zoneY=y;
        boolean changed = objects.values().removeIf(o -> o.x<x || o.y<y || o.x>=x+104 || o.y>=y+104);
        if (changed) objectRevision++;
        items.removeIf(o -> o.x<x || o.y<y || o.x>=x+104 || o.y>=y+104);
    }

    void players(WorldState.Bits bits, Entity local, boolean localUpdate, int x, int y) {
        List<Entity> masks = new ArrayList<>();
        if (localUpdate) masks.add(local);
        Map<Integer, Entity> next = retained(bits, players, masks,PLAYER);
        while (bits.remaining() >= 11) {
            int index=bits.read(11);
            if (index==2047) break;
            boolean update=bits.read(1)==1;
            bits.read(1);
            Entity player=position(players, PLAYER, index, bits, x, y);
            next.put(index, player);
            if (update) masks.add(player);
        }

        Stream stream = bytes(bits);
        for (Entity player : masks) playerMask(stream, player);
        players=next;
    }

    void npcs(byte[] data, int x, int y) {
        WorldState.Bits bits = new WorldState.Bits(data);
        List<Entity> masks = new ArrayList<>();
        Map<Integer, Entity> next = retained(bits, npcs, masks,NPC);
        while (bits.remaining() >= 14) {
            int index=bits.read(14);
            if (index==16383) break;
            Entity npc=position(npcs, NPC, index, bits, x, y);
            bits.read(1);
            npc.id=bits.read(12);
            next.put(index,npc);
            if(bits.read(1)==1) masks.add(npc);
        }
        Stream stream = bytes(bits);
        for (Entity npc : masks) npcMask(stream,npc);
        npcs=next;
    }

    private static Entity position(Map<Integer, Entity> previous, int kind, int index,
                                   WorldState.Bits bits, int x, int y) {
        Entity old=previous.get(index);
        Entity entity=old==null ? new Entity(kind,index) : old.copy();
        int dy=bits.read(5), dx=bits.read(5);
        entity.cancelMovementInterruptibleSequence();
        entity.x=x+(dx>=16 ? dx-32 : dx);
        entity.y=y+(dy>=16 ? dy-32 : dy);
        entity.motion=0;
        entity.smallXYIndex=0; entity.smallX[0]=entity.x; entity.smallY[0]=entity.y; entity.movementRevision++;
        return entity;
    }

    private static Map<Integer, Entity> retained(WorldState.Bits bits, Map<Integer, Entity> previous,
                                                  List<Entity> masks,int kind) {
        int count=bits.read(8);
        Map<Integer, Entity> next=new LinkedHashMap<>();
        java.util.Iterator<Entity> existing=previous.values().iterator();
        for(int i=0;i<count;i++) {
            Entity entity=existing.hasNext()?existing.next().copy():new Entity(kind,-1);
            entity.motion=0;
            if(bits.read(1)==1) {
                int mode=bits.read(2);
                if(mode==3)continue;
                entity.motion=mode;
                for(int j=0;j<mode;j++)entity.move(bits.read(3));
                if(mode==0||bits.read(1)==1)masks.add(entity);
            }
            if(entity.index>=0)next.put(entity.index,entity);
        }
        return next;
    }

    private static Stream bytes(WorldState.Bits bits) {
        Stream stream=new Stream(bits.a);
        stream.currentOffset=(bits.p+7)/8;
        return stream;
    }

    final java.util.ArrayDeque<String> publicChat=new java.util.ArrayDeque<>();
    private void playerMask(Stream s, Entity player) {
        int mask=s.readUnsignedByte();
        if ((mask&0x40)!=0) mask|=s.readUnsignedByte()<<8;
        if ((mask&0x400)!=0) s.currentOffset+=9;
        if ((mask&0x100)!=0) player.graphic(s.method434(),s.readDWord());
        if ((mask&8)!=0) player.sequence(s.method434(),s.method427());
        if ((mask&4)!=0) {player.overheadText=s.readString();player.overheadColor=0;player.overheadEffect=0;player.overheadRevision++;}
        if ((mask&0x80)!=0) {
            int effects=s.method434();
            int rights=s.readUnsignedByte();
            int length=s.method427();
            if(length>s.buffer.length-s.currentOffset)throw new IllegalArgumentException("Invalid public chat length");
            byte[] encoded=new byte[length];
            s.method442(length,0,encoded);
            String spoken=TextInput.method525(length,new Stream(encoded));
            player.overheadText=spoken;player.overheadColor=effects>>>8;player.overheadEffect=effects&255;
            player.overheadRevision++;
            if(player.appearance!=null&&!player.appearance.name.isEmpty()){
                String name=player.appearance.name;
                publicChat.addLast("@pub@"+(rights==1?"@cr1@":rights==2||rights==3?"@cr2@":"")+name+": "+spoken.replace('|','/'));
                while(publicChat.size()>100)publicChat.removeFirst();
            }
        }
        if ((mask&1)!=0) {int target=s.method434();player.target=target==65535?-1:target;}
        if ((mask&0x10)!=0) {
            int length=s.method427();
            if (length>s.buffer.length-s.currentOffset) throw new IllegalArgumentException("Invalid appearance length");
            player.appearance=new PlayerAppearance(Arrays.copyOfRange(s.buffer,s.currentOffset,s.currentOffset+length));
            s.currentOffset+=length;
        }
        if ((mask&2)!=0) s.currentOffset+=4;
        if ((mask&0x20)!=0) {
            int damage=s.readUnsignedByte();
            player.hitType=s.readUnsignedByteA();
            player.hit(damage,s.method427(),s.readUnsignedByte());
        }
        if ((mask&0x200)!=0) {
            int damage=s.readUnsignedByte();
            player.hitType=s.method428();
            player.hit(damage,s.readUnsignedByte(),s.method427());
        }
    }

    private static void npcMask(Stream s,Entity npc) {
        int mask=s.readUnsignedByte();
        if ((mask&0x10)!=0) npc.sequence(s.method434(),s.readUnsignedByte());
        if ((mask&8)!=0) {
            int damage=s.readUnsignedByteA(); npc.hitType=s.method427();
            npc.hit(damage,s.readUnsignedByteA(),s.readUnsignedByte());
        }
        if ((mask&0x80)!=0) npc.graphic(s.readUnsignedWord(),s.readDWord());
        if ((mask&0x20)!=0) {int target=s.readUnsignedWord();npc.target=target==65535?-1:target;}
        if ((mask&1)!=0) {npc.overheadText=s.readString();npc.overheadRevision++;}
        if ((mask&0x40)!=0) {
            int damage=s.method427(); npc.hitType=s.method428();
            npc.hit(damage,s.method428(),s.method427());
        }
        if ((mask&2)!=0) npc.id=s.method436();
        if ((mask&4)!=0) s.currentOffset+=4;
    }

    void packet(int op, byte[] data, int baseX, int baseY, int plane) {
        Stream s = new Stream(data);
        if (op==249) {
            s.readUnsignedByteA(); localIndex=s.method436();
        } else if (op==85 || op==60) {
            zoneY=baseY+(op==60 ? s.readUnsignedByte() : s.method427());
            zoneX=baseX+s.method427();
            while (op==60 && s.currentOffset<data.length) zone(s.readUnsignedByte(),s,plane);
        } else if (op==36 || op==87) {
            settings.put(s.method434(),op==36 ? (int)s.readSignedByte() : s.method439());
        } else if (op==126) {
            String value=s.readString().replaceAll("@[a-zA-Z0-9]{3}@","");
            labels.put(s.method435(),value);
        } else if (op==64) {
            int x=baseX+s.method427(), y=baseY+s.method428();
            zoneX=x;zoneY=y;
            items.removeIf(item -> item.plane==plane && item.x>=x && item.x<x+8 && item.y>=y && item.y<y+8);
        } else if (op==105 || op==4 || op==117 || op==44 || op==84 || op==101 || op==151 || op==156 || op==215) {
            zone(op,s,plane);
        }
    }

    private void zone(int op,Stream s,int plane) {
        switch(op) {
            case 44: {
                int id=s.method436(), count=s.readUnsignedWord(), pos=s.readUnsignedByte();
                items.add(tile(id,pos,plane,0,0,count));
                break;
            }
            case 215: {
                int id=s.method435(), pos=s.method428(), owner=s.method435(), count=s.readUnsignedWord();
                if(owner!=localIndex) items.add(tile(id,pos,plane,0,0,count));
                break;
            }
            case 84:
            case 156: {
                int pos=op==84?s.readUnsignedByte():s.readUnsignedByteA();
                TileEntity target=tile(s.readUnsignedWord()&32767,pos,plane,0,0,0);
                int old=op==84?s.readUnsignedWord():0, quantity=op==84?s.readUnsignedWord():0;
                for(int i=0;i<items.size();i++) {
                    TileEntity item=items.get(i);
                    if(item.id==target.id && item.x==target.x && item.y==target.y && item.plane==plane
                            && (op==156 || old==item.quantity)) {
                        if(op==156) items.remove(i); else items.set(i,tile(item.id,pos,plane,0,0,quantity));
                        break;
                    }
                }
                break;
            }
            case 101:
            case 151: {
                int info=op==101?s.method427():0;
                int pos=op==101?s.readUnsignedByte():s.method426();
                int id=op==101?-1:s.method434();
                if(op==151)info=s.method428();
                int type=info>>2;
                if(type>=OBJECT_GROUP.length)break;
                TileEntity object=tile(id,pos,plane,type,info&3,0);
                long key=((long)object.x<<20)|((long)object.y<<6)|((long)plane<<2)|OBJECT_GROUP[type];
                TileEntity previous=objects.put(key,object);
                if(previous==null||previous.id!=object.id||previous.rotation!=object.rotation
                        ||previous.type!=object.type)objectRevision++;
                break;
            }
            case 4: {
                int pos=s.readUnsignedByte(),id=s.readUnsignedWord(),height=s.readUnsignedByte(),delay=s.readUnsignedWord();
                if(id!=65535&&graphics.size()<512)graphics.add(new GroundGraphic(zoneX+(pos>>4&7),zoneY+(pos&7),plane,id,height,delay));
                break;
            }
            case 105: {
                int pos=s.readUnsignedByte(),id=s.readUnsignedWord(),info=s.readUnsignedByte();
                if(areaSounds.size()<50)areaSounds.add(new int[]{zoneX+(pos>>4&7),zoneY+(pos&7),id,info>>4&15,info&7});
                break;
            }
            case 117: {
                int pos=s.readUnsignedByte(),x=zoneX+(pos>>4&7),y=zoneY+(pos&7);
                int endX=x+s.readSignedByte(),endY=y+s.readSignedByte();
                int target=(short)s.readUnsignedWord(),id=s.readUnsignedWord();
                int startHeight=s.readUnsignedByte()*4,endHeight=s.readUnsignedByte()*4;
                int delay=s.readUnsignedWord(),duration=s.readUnsignedWord(),slope=s.readUnsignedByte(),offset=s.readUnsignedByte();
                if(id!=65535&&duration>=delay&&projectiles.size()<512)
                    projectiles.add(new Projectile(x,y,endX,endY,plane,target,id,startHeight,endHeight,delay,duration,slope,offset));
                break;
            }
            case 147: s.currentOffset+=14; break;
            case 160: s.currentOffset+=4; break;
            default: throw new IllegalArgumentException("Unknown zone opcode " + op);
        }
    }

    private TileEntity tile(int id,int pos,int plane,int type,int rotation,int count) {
        return new TileEntity(id,zoneX+(pos>>4&7),zoneY+(pos&7),plane,type,rotation,count);
    }
}
