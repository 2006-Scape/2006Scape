package org.scapegod.mobile;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Server-owned widget values that are shared with the mobile presentation layer. */
final class ServerUi {
    static final int BANK = 5292, PIN = 7424, PIN_SETTINGS = 14924, SHOP = 3824;
    static final int TRADE = 3323, TRADE_CONFIRM = 3443, EQUIPMENT_STATS = 15106;
    static final int BANK_ITEMS = 5382, BANK_PACK = 5064, SHOP_ITEMS = 3900, SHOP_PACK = 3823;
    static final int TRADE_PACK = 3322, TRADE_OFFER = 3415, TRADE_OTHER = 3416, DEPOSIT_PACK = 7423;
    static final int SMITHING=994, TREASURE_REWARD=6960, TREASURE_ITEMS=6963;
    static final int INVENTORY = 3214, EQUIPMENT = 1688;
    static final int[] PIN_LABELS = {14883,14884,14885,14886,14887,14888,14889,14890,14891,14892};

    static final class Stack {
        final int id, quantity;
        Stack(int id,int quantity){this.id=id;this.quantity=quantity;}
    }

    static final class Snapshot {
        final Map<Integer,Stack[]> containers;
        final Map<Integer,Integer> portraits, offsets, verticalOffsets, sidebars;
        final Map<Integer,String> playerOptions;
        final int walkable;
        final int hintType,hintIndex,hintX,hintY,hintOffsetX,hintOffsetY,hintHeight;
        private final int[] experience;
        final Map<Long,Integer> friends;
        final Set<Long> ignored;
        final int flashTab, flashRevision, weight, amountRevision, xpRevision, skill, xpDrop, levelUp, music;
        Snapshot(ServerUi owner){
            containers=Collections.unmodifiableMap(new LinkedHashMap<>(owner.containers));
            sidebars=Collections.unmodifiableMap(new LinkedHashMap<>(owner.sidebars));
            offsets=Collections.unmodifiableMap(new LinkedHashMap<>(owner.offsets));
            verticalOffsets=Collections.unmodifiableMap(new LinkedHashMap<>(owner.verticalOffsets));
            playerOptions=Collections.unmodifiableMap(new LinkedHashMap<>(owner.playerOptions));
            walkable=owner.walkable;
            hintType=owner.hintType;hintIndex=owner.hintIndex;hintX=owner.hintX;hintY=owner.hintY;hintOffsetX=owner.hintOffsetX;hintOffsetY=owner.hintOffsetY;hintHeight=owner.hintHeight;
            experience=owner.xp.clone();
            for(int i=0;i<experience.length;i++)if(!owner.knownSkills.contains(i))experience[i]=-1;
            portraits=Collections.unmodifiableMap(new LinkedHashMap<>(owner.portraits));
            friends=Collections.unmodifiableMap(new LinkedHashMap<>(owner.friends));
            ignored=Collections.unmodifiableSet(new LinkedHashSet<>(owner.ignored));
            flashTab=owner.flashTab;flashRevision=owner.flashRevision;
            weight=owner.weight;amountRevision=owner.amountRevision;xpRevision=owner.xpRevision;
            skill=owner.skill;xpDrop=owner.xpDrop;levelUp=owner.levelUp;music=owner.music;
        }
        int experience(int skill){return skill>=0&&skill<experience.length?experience[skill]:-1;}
        Stack[] items(int widget){
            Stack[] items=containers.get(widget);
            return items==null?new Stack[0]:items;
        }
    }

