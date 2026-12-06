package org.scapegod.mobile;
final class OriginalInterface {
static OriginalInterface[] interfaceCache;
int id,parentID,type,atActionType,anInt214,width,height,anInt230,scrollMax,invSpritePadX,invSpritePadY,textColor,anInt219,anInt216,anInt239,anInt233,mediaID,anInt255,anInt256,anInt257,anInt258,anInt269,anInt270,anInt271,spellUsableOn;
int fontIndex;
boolean aBoolean266,aBoolean259,isInventoryInterface,usableItemInterface,aBoolean235,aBoolean227,aBoolean223,aBoolean268;
int[] anIntArray245,anIntArray212,children,childX,childY,inv,invStackSizes,spritesX,spritesY;
int[][] valueIndexArray;
byte aByte254;
String[] actions;
String spriteDisabled,spriteEnabled;
String[] slotSprites;
String disabledText,enabledText,selectedActionName,spellName,tooltip;
static void unpack(StreamLoader streamLoader) {

		Stream stream = new Stream(streamLoader.getDataForName("data"));
		int i = -1;
		int j = stream.readUnsignedWord();
		interfaceCache = new OriginalInterface[j];
		while (stream.currentOffset < stream.buffer.length) {
			int k = stream.readUnsignedWord();
			if (k == 65535) {
				i = stream.readUnsignedWord();
				k = stream.readUnsignedWord();
			}
			OriginalInterface rsInterface = interfaceCache[k] = new OriginalInterface();
			rsInterface.id = k;
			rsInterface.parentID = i;
			rsInterface.type = stream.readUnsignedByte();
			rsInterface.atActionType = stream.readUnsignedByte();
			rsInterface.anInt214 = stream.readUnsignedWord();
			rsInterface.width = stream.readUnsignedWord();
			rsInterface.height = stream.readUnsignedWord();
			rsInterface.aByte254 = (byte) stream.readUnsignedByte();
			rsInterface.anInt230 = stream.readUnsignedByte();
			if (rsInterface.anInt230 != 0) {
				rsInterface.anInt230 = (rsInterface.anInt230 - 1 << 8) + stream.readUnsignedByte();
			} else {
				rsInterface.anInt230 = -1;
			}
			int i1 = stream.readUnsignedByte();
			if (i1 > 0) {
				rsInterface.anIntArray245 = new int[i1];
				rsInterface.anIntArray212 = new int[i1];
				for (int j1 = 0; j1 < i1; j1++) {
					rsInterface.anIntArray245[j1] = stream.readUnsignedByte();
					rsInterface.anIntArray212[j1] = stream.readUnsignedWord();
				}

			}
			int k1 = stream.readUnsignedByte();
			if (k1 > 0) {
				rsInterface.valueIndexArray = new int[k1][];
				for (int l1 = 0; l1 < k1; l1++) {
					int i3 = stream.readUnsignedWord();
					rsInterface.valueIndexArray[l1] = new int[i3];
					for (int l4 = 0; l4 < i3; l4++) {
						rsInterface.valueIndexArray[l1][l4] = stream.readUnsignedWord();
					}

				}

			}
			if (rsInterface.type == 0) {
				rsInterface.scrollMax = stream.readUnsignedWord();
				rsInterface.aBoolean266 = stream.readUnsignedByte() == 1;
				int i2 = stream.readUnsignedWord();
				rsInterface.children = new int[i2];
				rsInterface.childX = new int[i2];
				rsInterface.childY = new int[i2];
				for (int j3 = 0; j3 < i2; j3++) {
					rsInterface.children[j3] = stream.readUnsignedWord();
					rsInterface.childX[j3] = stream.readSignedWord();
					rsInterface.childY[j3] = stream.readSignedWord();
				}

			}
			if (rsInterface.type == 1) {
				stream.readUnsignedWord();
				stream.readUnsignedByte();
			}
			if (rsInterface.type == 2) {
				rsInterface.inv = new int[rsInterface.width * rsInterface.height];
				rsInterface.invStackSizes = new int[rsInterface.width * rsInterface.height];
				rsInterface.aBoolean259 = stream.readUnsignedByte() == 1;
				rsInterface.isInventoryInterface = stream.readUnsignedByte() == 1;
				rsInterface.usableItemInterface = stream.readUnsignedByte() == 1;
				rsInterface.aBoolean235 = stream.readUnsignedByte() == 1;
				rsInterface.invSpritePadX = stream.readUnsignedByte();
				rsInterface.invSpritePadY = stream.readUnsignedByte();
				rsInterface.spritesX = new int[20];
				rsInterface.spritesY = new int[20];
                rsInterface.slotSprites = new String[20];

				for (int j2 = 0; j2 < 20; j2++) {
					int k3 = stream.readUnsignedByte();
					if (k3 == 1) {
						rsInterface.spritesX[j2] = stream.readSignedWord();
						rsInterface.spritesY[j2] = stream.readSignedWord();
						String s1 = stream.readString();
                        rsInterface.slotSprites[j2]=s1;
						
					}
				}

				rsInterface.actions = new String[5];
				for (int l3 = 0; l3 < 5; l3++) {
					rsInterface.actions[l3] = stream.readString();
					if (rsInterface.actions[l3].length() == 0) {
						rsInterface.actions[l3] = null;
					}
				}
				if(rsInterface.parentID == 3822) {
					rsInterface.actions[2] = "Sell 10";
					rsInterface.actions[3] = "Sell X";
				}
				if(rsInterface.id == 3900) {
					rsInterface.actions[2] = "Buy 10";
					rsInterface.actions[3] = "Buy X";
				}
			}
			if (rsInterface.type == 3) {
				rsInterface.aBoolean227 = stream.readUnsignedByte() == 1;
			}
			if (rsInterface.type == 4 || rsInterface.type == 1) {
				rsInterface.aBoolean223 = stream.readUnsignedByte() == 1;
				int k2 = stream.readUnsignedByte();
                rsInterface.fontIndex=k2;
				
				rsInterface.aBoolean268 = stream.readUnsignedByte() == 1;
			}
			if (rsInterface.type == 4) {
				rsInterface.disabledText = stream.readString();
				rsInterface.enabledText = stream.readString();
			}
			if (rsInterface.type == 1 || rsInterface.type == 3 || rsInterface.type == 4) {
				rsInterface.textColor = stream.readDWord();
			}
			if (rsInterface.type == 3 || rsInterface.type == 4) {
				rsInterface.anInt219 = stream.readDWord();
				rsInterface.anInt216 = stream.readDWord();
				rsInterface.anInt239 = stream.readDWord();
			}
			if (rsInterface.type == 5) {
                rsInterface.spriteDisabled=stream.readString();
                rsInterface.spriteEnabled=stream.readString();
            }
			if (rsInterface.type == 6) {
				int l = stream.readUnsignedByte();
				if (l != 0) {
					rsInterface.anInt233 = 1;
					rsInterface.mediaID = (l - 1 << 8) + stream.readUnsignedByte();
				}
				l = stream.readUnsignedByte();
				if (l != 0) {
					rsInterface.anInt255 = 1;
					rsInterface.anInt256 = (l - 1 << 8) + stream.readUnsignedByte();
				}
				l = stream.readUnsignedByte();
				if (l != 0) {
					rsInterface.anInt257 = (l - 1 << 8) + stream.readUnsignedByte();
				} else {
					rsInterface.anInt257 = -1;
				}
				l = stream.readUnsignedByte();
				if (l != 0) {
					rsInterface.anInt258 = (l - 1 << 8) + stream.readUnsignedByte();
				} else {
					rsInterface.anInt258 = -1;
				}
				rsInterface.anInt269 = stream.readUnsignedWord();
				rsInterface.anInt270 = stream.readUnsignedWord();
				rsInterface.anInt271 = stream.readUnsignedWord();
			}
			if (rsInterface.type == 7) {
				rsInterface.inv = new int[rsInterface.width * rsInterface.height];
				rsInterface.invStackSizes = new int[rsInterface.width * rsInterface.height];
				rsInterface.aBoolean223 = stream.readUnsignedByte() == 1;
				int l2 = stream.readUnsignedByte();
				
				rsInterface.aBoolean268 = stream.readUnsignedByte() == 1;
				rsInterface.textColor = stream.readDWord();
				rsInterface.invSpritePadX = stream.readSignedWord();
				rsInterface.invSpritePadY = stream.readSignedWord();
				rsInterface.isInventoryInterface = stream.readUnsignedByte() == 1;
				rsInterface.actions = new String[5];
				for (int k4 = 0; k4 < 5; k4++) {
					rsInterface.actions[k4] = stream.readString();
					if (rsInterface.actions[k4].length() == 0) {
						rsInterface.actions[k4] = null;
					}
				}

			}
			if (rsInterface.atActionType == 2 || rsInterface.type == 2) {
				rsInterface.selectedActionName = stream.readString();
				rsInterface.spellName = stream.readString();
				rsInterface.spellUsableOn = stream.readUnsignedWord();
			}
			if (rsInterface.type == 8) {
				rsInterface.disabledText = stream.readString();
			}
			if (rsInterface.atActionType == 1 || rsInterface.atActionType == 4 || rsInterface.atActionType == 5 || rsInterface.atActionType == 6) {
				rsInterface.tooltip = stream.readString();
				if (rsInterface.tooltip.length() == 0) {
					if (rsInterface.atActionType == 1) {
						rsInterface.tooltip = "Ok";
					}
					if (rsInterface.atActionType == 4) {
						rsInterface.tooltip = "Select";
					}
					if (rsInterface.atActionType == 5) {
						rsInterface.tooltip = "Select";
					}
					if (rsInterface.atActionType == 6) {
						rsInterface.tooltip = "Continue";
					}
				}
			}
		}

	}


