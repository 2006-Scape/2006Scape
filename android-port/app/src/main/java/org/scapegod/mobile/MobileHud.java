package org.scapegod.mobile;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.ArrayDeque;
import java.util.Iterator;

final class MobileHud {
    interface CacheFont {Bitmap draw(int font,boolean shadow,String label,int color);}
    private CacheFont cacheFont;
    private java.util.function.Supplier<StreamLoader> chatMedia;
    private StreamLoader chatArchive;
    private Bitmap chatBackground;
    private Bitmap chatModeBackground;
    private static final int CHAT_BAR_Y=459,CHAT_BAR_HEIGHT=32;
    private final OriginalScrollbar chatScrollbar=new OriginalScrollbar();
    private int chatOffset;
    private int[] chatModes={0,0,0};
    private java.util.Set<Long> chatFriends=java.util.Collections.emptySet(),chatIgnored=java.util.Collections.emptySet();
    private long chatSelf;
    void setChatContacts(ServerUi.Snapshot snapshot,String username){
        chatFriends=snapshot==null?java.util.Collections.emptySet():snapshot.friends.keySet();
        chatIgnored=snapshot==null?java.util.Collections.emptySet():snapshot.ignored;
        chatSelf=ContactAction.encodeName(username==null?"":username);
    }
    boolean visibleOverhead(OriginalScene.Target target){
        if(target.kind==LiveWorld.NPC)return true;
        if(target.kind!=LiveWorld.PLAYER)return false;
        long name=target.name.isEmpty()?chatSelf:ContactAction.encodeName(target.name);
        return chatModes[0]==0||chatModes[0]==3||chatModes[0]==1&&(name==chatSelf||chatFriends.contains(name));
    }
    private boolean visibleChat(String line){
        int mode=-1,start=0,end=line.indexOf(':');
        if(line.startsWith("@pub@")){mode=0;start=5;end=line.indexOf(':',start);}
        else if(line.startsWith("From ")){mode=1;start=5;}
        else if(line.endsWith(":tradereq:")||line.endsWith(":duelreq:")||line.endsWith(":chalreq:"))mode=2;
        if(mode<0||end<=start)return true;
        String sender=line.substring(start,end);
        boolean privileged=sender.startsWith("@cr2@"),crowned=privileged||sender.startsWith("@cr1@");
        if(crowned)sender=sender.substring(5);
        long name=ContactAction.encodeName(sender);
        if(!privileged&&chatIgnored.contains(name))return false;
        if(crowned&&mode==0||privileged&&mode==1)return true;
        return chatModes[mode]==0||chatModes[mode]==1&&(name==chatSelf||chatFriends.contains(name));
    }
    int visibleChatCount(java.util.ArrayDeque<String> messages){
        int count=0;for(String line:messages)if(visibleChat(line))count++;return count;
    }

    void setChatModes(int[] modes){chatModes=modes.clone();chatOffset=0;}
    void resetChatScroll(){chatOffset=0;}
    boolean scrollChat(float x,float y,float delta,int count,boolean tap){
        HudLayout.Box box=HudLayout.CHAT;
        float px=(x-box.x)*479/box.width,py=(y-box.y)*96/(CHAT_BAR_Y-box.y);
        if(px<0||px>=479||py<0||py>=77||chatBackground==null)return false;
        int maximum=Math.max(78,count*14+7),limit=maximum-77;
        if(tap&&px<463)return false;
        int position=limit-chatOffset;
        int thumb=Math.min(45,Math.max(8,45*77/maximum)),track=45-thumb;
        if(tap){
            if(py<16)position-=4;
            else if(py>=61)position+=4;
            else if(track>0)position=Math.round((py-16-thumb/2f)*limit/track);
        }else if(px>=463){if(track>0)position-=Math.round(delta*96/(CHAT_BAR_Y-box.y)*limit/track);}
        else position+=Math.round(delta*96/(CHAT_BAR_Y-box.y));
        chatOffset=limit-Math.max(0,Math.min(limit,position));return true;
    }