    private final Map<Integer,Stack[]> containers=new LinkedHashMap<>();
    private int walkable=-1;
    private int hintType,hintIndex,hintX,hintY,hintOffsetX,hintOffsetY,hintHeight;
    private final Map<Integer,Integer> sidebars=new LinkedHashMap<>();
    private final Map<Integer,Integer> offsets=new LinkedHashMap<>(),verticalOffsets=new LinkedHashMap<>();
    private final Map<Integer,String> playerOptions=new LinkedHashMap<>();
    private final Map<Integer,Integer> portraits=new LinkedHashMap<>();
    private final Map<Long,Integer> friends=new LinkedHashMap<>();
    private final Set<Long> ignored=new LinkedHashSet<>();
    private final int[] xp=new int[25];
    private final Set<Integer> knownSkills=new LinkedHashSet<>();
    private int flashTab=-1,flashRevision,weight,amountRevision,xpRevision,skill,xpDrop,levelUp,music=-1;
    private Snapshot snapshot;

    Snapshot snapshot(){
        if(snapshot==null)snapshot=new Snapshot(this);
        return snapshot;
    }

    boolean update(int opcode,byte[] data) {
        Stream stream=new Stream(data);
        try {
            switch(opcode) {
                case 254:
                    if(data.length<1)return false;
                    int type=stream.readUnsignedByte();
                    if((type==1||type==10)&&data.length<3)return false;
                    if(type>=2&&type<=6&&data.length<6)return false;
                    hintType=type;hintIndex=-1;
                    if(type==1||type==10)hintIndex=stream.readUnsignedWord();
                    if(type>=2&&type<=6){
                        hintOffsetX=type==3?0:type==4?128:64;
                        hintOffsetY=type==5?0:type==6?128:64;
                        hintType=2;hintX=stream.readUnsignedWord();hintY=stream.readUnsignedWord();hintHeight=stream.readUnsignedByte();
                    }
                    break;
                case 53: case 34: case 72:
                    if(!container(opcode,stream))return false;
                    break;
                case 24:
                    int tab=stream.method428();
                    flashTab=tab==255?-1:tab;
                    flashRevision++;
                    break;
                case 27: amountRevision++;break;
                case 50:
                    long name=stream.readQWord();
                    friends.put(name,stream.readUnsignedByte());
                    break;
                case 214:
                    if(data.length%8!=0)return false;
                    ignored.clear();
                    while(stream.currentOffset<data.length)ignored.add(stream.readQWord());
                    break;
                case 70:
                    int offset=stream.readSignedWord();
                    int vertical=stream.method437();
                    int widgetId=stream.method434();
                    offsets.put(widgetId,offset);verticalOffsets.put(widgetId,vertical);
                    break;
                case 104:
                    int option=stream.method427();
                    stream.readUnsignedByteA();
                    String label=stream.readString();
                    if(label.equalsIgnoreCase("null"))playerOptions.remove(option);
                    else playerOptions.put(option,label);
                    break;
                case 208: walkable=stream.method437();break;
                case 71:
                    int content=stream.readUnsignedWord();
                    sidebars.put(stream.readUnsignedByteA(),content==65535?-1:content);
                    break;
                case 75:
                    int npc=stream.method436(),widget=stream.method436();
                    portraits.put(widget,npc);
                    break;
                case 134:
                    int index=stream.readUnsignedByte();
                    int total=stream.method439();
                    if(index>=xp.length||total<0)return false;
                    if(knownSkills.contains(index)&&total>xp[index]){
                        xpDrop=total-xp[index];skill=index;xpRevision++;
                        int before=level(xp[index]),after=level(total);
                        levelUp=after>before?after:0;
                    }
                    xp[index]=total;
                    knownSkills.add(index);
                    break;
                case 240: weight=stream.readSignedWord();break;
                case 74:
                    music=stream.method434();
                    if(music==65535)music=-1;
                    break;
                default:return false;
            }
            snapshot=null;
            return true;
        }catch(IndexOutOfBoundsException malformed){
            return false;
        }
    }

    void sent(ContactAction action){
        if(action.opcode==215)friends.remove(action.name);
        if(action.opcode==133)ignored.add(action.name);
        if(action.opcode==59)ignored.remove(action.name);
        snapshot=null;
    }

    boolean validSlot(int widget,int slot){
        Stack[] items=containers.get(widget);
        return items!=null&&slot>=0&&slot<items.length;
    }
    boolean contains(int widget,int slot,int id){
        Stack[] items=containers.get(widget);
        return items!=null&&slot>=0&&slot<items.length&&items[slot]!=null&&items[slot].id==id;
    }