    static java.util.List<OriginalInterface> buttons(int root){
        java.util.List<OriginalInterface> result=new java.util.ArrayList<>();
        collect(root,result,new java.util.HashSet<Integer>());
        return result;
    }
    private static void collect(int id,java.util.List<OriginalInterface> result,java.util.Set<Integer> seen){
        OriginalInterface[] cache=interfaceCache;
        if(cache==null||id<0||id>=cache.length||!seen.add(id))return;
        OriginalInterface w=cache[id];
        if(w==null)return;
        if((w.atActionType==1||w.atActionType==4||w.atActionType==5)&&w.tooltip!=null&&!w.tooltip.isEmpty())result.add(w);
        if(w.children!=null)for(int child:w.children)collect(child,result,seen);
    }
    android.graphics.Bitmap sprite(StreamLoader media,boolean enabled){
        return decodeSprite(media,enabled?spriteEnabled:spriteDisabled);
    }
    private final android.graphics.Bitmap[] slotBitmaps=new android.graphics.Bitmap[20];
    android.graphics.Bitmap slotSprite(StreamLoader media,int slot){
        if(slotSprites==null||slot<0||slot>=20||slotSprites[slot]==null)return null;
        if(slotBitmaps[slot]==null)slotBitmaps[slot]=decodeSprite(media,slotSprites[slot]);
        return slotBitmaps[slot];
    }
    static android.graphics.Bitmap decodeSprite(StreamLoader media,String ref){
        if(ref==null||ref.isEmpty()||media==null)return null;
        int comma=ref.lastIndexOf(',');
        if(comma<1)return null;
        try{
            Background bg=new Background(media,ref.substring(0,comma),Integer.parseInt(ref.substring(comma+1)));
            bg.method357();
            int[] pixels=new int[bg.anInt1452*bg.anInt1453];
            for(int i=0;i<pixels.length;i++){
                int index=bg.aByteArray1450[i]&255;
                if(index!=0)pixels[i]=0xff000000|bg.anIntArray1451[index];
            }
            return android.graphics.Bitmap.createBitmap(pixels,bg.anInt1452,bg.anInt1453,android.graphics.Bitmap.Config.ARGB_8888);
        }catch(RuntimeException ex){return null;}
    }
    private android.graphics.Bitmap disabledBitmap,enabledBitmap;
    android.graphics.Bitmap cachedSprite(StreamLoader media,boolean enabled){
        if(enabled){if(enabledBitmap==null)enabledBitmap=sprite(media,true);return enabledBitmap;}
        if(disabledBitmap==null)disabledBitmap=sprite(media,false);return disabledBitmap;
    }
    // Original extractInterfaceValues arithmetic and configuration opcodes.
    private Integer configurationValue(int[] code,java.util.function.IntUnaryOperator settings,WorldState.Actor actor){
        int k=0,l=0,i1=0;
        try{
            while(l<code.length){
                int j1=code[l++],k1=0,byte0=0;
                switch(j1){
                    case 0:return k;
                    case 1:if(actor==null)return null;k1=actor.skills[code[l++]];break;
                    case 2:case 3:case 6:{
                        if(actor==null||actor.widgets==null)return null;
                        int xp=actor.widgets.experience(code[l++]);if(xp<0)return null;
                        k1=j1==3?xp:j1==2?ServerUi.level(xp):ServerUi.levelXp(ServerUi.level(xp));break;
                    }
                    case 4:case 10:{
                        if(actor==null||actor.widgets==null)return null;
                        int container=code[l++],item=code[l++];
                        if(!actor.widgets.containers.containsKey(container))return null;
                        for(ServerUi.Stack stack:actor.widgets.items(container))if(stack!=null&&stack.id==item){if(j1==10){k1=0x3b9ac9ff;break;}k1+=stack.quantity;}
                        break;
                    }
                    case 8:if(actor==null||actor.appearance==null||actor.appearance.combatLevel<0)return null;k1=actor.appearance.combatLevel;break;
                    case 9:if(actor==null||actor.widgets==null)return null;for(int skill=0;skill<21;skill++){int xp=actor.widgets.experience(skill);if(xp<0)return null;k1+=ServerUi.level(xp);}break;
                    case 12:if(actor==null||actor.widgets==null)return null;k1=actor.widgets.weight;break;
                    case 18:case 19:if(actor==null||actor.local==null)return null;k1=j1==18?actor.local.x:actor.local.y;break;
                    case 5:k1=settings.applyAsInt(code[l++]);break;
                    case 7:k1=settings.applyAsInt(code[l++])*100/46875;break;
                    case 13:k1=(settings.applyAsInt(code[l++]) & 1<<code[l++])==0?0:1;break;
                    case 14:
                        VarBit bit=VarBit.cache[code[l++]];
                        k1=settings.applyAsInt(bit.anInt648)>>bit.anInt649 & OriginalScene.VARBIT_MASKS[bit.anInt650-bit.anInt649];
                        break;
                    case 15:byte0=1;break;
                    case 16:byte0=2;break;
                    case 17:byte0=3;break;
                    case 20:k1=code[l++];break;
                    default:return null;
                }
                if(byte0==0){
                    if(i1==0)k+=k1;
                    if(i1==1)k-=k1;
                    if(i1==2&&k1!=0)k/=k1;
                    if(i1==3)k*=k1;
                    i1=0;
                }else i1=byte0;
            }
        }catch(RuntimeException ex){return null;}
        return null;
    }
    String resolveText(String label,java.util.function.IntUnaryOperator settings,WorldState.Actor actor){
        if(label==null||valueIndexArray==null)return label;
        for(int i=0;i<Math.min(5,valueIndexArray.length);i++){
            Integer value=configurationValue(valueIndexArray[i],settings,actor);
            label=label.replace("%"+(i+1),value==null?"?":value>=999999999?"*":Integer.toString(value));
        }
        return label;
    }
    boolean selected(java.util.function.IntUnaryOperator settings,WorldState.Actor actor){
        if(anIntArray245==null||valueIndexArray==null)return false;
        for(int i=0;i<anIntArray245.length;i++){
            if(i>=valueIndexArray.length)return false;
            Integer value=configurationValue(valueIndexArray[i],settings,actor);
            if(value==null)return false;
            int j=value,k=anIntArray212[i],op=anIntArray245[i];
            if(op==2?j>=k:op==3?j<=k:op==4?j==k:j!=k)return false;
        }
        return true;
    }
    static final class Positioned {
        final OriginalInterface widget;
        final int x,y;
        Positioned(OriginalInterface widget,int x,int y){this.widget=widget;this.x=x;this.y=y;}
    }
    static java.util.List<Positioned> scrollContainers(int root,java.util.Map<Integer,Integer> horizontal,java.util.Map<Integer,Integer> vertical){
        java.util.List<Positioned> result=new java.util.ArrayList<>();
        scrollContainers(root,0,0,result,new java.util.HashSet<Integer>(),horizontal,vertical);
        return result;
    }
    private static void scrollContainers(int id,int x,int y,java.util.List<Positioned> result,java.util.Set<Integer> path,java.util.Map<Integer,Integer> horizontal,java.util.Map<Integer,Integer> vertical){
        if(interfaceCache==null||id<0||id>=interfaceCache.length||interfaceCache[id]==null||!path.add(id))return;
        OriginalInterface w=interfaceCache[id];if(w.type==0&&w.aBoolean266&&path.size()>1){path.remove(id);return;}x+=horizontal.getOrDefault(id,0);y+=vertical.getOrDefault(id,0);
        if(w.type==0&&w.scrollMax>w.height){
            // Some cache lists declare a scroll extent shorter than their last text row.
            if(w.children!=null)for(int i=0;i<w.children.length;i++){
                int child=w.children[i];
                if(child<0||child>=interfaceCache.length||interfaceCache[child]==null)continue;
                OriginalInterface entry=interfaceCache[child];
                if(entry.type==4)w.scrollMax=Math.max(w.scrollMax,w.childY[i]+vertical.getOrDefault(child,0)+14);
            }
            result.add(new Positioned(w,x,y));
        }
        if(w.children!=null)for(int i=0;i<w.children.length;i++)scrollContainers(w.children[i],x+w.childX[i],y+w.childY[i],result,path,horizontal,vertical);
        path.remove(id);
    }
    static java.util.List<Positioned> scrolledLayout(int root,java.util.Map<Integer,Integer> horizontal,java.util.Map<Integer,Integer> vertical,java.util.Map<Integer,Integer> scroll){
        java.util.List<Positioned> result=new java.util.ArrayList<>();
        scrolledLayout(root,0,0,result,new java.util.HashSet<Integer>(),horizontal,vertical,scroll,Integer.MIN_VALUE,Integer.MAX_VALUE);
        return result;
    }
    private static void scrolledLayout(int id,int x,int y,java.util.List<Positioned> result,java.util.Set<Integer> path,java.util.Map<Integer,Integer> horizontal,java.util.Map<Integer,Integer> vertical,java.util.Map<Integer,Integer> scroll,int top,int bottom){
        if(interfaceCache==null||id<0||id>=interfaceCache.length||interfaceCache[id]==null||!path.add(id))return;
        OriginalInterface w=interfaceCache[id];if(w.type==0&&w.aBoolean266&&path.size()>1){path.remove(id);return;}x+=horizontal.getOrDefault(id,0);y+=vertical.getOrDefault(id,0);
        if(w.type!=0){int visibleHeight=w.type==4?Math.min(14,Math.max(1,w.height)):Math.max(1,w.height);if(y>=top&&y+visibleHeight<=bottom)result.add(new Positioned(w,x,y));}
        else if(w.children!=null){
            int offset=0;
            if(w.scrollMax>w.height){top=Math.max(top,y);bottom=Math.min(bottom,y+w.height);offset=Math.max(0,Math.min(w.scrollMax-w.height,scroll.getOrDefault(id,0)));}
            for(int i=0;i<w.children.length;i++)scrolledLayout(w.children[i],x+w.childX[i],y+w.childY[i]-offset,result,path,horizontal,vertical,scroll,top,bottom);
        }
        path.remove(id);
    }
    static java.util.List<Positioned> layout(int root,java.util.Map<Integer,Integer> horizontal,java.util.Map<Integer,Integer> vertical){
        java.util.List<Positioned> result=new java.util.ArrayList<>();
        layout(root,0,0,result,new java.util.HashSet<Integer>(),horizontal,vertical);
        return result;
    }
    private static void layout(int id,int x,int y,java.util.List<Positioned> result,java.util.Set<Integer> path,java.util.Map<Integer,Integer> horizontal,java.util.Map<Integer,Integer> vertical){
        OriginalInterface[] cache=interfaceCache;
        if(cache==null||id<0||id>=cache.length||cache[id]==null||!path.add(id))return;
        OriginalInterface w=cache[id];
        if(w.type==0&&w.aBoolean266&&path.size()>1){path.remove(id);return;}
        x+=horizontal.getOrDefault(id,0);y+=vertical.getOrDefault(id,0);
        if(w.type!=0)result.add(new Positioned(w,x,y));
        if(w.children!=null)for(int i=0;i<w.children.length;i++)layout(w.children[i],x+w.childX[i],y+w.childY[i],result,path,horizontal,vertical);
        path.remove(id);
    }
}