    void setChatMedia(java.util.function.Supplier<StreamLoader> source){chatMedia=source;}

    void setCacheFont(CacheFont font){cacheFont=font;}
    private void chatText(Canvas canvas,String label,float x,float y,float width,float size,int color){
        Bitmap glyphs=cacheFont==null?null:cacheFont.draw(1,false,label,color);
        if(glyphs==null){fitted(canvas,label,x,y,width,size,color);return;}
        canvas.save();canvas.clipRect(x,y-glyphs.getHeight(),x+width,y+3);
        canvas.drawBitmap(glyphs,x,y-glyphs.getHeight()+3,null);canvas.restore();
    }

    static final int MENU_WIDTH = 210;
    static final int MENU_HEADER = 28;
    static final int MENU_ROW = 29;
    private final Typeface heading = Typeface.create(Typeface.SERIF, Typeface.BOLD);
    interface Items {
        String name(int id);
        Bitmap icon(int id);
    }

    private static final int GOLD = 0xffd4a863;
    private static final int TEXT = 0xfff5e5c7;
    private static final int MUTED = 0xffbaa98c;
    private static final int BRONZE = 0xff81643f;
    private static final int DARK = 0xff1d1a16;
    private static final String[] TITLES = {"Minimap", "Skills", "Inventory", "Equipment", "Combat", "Prayer", "Magic", "Quest journal"};
    private static final String[] TABS = {"Map", "Skills", "Pack", "Gear", "Combat", "Prayer", "Magic", "Quests"};
    private static final String[] SKILLS = {"Attack", "Defence", "Strength", "Hitpoints", "Ranged",
            "Prayer", "Magic", "Cooking", "Woodcutting", "Fletching", "Fishing", "Firemaking",
            "Crafting", "Smithing", "Mining", "Herblore", "Agility", "Thieving", "Slayer",
            "Farming", "Runecraft"};

    static String skillName(int skill){
        return skill>=0&&skill<SKILLS.length?SKILLS[skill]:"Skill";
    }

    private StreamLoader sidebarArchive;
    private Bitmap sidebarBackground, tabHighlight, tabTop, tabBottom, compass, mapBackground;
    private int cameraYaw;
    private String auxiliaryTitle;
    void setAuxiliaryTitle(String title){auxiliaryTitle=title;}
    private String prayerPoints="—", runEnergy="—";
    void setPlayerStatus(String prayer,String energy){prayerPoints=prayer;runEnergy=energy;}
    void setCameraYaw(int yaw){cameraYaw=yaw&2047;}
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();
    private final Items items;

    MobileHud(Items items) {
        this.items = items;
    }