    private boolean container(int op,Stream stream){
        int widget=op==72?stream.method434():stream.readUnsignedWord();
        if(!knownContainer(widget))return false;
        Stack[] buffer=new Stack[0];
        if(op==53){
            int count=stream.readUnsignedWord();
            if(count>2048)return false;
            buffer=new Stack[count];
            for(int i=0;i<count;i++){
                int amount=stream.readUnsignedByte();
                if(amount==255)amount=stream.method440();
                int id=stream.method436()-1;
                if(id>=0)buffer[i]=new Stack(id,amount);
            }
            if(widget==TRADE_OFFER||widget==TRADE_OTHER){
                // Trading pads the packet to 28 slots without including the padding in the count.
                while(stream.currentOffset<stream.buffer.length){
                    if(stream.readUnsignedByte()!=1||stream.method436()!=65535)return false;
                }
            }
        }else if(op==34 && smithingColumn(widget) && stream.buffer.length==10){
            if(stream.readUnsignedByte()!=4)return false;
            int row=stream.readDWord();
            int id=stream.readUnsignedWord()-1,amount=stream.readUnsignedByte();
            if(row<0||row>=5)return false;
            Stack[] existing=containers.get(widget);
            buffer=existing==null?new Stack[5]:existing.clone();
            buffer[row]=id<0?null:new Stack(id,amount);
        }else if(op==34){
            Stack[] existing=containers.get(widget);
            if(existing!=null)buffer=existing.clone();
            while(stream.currentOffset<stream.buffer.length){
                int i=stream.method422();
                if(i>=2048)return false;
                int id=stream.readUnsignedWord()-1;
                int amount=stream.readUnsignedByte();
                if(amount==255)amount=stream.readDWord();
                if(i>=buffer.length)buffer=Arrays.copyOf(buffer,i+1);
                buffer[i]=id<0?null:new Stack(id,amount);
            }
        }
        if(stream.currentOffset!=stream.buffer.length)return false;
        containers.put(widget,buffer);
        return true;
    }

    private static boolean smithingColumn(int id){return id>=1119&&id<=1123;}

    private static boolean knownContainer(int widget){
        if(smithingColumn(widget))return true;
        switch(widget){
            case INVENTORY:case EQUIPMENT:case BANK_ITEMS:case BANK_PACK:
            case TREASURE_ITEMS:case SHOP_ITEMS:case SHOP_PACK:case TRADE_PACK:case TRADE_OFFER:case TRADE_OTHER:case DEPOSIT_PACK:
                return true;
            default:return false;
        }
    }

    private static final int[] LEVEL_XP=new int[100];
    static {
        int points=0;
        for(int i=1;i<99;i++){
            points+=(int)(i+300*Math.pow(2,i/7.0));
            LEVEL_XP[i+1]=points/4;
        }
    }
    static int level(int experience){
        for(int level=2;level<=99;level++)if(experience<LEVEL_XP[level])return level-1;
        return 99;
    }
    static int levelXp(int level){return LEVEL_XP[Math.max(1,Math.min(99,level))];}

    static boolean panel(int id) {
        return id==BANK||id==SHOP||id==TRADE||id==TRADE_CONFIRM||id==PIN||id==PIN_SETTINGS
                ||id==4465||id==EQUIPMENT_STATS||id==1908||id==12140||id==SMITHING||id==TREASURE_REWARD;
    }

    static boolean available(int panel,int widget){
        switch(panel){
            case BANK:return widget==BANK_ITEMS||widget==BANK_PACK;
            case SHOP:return widget==SHOP_ITEMS||widget==SHOP_PACK;
            case TRADE:return widget==TRADE_OFFER||widget==TRADE_PACK;
            case 4465:return widget==DEPOSIT_PACK;
            case SMITHING:return smithingColumn(widget);
            default:return false;
        }
    }
}