    void draw(Canvas canvas, HudLayout.Tab tab, String status, TitleAssets assets, Bitmap minimap,
              boolean overhead, String movement, String instruction, String sceneError,
              ArrayDeque<String> messages, String[] dialogue, boolean collapsed, String[] options) {
        panel(canvas, 547, 5, 214, 292, 12, 0xff3a3024, DARK, BRONZE);
        StreamLoader media=chatMedia==null?null:chatMedia.get();
        if(media!=sidebarArchive){
            sidebarArchive=media;
            sidebarBackground=media==null?null:OriginalInterface.decodeSprite(media,"invback,0");
            tabHighlight=media==null?null:OriginalInterface.decodeSprite(media,"redstone2,0");
            tabTop=media==null?null:OriginalInterface.decodeSprite(media,"backhmid1,0");
            tabBottom=media==null?null:OriginalInterface.decodeSprite(media,"backhmid2,0");
            compass=media==null?null:OriginalInterface.decodeSprite(media,"compass,0");
            mapBackground=media==null?null:OriginalInterface.decodeSprite(media,"mapback,0");
        }
        if(tab!=HudLayout.Tab.MAP&&sidebarBackground!=null){
            paint.setColor(0xffffffff);
            canvas.drawBitmap(sidebarBackground,null,new android.graphics.Rect(550,42,759,295),paint);
        }
        text(canvas,auxiliaryTitle==null?TITLES[tab.ordinal()]:auxiliaryTitle,628,29,19,TEXT,Paint.Align.CENTER,true);
        HudLayout.Box more=HudLayout.MORE;
        panel(canvas,more.x,more.y,more.width,more.height,7,0xff44392b,DARK,BRONZE);
        text(canvas,"More",735,27,13,TEXT,Paint.Align.CENTER,true);
        switch (tab) {
            case MAP:
                map(canvas, minimap, overhead, field(status, "HP "), movement);
                break;
            case SKILLS:
                if(options==null||options.length>0)skills(canvas, field(status, "Levels ").split(","), assets);
                break;
            case INVENTORY:
                if(options!=null)inventory(canvas, field(status, "Inventory ").split(","));
                break;
            case EQUIPMENT:
                if(options!=null)equipment(canvas, field(status, "Equipment ").split(","));
                break;
            default:
                for(int i=0;i<options.length;i++){
                    HudLayout.Box box=HudLayout.option(i);
                    well(canvas,box);
                    fitted(canvas,options[i],box.x+4,box.y+18,box.width-8,11,TEXT);
                }
                break;
        }
        for (int i = 0; i < TABS.length; i++) {
            HudLayout.Box box = HudLayout.tab(i);
            boolean active = auxiliaryTitle==null && i == tab.ordinal();
            Bitmap tabBackground=i<4?tabTop:tabBottom;
            if(tabBackground!=null){
                paint.setColor(0xffffffff);
                // The cached backhmid sprites are full strips, not individual buttons.
                int left=tabBackground.getWidth()*(i%4)/4;
                int right=tabBackground.getWidth()*(i%4+1)/4;
                canvas.drawBitmap(tabBackground,new android.graphics.Rect(left,0,right,tabBackground.getHeight()),new android.graphics.Rect(box.x,box.y,box.x+box.width,box.y+box.height),paint);
            }else panel(canvas, box.x, box.y, box.width, box.height, 8,
                    active ? 0xff765336 : 0xff403429, active ? 0xff46301e : DARK,
                    active ? GOLD : BRONZE);
            if(active&&tabHighlight!=null){
                paint.setColor(0xffffffff);
                canvas.drawBitmap(tabHighlight,null,new android.graphics.Rect(box.x,box.y,box.x+box.width,box.y+box.height),paint);
            }
            if (assets != null && assets.tabs[i] != null) {
                sprite(canvas, assets.tabs[i], box.x + box.width / 2f, box.y + 9, 15, 14);
            } else {
                text(canvas, TABS[i].substring(0, 1), box.x + box.width / 2f, box.y + 14,
                        13, GOLD, Paint.Align.CENTER, true);
            }
            text(canvas, TABS[i], box.x + box.width / 2f, box.y + 26, 10,
                    active ? TEXT : MUTED, Paint.Align.CENTER, false);
        }
        if(collapsed){
            footerButton(canvas,HudLayout.CHAT_OPEN,dialogue.length==0?"Open chat":"Open dialogue");
            footerButton(canvas,HudLayout.LOGOUT_CLOSED,"Disconnect");
        }else{
            chat(canvas,messages,instruction,sceneError,dialogue);
            footerButton(canvas,HudLayout.CHAT_TOGGLE,"Hide chat");
        }
    }

    private void map(Canvas canvas, Bitmap minimap, boolean overhead, String hp, String movement) {
        HudLayout.Box box = HudLayout.MAP;
        float cx = box.x + box.width / 2f;
        float cy = box.y + box.height / 2f;
        if(mapBackground!=null){
            paint.setColor(0xffffffff);
            canvas.drawBitmap(mapBackground,null,new android.graphics.Rect(box.x,box.y,box.x+box.width,box.y+box.height),paint);
        }else{
            paint.setColor(0xff161411);
            canvas.drawCircle(cx, cy, 81, paint);
            paint.setColor(BRONZE);
            canvas.drawCircle(cx, cy, 79, paint);
        }
        paint.setColor(0xff252d21);
        canvas.drawCircle(cx, cy, 74, paint);
        if (minimap != null) {
            path.rewind();
            path.addCircle(cx, cy, 74, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(path);
            rect.set(cx - 74, cy - 74, cx + 74, cy + 74);
            paint.setFilterBitmap(false);
            canvas.drawBitmap(minimap, null, rect, paint);
            paint.setFilterBitmap(true);
            canvas.restore();
        }
        paint.setColor(0xffffffff);
        canvas.drawRect(cx-1,cy-1,cx+2,cy+2,paint);
        if(compass!=null){
            canvas.save();
            float centerX=box.x+16.5f,centerY=box.y+16.5f;
            path.rewind();path.addCircle(centerX,centerY,16.5f,Path.Direction.CW);
            canvas.clipPath(path);
            canvas.rotate(-cameraYaw*360f/2048f,centerX,centerY);
            canvas.drawBitmap(compass,null,new android.graphics.Rect(box.x,box.y,box.x+33,box.y+33),paint);
            canvas.restore();
        }else text(canvas, "N", cx, box.y + 19, 13, TEXT, Paint.Align.CENTER, true);
        text(canvas, hp.isEmpty() || hp.equals("0") ? "HP —" : "HP " + hp,
                558, 221, 11, TEXT, Paint.Align.LEFT, true);
        text(canvas,"Prayer "+prayerPoints,654,221,11,TEXT,Paint.Align.CENTER,true);
        text(canvas,"Run "+runEnergy,750,221,11,TEXT,Paint.Align.RIGHT,true);
        text(canvas, overhead ? "Tap map to return to 3D" : "Tap map to expand",
                654, 242, 12, MUTED, Paint.Align.CENTER, false);

        HudLayout.Box rotate = HudLayout.ROTATE;
        panel(canvas, rotate.x, rotate.y, rotate.width, rotate.height, 7, 0xff44392b, DARK, BRONZE);
        text(canvas, "↻  Rotate camera", 654, 269, 14, TEXT, Paint.Align.CENTER, true);
        text(canvas, movement, 654, 285, 10, MUTED, Paint.Align.CENTER, false);
    }

    private void skills(Canvas canvas, String[] levels, TitleAssets assets) {
        for (int i = 0; i < SKILLS.length; i++) {
            HudLayout.Box box = HudLayout.skill(i);
            well(canvas, box);
            Bitmap icon=assets==null||i>=assets.skills.length?null:assets.skills[i];
            if(icon!=null)sprite(canvas,icon,box.x+12,box.y+17,18,20);
            else skillGlyph(canvas,i,box.x+11,box.y+17);
            int start=box.x+22;
            float available=box.x+box.width-start-3;
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(9);
            float size=Math.min(9,9*available/Math.max(1,paint.measureText(SKILLS[i])));
            text(canvas,SKILLS[i],start,box.y+12,size,MUTED,Paint.Align.LEFT,false);
            String level = i < levels.length ? levels[i] : "";
            text(canvas, level.isEmpty() || level.equals("0") ? "—" : level,
                    start, box.y + 28, 15, GOLD, Paint.Align.LEFT, true);
        }
    }

    private void skillGlyph(Canvas canvas,int skill,float x,float y){
        if(skill<18){
            text(canvas,SKILLS[skill].substring(0,2),x,y+4,10,GOLD,Paint.Align.CENTER,true);
            return;
        }
        canvas.save();
        canvas.translate(x,y);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.4f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        if(skill==18){
            paint.setColor(0xffdd997f);
            canvas.drawCircle(0,0,6,paint);
            canvas.drawCircle(0,0,2,paint);
            canvas.drawLine(0,-8,0,-4,paint);
            canvas.drawLine(-8,0,-4,0,paint);
            canvas.drawLine(8,0,4,0,paint);
        }else if(skill==19){
            paint.setColor(0xff96c17a);
            path.rewind();
            path.moveTo(0,7);path.lineTo(0,-1);path.quadTo(0,-6,6,-7);
            path.quadTo(7,-1,0,1);path.quadTo(-6,0,-6,-5);path.quadTo(-2,-5,0,0);
            canvas.drawPath(path,paint);
        }else{
            paint.setColor(0xffadacf3);
            path.rewind();
            path.moveTo(0,-8);path.lineTo(6,-3);path.lineTo(4,6);path.lineTo(-4,6);
            path.lineTo(-6,-3);path.close();
            canvas.drawPath(path,paint);
            canvas.drawLine(-2,1,3,-2,paint);
            canvas.drawLine(-2,1,1,3,paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
        canvas.restore();
    }

    private void inventory(Canvas canvas, String[] slots) {
        for (int i = 0; i < 28; i++) {
            HudLayout.Box box = HudLayout.inventory(i);
            well(canvas, box);
            drawItem(canvas, box, slot(slots, i), null);
        }
    }

    private void equipment(Canvas canvas, String[] slots) {
        for (int i = 0; i < HudLayout.GEAR_IDS.length; i++) {
            HudLayout.Box box = HudLayout.gear(i);
            well(canvas, box);
            drawItem(canvas, box, slot(slots, HudLayout.GEAR_IDS[i]), HudLayout.GEAR_NAMES[i]);
        }
    }

    private void drawItem(Canvas canvas, HudLayout.Box box, Item item, String category) {
        float cx = box.x + box.width / 2f;
        if (category != null) {
            text(canvas, category, cx, box.y + box.height - 7, 10, MUTED, Paint.Align.CENTER, false);
        }
        if (item == null) {
            if (category != null) {
                paint.setColor(0xff66523a);
                float cy = box.y + 20;
                path.rewind();
                path.moveTo(cx, cy - 5);
                path.lineTo(cx + 5, cy);
                path.lineTo(cx, cy + 5);
                path.lineTo(cx - 5, cy);
                path.close();
                canvas.drawPath(path, paint);
            }
            return;
        }
        float cy = box.y + (category == null ? 16 : 19);
        Bitmap icon = items.icon(item.id);
        if (icon != null) {
            sprite(canvas, icon, cx, cy, 30, 30);
        } else {
            fitted(canvas, items.name(item.id), box.x + 3, cy + 3, box.width - 6, 10, TEXT);
        }
        if (item.quantity > 1) {
            fitted(canvas, Integer.toString(item.quantity), box.x + 3, box.y + box.height - 4,
                    box.width - 6, 10, GOLD);
        }
    }

    private void originalChatLine(Canvas canvas,String line,int baseline,StreamLoader archive){
        int color=0xff000000;
        if(line.endsWith(":tradereq:")&&line.indexOf(':')>0){line=line.substring(0,line.indexOf(':'))+" wishes to trade with you.";color=0xff800080;}
        else if(line.endsWith(":duelreq:")&&line.indexOf(':')>0){line=line.substring(0,line.indexOf(':'))+" wishes to duel with you.";color=0xff7e3200;}
        else if(line.endsWith(":chalreq:")&&line.indexOf(':')>0){int split=line.indexOf(':');line=line.substring(0,split)+" "+line.substring(split+1,line.length()-9);color=0xff7e3200;}
        boolean publicMessage=line.startsWith("@pub@");
        if(publicMessage)line=line.substring(5);
        if((publicMessage||line.startsWith("From "))&&line.indexOf(':')>(publicMessage?0:5)){
            int split=line.indexOf(':');String sender=line.substring(publicMessage?0:5,split);
            int x=4;
            Bitmap prefix=publicMessage||cacheFont==null?null:cacheFont.draw(1,false,"From ",0xff000000);
            if(prefix!=null){canvas.drawBitmap(prefix,x,baseline-prefix.getHeight()+3,null);x+=prefix.getWidth()-3;}
            else if(!publicMessage){chatText(canvas,"From ",x,baseline,455,12,0xff000000);x+=28;}
            if(sender.startsWith("@cr1@")||sender.startsWith("@cr2@")){
                Bitmap crown=OriginalInterface.decodeSprite(archive,sender.startsWith("@cr1@")?"mod_icons,0":"mod_icons,1");
                if(crown!=null){canvas.drawBitmap(crown,x,baseline-12,null);x+=14;}
                sender=sender.substring(5);
            }
            Bitmap name=cacheFont==null?null:cacheFont.draw(1,false,sender+": ",0xff000000);
            if(name!=null){canvas.drawBitmap(name,x,baseline-name.getHeight()+3,null);x+=name.getWidth()-3;}
            else {chatText(canvas,sender+": ",x,baseline,455-x,12,0xff000000);x+=sender.length()*6+8;}
            chatText(canvas,line.substring(split+1).trim(),x,baseline,455-x,12,publicMessage?0xff0000ff:0xff800000);
        }else chatText(canvas,line,4,baseline,455,12,color);
    }
    int chatModeAt(int x,int y){
        HudLayout.Box box=HudLayout.CHAT;
        if(chatModeBackground==null||y<CHAT_BAR_Y||y>=CHAT_BAR_Y+CHAT_BAR_HEIGHT||x<box.x||x>=box.x+box.width)return -1;
        float px=(x-box.x)*516f/box.width;
        if(px>=6&&px<=106)return 0;
        if(px>=135&&px<=235)return 1;
        if(px>=273&&px<=373)return 2;
        return -1;
    }
    private void modeLabel(Canvas canvas,String label,int x,int baseline,int color){
        Bitmap glyphs=cacheFont==null?null:cacheFont.draw(1,true,label,color);
        if(glyphs!=null)canvas.drawBitmap(glyphs,x-glyphs.getWidth()/2f,baseline-glyphs.getHeight()+3,null);
        else text(canvas,label,x,baseline,12,color,Paint.Align.CENTER,false);
    }
    private void drawChatModes(Canvas canvas,HudLayout.Box box){
        if(chatModeBackground==null)return;
        canvas.save();canvas.translate(box.x,CHAT_BAR_Y);canvas.scale(box.width/516f,CHAT_BAR_HEIGHT/32f);
        canvas.drawBitmap(chatModeBackground,null,new android.graphics.Rect(0,0,516,32),null);
        String[] labels={"Public chat","Private chat","Trade/compete"},modes={"On","Friends","Off","Hide"};
        int[] centers={55,184,324},colors={0xff00ff00,0xffffff00,0xffff0000,0xff00ffff};
        for(int i=0;i<3;i++){modeLabel(canvas,labels[i],centers[i],14,0xffffffff);modeLabel(canvas,modes[chatModes[i]],centers[i],27,colors[chatModes[i]]);}
        canvas.restore();
    }
    private void chat(Canvas canvas, ArrayDeque<String> messages, String instruction, String sceneError, String[] dialogue) {
        HudLayout.Box box = HudLayout.CHAT;
        StreamLoader archive=chatMedia==null?null:chatMedia.get();
        if(archive!=chatArchive){chatArchive=archive;chatBackground=OriginalInterface.decodeSprite(archive,"chatback,0");chatModeBackground=OriginalInterface.decodeSprite(archive,"backbase1,0");}
        if(chatBackground!=null){
            canvas.save();canvas.translate(box.x,box.y);canvas.scale(box.width/479f,(CHAT_BAR_Y-box.y)/96f);
            canvas.drawBitmap(chatBackground,null,new android.graphics.Rect(0,0,479,96),null);
            canvas.save();canvas.clipRect(0,0,463,77);
            if(dialogue.length>0){
                for(int i=0;i<Math.min(5,dialogue.length);i++)chatText(canvas,dialogue[i],4,14+i*14,455,12,0xff000000);
            }else if(!sceneError.isEmpty())chatText(canvas,sceneError,4,70,455,12,0xff000000);
            else{
                Iterator<String> entries=messages.descendingIterator();
                chatOffset=Math.max(0,Math.min(Math.max(78,visibleChatCount(messages)*14+7)-77,chatOffset));
                for(int i=0;entries.hasNext();){String line=entries.next();if(!visibleChat(line))continue;int baseline=70-i++*14+chatOffset;if(baseline>=14&&baseline<=74)originalChatLine(canvas,line,baseline,archive);}
            }
            canvas.restore();
            int maximum=Math.max(78,visibleChatCount(messages)*14+7);
            chatScrollbar.draw(canvas,archive,463,0,77,maximum,maximum-77-chatOffset);
            paint.setColor(0xff000000);canvas.drawLine(0,77,479,77,paint);
            chatText(canvas,dialogue.length>0?"Click to continue":"Click to open chat",4,90,455,12,0xff000080);
            canvas.restore();
            drawChatModes(canvas,box);
        }else{
        panel(canvas, box.x, box.y, box.width, box.height, 10, 0xff382d23, 0xff221d18, BRONZE);
        text(canvas, dialogue.length > 0 ? "Dialogue" : "Game chat", box.x + 14, box.y + 25, 17, GOLD, Paint.Align.LEFT, true);
        text(canvas, dialogue.length > 0 ? "Open ›" : "History ›", box.x + box.width - 13, box.y + 25,
                13, TEXT, Paint.Align.RIGHT, false);
        paint.setColor(0xff57432e);
        canvas.drawLine(box.x + 12, box.y + 33, box.x + box.width - 12, box.y + 33, paint);
        Iterator<String> newest = messages.descendingIterator();
        if (dialogue.length > 0) {
            for (int i = 0; i < Math.min(2, dialogue.length); i++) {
                chatText(canvas, dialogue[i], box.x + 14, box.y + 54 + i * 20, box.width - 28, 14, TEXT);
            }
        } else if (!sceneError.isEmpty()) {
            chatText(canvas, sceneError, box.x + 14, box.y + 54, box.width - 28, 13, GOLD);
        } else if (newest.hasNext()) {
            String latest = newest.next();
            if (newest.hasNext()) {
                chatText(canvas, newest.next(), box.x + 14, box.y + 54, box.width - 28, 13, MUTED);
            }
            chatText(canvas, latest, box.x + 14, box.y + 74, box.width - 28, 14, TEXT);
        } else {
            text(canvas, "No messages yet", box.x + 14, box.y + 62, 14, MUTED, Paint.Align.LEFT, false);
        }
        if (!instruction.isEmpty()) {
            chatText(canvas, instruction, box.x + 14, box.y + 101, box.width - 28, 13, GOLD);
        }

        }

        HudLayout.Box logout = HudLayout.LOGOUT;
        panel(canvas, logout.x, logout.y, logout.width, logout.height, 8,
                0xff4e3428, 0xff2f241c, BRONZE);
        text(canvas, "Disconnect", logout.x + logout.width / 2f,
                logout.y + 28, 14, TEXT, Paint.Align.CENTER, true);
    }

    private void footerButton(Canvas canvas,HudLayout.Box box,String label){
        panel(canvas,box.x,box.y,box.width,box.height,8,0xff48382a,DARK,BRONZE);
        text(canvas,label,box.x+box.width/2f,box.y+box.height/2f+5,14,TEXT,Paint.Align.CENTER,true);
    }

    int menuWidth(String[] labels){
        int width=menuLabelWidth("Choose Option");
        if(labels!=null)for(String label:labels)width=Math.max(width,menuLabelWidth(label));
        return Math.min(765,Math.max(100,width+8));
    }
    private int menuLabelWidth(String label){
        Bitmap glyphs=cacheFont==null?null:cacheFont.draw(2,false,label,0xffffffff);
        if(glyphs!=null)return glyphs.getWidth()-3;
        paint.setTypeface(Typeface.DEFAULT);paint.setTextSize(14);
        return (int)Math.ceil(paint.measureText(label.replaceAll("@[a-zA-Z0-9]{3}@","")));
    }

    void drawMenu(Canvas canvas, int x, int y, String title, String[] labels) {
        int width=menuWidth(labels);
        int height=MENU_HEADER+labels.length*MENU_ROW;
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xff5d5447);
        canvas.drawRect(x,y,x+width,y+height,paint);
        paint.setColor(0xff000000);
        canvas.drawRect(x+1,y+1,x+width-1,y+MENU_HEADER-2,paint);
        paint.setStyle(Paint.Style.STROKE);
        canvas.drawRect(x+1,y+MENU_HEADER,x+width-1,y+height-1,paint);
        paint.setStyle(Paint.Style.FILL);
        menuText(canvas,"Choose Option",x+3,y+MENU_HEADER-8,0xff5d5447,false,width);
        for(int i=0;i<labels.length;i++){
            menuText(canvas,labels[i],x+3,y+MENU_HEADER+i*MENU_ROW+20,0xffffffff,true,width);
        }
    }

    private void menuText(Canvas canvas,String label,int x,int baseline,int color,boolean shadow,int width){
        Bitmap glyphs=cacheFont==null?null:cacheFont.draw(2,shadow,label,color);
        if(glyphs==null){fitted(canvas,label,x,baseline,width-6,14,color);return;}
        canvas.save();canvas.clipRect(x,baseline-glyphs.getHeight(),x+width-6,baseline+3);
        canvas.drawBitmap(glyphs,x,baseline-glyphs.getHeight()+3,null);canvas.restore();
    }

    static String field(String status, String prefix) {
        if (status.startsWith("WORLD:")) status = status.substring(6);
        for (String field : status.split(" \\| ")) {
            if (field.startsWith(prefix)) return field.substring(prefix.length());
        }
        return "";
    }

    static Item slot(String[] slots, int index) {
        if (index < 0 || index >= slots.length) return null;
        String value = slots[index];
        int colon = value.indexOf(':');
        if (colon < 1) return null;
        try {
            int id = Integer.parseInt(value.substring(0, colon));
            int quantity = Integer.parseInt(value.substring(colon + 1));
            return id >= 0 && quantity > 0 ? new Item(id, quantity) : null;
        } catch (NumberFormatException invalid) {
            return null;
        }
    }

    static final class Item {
        final int id, quantity;
        Item(int id, int quantity) {
            this.id = id;
            this.quantity = quantity;
        }
    }

    private void well(Canvas canvas, HudLayout.Box box) {
        panel(canvas, box.x, box.y, box.width, box.height, 5, 0xff201b16, 0xff392f24, 0xff665139);
    }

    private void panel(Canvas canvas, float x, float y, float w, float h, float radius,
                       int top, int bottom, int border) {
        rect.set(x, y, x + w, y + h);
        paint.setColor(border);
        canvas.drawRoundRect(rect, radius, radius, paint);
        rect.inset(1.5f, 1.5f);
        paint.setShader(new LinearGradient(0, y, 0, y + h, top, bottom, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, radius - 1, radius - 1, paint);
        paint.setShader(null);
    }

    private void sprite(Canvas canvas, Bitmap bitmap, float x, float y, float w, float h) {
        if (bitmap == null) return;
        float scale = Math.min(w / bitmap.getWidth(), h / bitmap.getHeight());
        float halfW = bitmap.getWidth() * scale / 2;
        float halfH = bitmap.getHeight() * scale / 2;
        rect.set(x - halfW, y - halfH, x + halfW, y + halfH);
        canvas.drawBitmap(bitmap, null, rect, paint);
    }

    private void fitted(Canvas canvas, String value, float x, float y, float width, float size, int color) {
        paint.setTypeface(Typeface.DEFAULT);
        paint.setTextSize(size);
        int count = paint.breakText(value, true, width, null);
        if (count < value.length()) {
            count = paint.breakText(value, true, width - paint.measureText("…"), null);
            value = value.substring(0, count) + "…";
        }
        text(canvas, value, x, y, size, color, Paint.Align.LEFT, false);
    }

    private void text(Canvas canvas, String value, float x, float y, float size, int color,
                      Paint.Align align, boolean strong) {
        paint.setColor(color);
        paint.setTypeface(strong ? heading : Typeface.DEFAULT);
        paint.setTextSize(size);
        paint.setTextAlign(align);
        canvas.drawText(value, x, y, paint);
    }
}
