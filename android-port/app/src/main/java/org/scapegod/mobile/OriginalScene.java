package org.scapegod.mobile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Bridges the installed cache and mobile world position to the software scene graph. */
final class OriginalScene {
    private static final int REGION_SIZE = 64;
    private static final int SCENE_SIZE = 104;
    private int cameraPitch = 288;
    private int cameraYaw = -1;
    private float cameraZoom = 14;
    private int sceneObjectRevision = -1;
    private final Map<Integer,Background> mapSprites=new HashMap<>();
    private StreamLoader minimapArchive;
    private TextDrawingArea[] interfaceFonts;
    StreamLoader interfaceMedia(){return minimapArchive;}
    private final android.graphics.Bitmap[] hintSprites=new android.graphics.Bitmap[2];
    android.graphics.Bitmap hintSprite(int index){
        if(index<0||index>=hintSprites.length||minimapArchive==null)return null;
        if(hintSprites[index]==null)hintSprites[index]=OriginalInterface.decodeSprite(minimapArchive,"headicons_hint,"+index);
        return hintSprites[index];
    }
    int[] groundHint(ServerUi.Snapshot ui){
        if(ui==null||ui.hintType!=2||scenePlane<0||tick%20>=10)return null;
        int x=(ui.hintX-baseX)*128+ui.hintOffsetX,y=(ui.hintY-baseY)*128+ui.hintOffsetY;
        if(x<128||y<128||x>=13056||y>=13056)return null;
        return project(x,y,groundHeight(x,y,scenePlane)-ui.hintHeight*2,viewportWidth,viewportHeight);
    }

    private final java.util.LinkedHashMap<String,android.graphics.Bitmap> fontImages=new java.util.LinkedHashMap<String,android.graphics.Bitmap>(128,0.75f,true){
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String,android.graphics.Bitmap> entry){return size()>512;}
    };
    android.graphics.Bitmap interfaceText(OriginalInterface widget,String label,int color){
        return cacheText(widget.fontIndex,widget.aBoolean268,label,color);
    }
    android.graphics.Bitmap cacheText(int fontIndex,boolean shadow,String label,int color){
        synchronized(OriginalScene.class){
            if(interfaceFonts==null||fontIndex<0||fontIndex>=interfaceFonts.length||label==null||label.isEmpty())return null;
            TextDrawingArea font=interfaceFonts[fontIndex];
            label=label.replaceAll("[^\\x00-\\xFF]","?");
            String key=fontIndex+":"+color+":"+shadow+":"+label;
            android.graphics.Bitmap cached=fontImages.get(key);if(cached!=null)return cached;
            int width=Math.max(2,font.getTextWidth(label)+3),height=font.anInt1497+4;
            if(width>4096||height>128)return null;
            int[] old=DrawingArea.pixels;int ow=DrawingArea.width,oh=DrawingArea.height,tx=DrawingArea.topX,ty=DrawingArea.topY,bx=DrawingArea.bottomX,by=DrawingArea.bottomY,cx=DrawingArea.centerX,cy=DrawingArea.centerY,a=DrawingArea.anInt1387;
            int[] image=new int[width*height];java.util.Arrays.fill(image,0x010203);
            try{
                DrawingArea.initDrawingArea(height,width,image);
                font.textLeftShadow(shadow,0,color&0xffffff,label,font.anInt1497);
                for(int i=0;i<image.length;i++)image[i]=image[i]==0x010203?0:image[i]|0xff000000;
                android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(image,width,height,android.graphics.Bitmap.Config.ARGB_8888);
                fontImages.put(key,bitmap);return bitmap;
            }finally{
                DrawingArea.pixels=old;DrawingArea.width=ow;DrawingArea.height=oh;DrawingArea.topX=tx;DrawingArea.topY=ty;DrawingArea.bottomX=bx;DrawingArea.bottomY=by;DrawingArea.centerX=cx;DrawingArea.centerY=cy;DrawingArea.anInt1387=a;
            }
        }
    }

    android.graphics.Bitmap overheadSpeech(Target target){
        synchronized(OriginalScene.class){
            if(interfaceFonts==null||target.overheadText.isEmpty())return null;
            TextDrawingArea font=interfaceFonts[2];
            String label=target.overheadText.replaceAll("[^\\x00-\\xFF]","?");
            int age=Math.max(0,Math.min(149,target.overheadAge)),effect=target.overheadEffect;
            int color=0xffff00;
            int[] colors={0xffff00,0xff0000,0x00ff00,0x00ffff,0xff00ff,0xffffff};
            switch(target.overheadColor){
                case 0:case 1:case 2:case 3:case 4:case 5:color=colors[target.overheadColor];break;
                case 6:color=tick%20>=10?0xffff00:0xff0000;break;
                case 7:color=tick%20>=10?0x00ffff:255;break;
                case 8:color=tick%20>=10?0x80ff80:45056;break;
                case 9:color=age<50?0xff0000+1280*age:age<100?0xffff00-0x50000*(age-50):0x00ff00+5*(age-100);break;
                case 10:color=age<50?0xff0000+5*age:age<100?0xff00ff-0x50000*(age-50):255+0x50000*(age-100)-5*(age-100);break;
                case 11:color=age<50?0xffffff-0x50005*age:age<100?0x00ff00+0x50005*(age-50):0xffffff-0x50000*(age-100);break;
            }
            int width=Math.max(104,font.method384(label)+24),height=font.anInt1497+64,center=width/2,baseline=height-32;
            if(width>4096)return null;
            int[] old=DrawingArea.pixels;int ow=DrawingArea.width,oh=DrawingArea.height,tx=DrawingArea.topX,ty=DrawingArea.topY,bx=DrawingArea.bottomX,by=DrawingArea.bottomY,cx=DrawingArea.centerX,cy=DrawingArea.centerY,a=DrawingArea.anInt1387;
            int[] image=new int[width*height];java.util.Arrays.fill(image,0x010203);
            try{
                DrawingArea.initDrawingArea(height,width,image);
                for(int shadow=1;shadow>=0;shadow--){
                    int y=baseline+shadow,c=shadow==1?0:color;
                    switch(effect){
                        case 1:font.method386(c,label,center,tick,y);break;
                        case 2:font.method387(center,label,tick,y,c);break;
                        case 3:font.method388(age,label,tick,y,center,c);break;
                        case 4:
                            DrawingArea.setDrawingArea(height,center-50,center+50,0);
                            font.textLeft(c,label,y,center+50-age*(font.method384(label)+100)/150);break;
                        case 5:
                            DrawingArea.setDrawingArea(baseline+5,0,width,baseline-font.anInt1497-1);
                            font.textCenter(c,label,y+(age<25?age-25:age>125?age-125:0),center);break;
                        default:font.textCenter(c,label,y,center);
                    }
                }
                for(int i=0;i<image.length;i++)image[i]=image[i]==0x010203?0:image[i]|0xff000000;
                return android.graphics.Bitmap.createBitmap(image,width,height,android.graphics.Bitmap.Config.ARGB_8888);
            }finally{
                DrawingArea.pixels=old;DrawingArea.width=ow;DrawingArea.height=oh;DrawingArea.topX=tx;DrawingArea.topY=ty;DrawingArea.bottomX=bx;DrawingArea.bottomY=by;DrawingArea.centerX=cx;DrawingArea.centerY=cy;DrawingArea.anInt1387=a;
            }
        }
    }

    private Background destinationFlag;
    private final Background[] clickCrosses=new Background[8];
    private int crossX,crossY,crossTick=-10000,crossType;
    static void markInteraction(){
        synchronized(OriginalScene.class){
            if(active!=null&&active.crossTick!=-10000){
                active.crossType=2;
                active.crossTick=tick;
            }
        }
    }

    private int destinationX,destinationY,destinationPlane=-1;
    static void markDestination(int x,int y,int plane){
        synchronized(OriginalScene.class){
            if(active!=null){active.destinationX=x;active.destinationY=y;active.destinationPlane=plane;}
        }
    }
    private final Map<Long, Motion> actorMotion = new HashMap<>();
    private final Map<PlayerAppearance, Model> remoteModels = new java.util.WeakHashMap<>();
    private final Map<Long, Model> appearanceModels = new java.util.LinkedHashMap<Long, Model>(260, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Long, Model> entry) { return size() > 260; }
    };
    private final Map<Integer, Model> lootModels = new HashMap<>();
    private final java.util.Set<Long> renderedPiles=new java.util.HashSet<>();
    private List<Target> targets = new ArrayList<>();
    private int[] minimap, fullMinimap;
    private int mapX, mapY, mapPlane=-1, mapRadius;
    private boolean mapDirty = true;
    private Map<Integer,Integer> groundModels = java.util.Collections.emptyMap();
    private Map<PlayerAppearance,int[][]> remoteGear = java.util.Collections.emptyMap();

    static final class Target {
        final int kind,id,x,y,plane,screenX,screenY,depth,damage,hp,maxHp,hitAge;
        final String name;
        String description;
        int prayerIcon=-1,skullIcon=-1,hitType,combatLevel=-1,team;
        String overheadText="";
        int overheadColor,overheadEffect,overheadAge,speechX,speechY,headX,headY,hitX,hitY;
        int[] hitAmounts=new int[4],hitTypes=new int[4];
        long[] hitExpiry=new long[4];
        long healthUntil;
        final String[] actions;
        Target(int kind,int id,int x,int y,int plane,int[] point,String name,String[] actions,
               int damage,int hp,int maxHp,int hitAge) {
            this.kind=kind;this.id=id;this.x=x;this.y=y;this.plane=plane;
            screenX=point[0];screenY=point[1];depth=point[2];
            this.name=name;this.actions=actions;this.damage=damage;this.hp=hp;this.maxHp=maxHp;this.hitAge=hitAge;
        }
    }

    private static final class Motion {
        int animationRevision=-1,hitRevision,actionStart,hitStart=-10000,motionStart,state,lastSeen;
        int graphicRevision,graphicStart;
        int overheadRevision,overheadStart=-10000,modelHeight;
        int fromX,fromY,toX,toY,moveStart,moveDuration;
        final java.util.ArrayDeque<int[]> path=new java.util.ArrayDeque<>();
        int pathRevision,pathTick,actionPathSteps,movementBacklog;
        int facingAngle, movementAngle;
        int rotation = -1, rotationTick;
    }

    private float brightness=.8f,appliedBrightness=-1;

    void setBrightness(float value){
        brightness=Math.max(.2f,Math.min(1.2f,value));
    }

    void configure(int yaw,int pitch,float zoom,Map<Integer,Integer> models,Map<PlayerAppearance,int[][]> gear) {
        cameraYaw=yaw;cameraPitch=Math.max(128,Math.min(383,pitch));cameraZoom=zoom;
        groundModels=models;remoteGear=gear;
    }
    List<Target> targets() {return new ArrayList<>(targets);}

    static final int[] VARBIT_MASKS = new int[32];
    static int[] settings;
    static int tick;
    private static OriginalScene active;
    private static final int[][] BODY_COLORS = {
        {6798, 107, 10283, 16, 4797, 7744, 5799, 4634, 33697, 22433, 2983, 54193},
        {8741, 12, 64030, 43162, 7735, 8404, 1701, 38430, 24094, 10153, 56621, 4783, 1341, 16578, 35003, 25239},
        {25238, 8742, 12, 64030, 43162, 7735, 8404, 1701, 38430, 24094, 10153, 56621, 4783, 1341, 16578, 35003},
        {4626, 11146, 6439, 12, 4758, 10270},
        {4550, 4537, 5681, 5673, 5790, 6806, 8076, 4574}
    };
    private static final int[] HAIR_COLORS = {9104, 10275, 7595, 3610, 7975, 8526, 918, 38802, 24466, 10145, 58654, 5027, 1457, 16565, 34991, 25486};
    static {
        for (int i = 0; i < VARBIT_MASKS.length; i++) {
            VARBIT_MASKS[i] = (int) ((1L << (i + 1)) - 1);
        }
    }

    private static final class ModelReadException extends RuntimeException {
        ModelReadException(IOException cause) {
            super(cause);
        }
    }

    private final File directory;
    private final Map<Integer, int[]> regions = new HashMap<>();
    private Decompressor models;
    private WorldController world;
    private byte[][][] tileFlags;
    private int[][][] heights;
    private int baseX, baseY, scenePlane = -1;
    private CollisionMap[] sceneCollision;
    static int[][] interactionRoute(int sx,int sy,WorldAction action) {
        synchronized(OriginalScene.class) {
            OriginalScene scene=active;
            if(scene==null||scene.sceneCollision==null||scene.scenePlane!=action.plane||action.plane<0||action.plane>=4)return null;
            int x=sx-scene.baseX,y=sy-scene.baseY,tx=action.x-scene.baseX,ty=action.y-scene.baseY;
            CollisionMap map=scene.sceneCollision[action.plane];
            int[][] result;
            switch(action.opcode){
                case 35:case 132:case 252:case 70:case 234:case 228:
                    // Original Game.method66: resolve the scene object's type and rotation.
                    if(scene.world==null||tx<0||ty<0||tx>=104||ty>=104)return null;
                    int[] hashes={scene.world.method300(action.plane,tx,ty),
                        scene.world.method301(action.plane,tx,ty),
                        scene.world.method302(action.plane,tx,ty),
                        scene.world.method303(action.plane,tx,ty)};
                    int info=-1;
                    for(int hash:hashes){
                        if(hash!=0&&((hash>>14)&0x7fff)==action.id){
                            info=scene.world.method304(action.plane,tx,ty,hash);
                            if(info!=-1)break;
                        }
                    }
                    if(info==-1)return null;
                    int type=info&31,rotation=(info>>6)&3;
                    if(type==10||type==11||type==22){
                        ObjectDef def=ObjectDef.forID(action.id);
                        if(def==null)return null;
                        int width=(rotation&1)==0?def.anInt744:def.anInt761;
                        int height=(rotation&1)==0?def.anInt761:def.anInt744;
                        int mask=def.anInt768;
                        if(rotation!=0)mask=((mask<<rotation)&15)+(mask>>(4-rotation));
                        result=OriginalRoute.find(map,x,y,tx,ty,0,0,height,width,mask,false);
                    }else result=OriginalRoute.find(map,x,y,tx,ty,type+1,rotation,0,0,0,false);
                    break;
                case 181:case 236:
                    result=OriginalRoute.find(map,x,y,tx,ty,0,0,0,0,0,false);
                    if(result==null)result=OriginalRoute.find(map,x,y,tx,ty,0,0,1,1,0,false);
                    break;
                case 155:case 17:case 21:case 72:case 131:
                case 39:case 73:case 139:case 128:case 249:
                    result=OriginalRoute.find(map,x,y,tx,ty,0,0,1,1,0,false);
                    break;
                default:return null;
            }
            if(result!=null)for(int[] point:result){point[0]+=scene.baseX;point[1]+=scene.baseY;}
            return result;
        }
    }

    static int playerTeam(PlayerAppearance appearance){
        synchronized(OriginalScene.class){
            if(active==null||appearance==null||appearance.npcId>=0)return 0;
            int team=0;
            for(int part:appearance.parts){
                if(part<512)continue;
                try{
                    ItemDef item=ItemDef.forID(part-512);
                    if(item!=null&&item.team!=0)team=item.team;
                }catch(RuntimeException unavailable){continue;}
            }
            return team;
        }
    }

    static int[][] activeRoute(int sx,int sy,int tx,int ty,int plane) {
        synchronized(OriginalScene.class) {
            return active==null?null:active.route(sx,sy,tx,ty,plane,true);
        }
    }


    // World-coordinate adapter for the original route search.
    int[][] route(int startX,int startY,int targetX,int targetY,int plane,boolean fallback) {
        synchronized(OriginalScene.class) {
            if(sceneCollision==null||scenePlane!=plane||plane<0||plane>=sceneCollision.length)return null;
            int[][] result=OriginalRoute.find(sceneCollision[plane],startX-baseX,startY-baseY,
                    targetX-baseX,targetY-baseY,0,0,0,0,0,fallback);
            if(result!=null)for(int[] point:result){point[0]+=baseX;point[1]+=baseY;}
            return result;
        }
    }

    private int viewportWidth, viewportHeight;
    private int[] pixels;
    private Model avatar;
    private int[] equipped;
    private int sequenceId = -1;
    private int frame;
    private int frameStart;
    private int localMovementAngle, localFacingAngle;
    private int localRotation = -1, localRotationTick;
    private int actionLoops;
    private int lastRepeatRevision;
    private PlayerAppearance lastAppearance;
    private int lastActionRevision = -1;
    private int actionDelayUntil;
    private boolean actionFinished;

    OriginalScene(File directory) {
        this.directory = directory;
    }

    private RandomAccessFile open(String suffix) throws IOException {
        return new RandomAccessFile(new File(directory, "main_file_cache." + suffix), "r");
    }

    private static StreamLoader archive(Decompressor index, int id) throws IOException {
        byte[] data = index.decompress(id);
        if (data == null) {
            throw new IOException("Missing cache archive " + id);
        }
        return new StreamLoader(data);
    }

    private static byte[] unpack(Decompressor index, int id) throws IOException {
        byte[] compressed = id == 65535 ? null : index.decompress(id);
        if (compressed == null) {
            return null;
        }
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed));
             ByteArrayOutputStream data = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[8192];
            for (int read; (read = gzip.read(chunk)) != -1;) {
                data.write(chunk, 0, read);
            }
            return data.toByteArray();
        }
    }

    private void initialize(RandomAccessFile data, int modelCount) throws IOException {
        try (RandomAccessFile archives = open("idx0"); RandomAccessFile animations = open("idx2")) {
            Decompressor index = new Decompressor(data, archives, 1);
            Stream map = new Stream(archive(index, 5).getDataForName("map_index"));
            while (map.currentOffset + 7 <= map.buffer.length) {
                int key = map.readUnsignedWord();
                regions.put(key, new int[]{map.readUnsignedWord(), map.readUnsignedWord()});
                map.readUnsignedByte();
            }
            StreamLoader config = archive(index, 2);
            Flo.unpackConfig(config);
            ItemDef.unpackConfig(config);
            ItemDef.mruNodes1.unlinkAll();
            ItemDef.mruNodes2.unlinkAll();
            EntityDef.unpackConfig(config);
            EntityDef.mruNodes.unlinkAll();
            Animation.unpackConfig(config);
            SpotAnim.unpackConfig(config);
            SpotAnim.aMRUNodes_415.unlinkAll();
            try{
                StreamLoader title=archive(index,1);
                interfaceFonts=new TextDrawingArea[]{new TextDrawingArea(false,"p11_full",title),new TextDrawingArea(false,"p12_full",title),new TextDrawingArea(false,"b12_full",title),new TextDrawingArea(true,"q8_full",title)};
            }catch(RuntimeException|IOException unavailable){interfaceFonts=null;}
            OriginalInterface.unpack(archive(index,3));
            minimapArchive=archive(index,4);
            try{destinationFlag=new Background(minimapArchive,"mapmarker",0);}catch(RuntimeException unavailable){destinationFlag=null;}
            destinationPlane=-1;
            for(int i=0;i<8;i++){try{clickCrosses[i]=new Background(minimapArchive,"cross",i);}catch(RuntimeException unavailable){clickCrosses[i]=null;}}
            crossType=0;
            mapSprites.clear();
            ObjectDef.unpackConfig(config);
            IDK.unpackConfig(config);
            Varp.unpackConfig(config);
            VarBit.unpackConfig(config);
            settings = new int[Varp.cache.length];
            Class36.method528(65535);
            Decompressor animationIndex = new Decompressor(data, animations, 3);
            for (int i = 0; i < animations.length() / 6; i++) {
                byte[] animation = unpack(animationIndex, i);
                if (animation != null) {
                    Class36.method529(animation);
                }
            }
            Texture.lowMem = false;
            WorldController.lowMem = false;
            ObjectManager.lowMem = false;
            ObjectDef.lowMem = false;
            Texture.method366();
            Texture.method368(archive(index, 6));
            Texture.method372(brightness);
            appliedBrightness=brightness;
            Texture.method367();
            Model.method459(modelCount, new OnDemandFetcherParent() {
                @Override public void method548(int id) {
                    try {
                        byte[] model = unpack(models, id);
                        if (model != null) {
                            Model.method460(model, id);
                        }
                    } catch (IOException error) {
                        throw new ModelReadException(error);
                    }
                }
            });
            ObjectDef.mruNodes1.unlinkAll();
            ObjectDef.mruNodes2.unlinkAll();
            scenePlane = -1;
            viewportWidth = 0;
            avatar = null;
            remoteModels.clear();
            appearanceModels.clear();
            lootModels.clear();
        }
    }

    private void loadRegion(RandomAccessFile data, int x, int y, int plane, LiveWorld.Snapshot live) throws IOException {
        int nextBaseX = (x / 8 - 6) * 8, nextBaseY = (y / 8 - 6) * 8;
        if(baseX!=nextBaseX||baseY!=nextBaseY){activeProjectiles.clear();projectileAges.clear();}
        baseX = nextBaseX;
        baseY = nextBaseY;
        tileFlags = new byte[4][SCENE_SIZE][SCENE_SIZE];
        heights = new int[4][SCENE_SIZE + 1][SCENE_SIZE + 1];
        world = new WorldController(heights);
        renderedPiles.clear();
        world.initToNull();
        ObjectManager builder = new ObjectManager(tileFlags, heights);
        ObjectManager.anInt131 = plane;
        CollisionMap[] collision = {new CollisionMap(), new CollisionMap(), new CollisionMap(), new CollisionMap()};
        List<byte[]> locations = new ArrayList<>();
        List<int[]> offsets = new ArrayList<>();
        List<int[]> missing = new ArrayList<>();
        boolean loaded = false;
        try (RandomAccessFile mapFile = open("idx4")) {
            Decompressor mapIndex = new Decompressor(data, mapFile, 5);
            for (int rx = baseX >> 6; rx <= (baseX + SCENE_SIZE - 1) >> 6; rx++) {
                for (int ry = baseY >> 6; ry <= (baseY + SCENE_SIZE - 1) >> 6; ry++) {
                    int dx = rx * REGION_SIZE - baseX;
                    int dy = ry * REGION_SIZE - baseY;
                    int[] ids = regions.get(rx << 8 | ry);
                    byte[] land = ids == null ? null : unpack(mapIndex, ids[0]);
                    if (land == null) {
                        missing.add(new int[]{dx, dy});
                        continue;
                    }
                    builder.method180(land, dy, dx, baseX, baseY, collision);
                    loaded = true;
                    byte[] objects = unpack(mapIndex, ids[1]);
                    if (objects != null) {
                        locations.add(objects);
                        offsets.add(new int[]{dx, dy});
                    }
                }
            }
        }
        if (!loaded) {
            throw new IOException("No cached terrain near " + x + "," + y);
        }
        for (int[] offset : missing) {
            builder.method174(offset[1], REGION_SIZE, REGION_SIZE, offset[0]);
        }
        for (int i = 0; i < locations.size(); i++) {
            int[] offset = offsets.get(i);
            builder.method190(offset[0], collision, offset[1], world, locations.get(i));
        }
        if(live!=null)applyObjects(live.objects,collision);
        builder.method171(collision, world);
        mapDirty=true;
        world.method275(0);
        sceneCollision = collision;
        scenePlane = plane;
    }

    private int groundHeight(int x, int y, int plane) {
        int tx = x >> 7;
        int ty = y >> 7;
        if (plane < 3 && (tileFlags[1][tx][ty] & 2) != 0) {
            plane++;
        }
        int[][] height = heights[plane];
        int fx = x & 127;
        int fy = y & 127;
        int south = (height[tx][ty] * (128 - fx) + height[tx + 1][ty] * fx) >> 7;
        int north = (height[tx][ty + 1] * (128 - fx) + height[tx + 1][ty + 1] * fx) >> 7;
        return (south * (128 - fy) + north * fy) >> 7;
    }

    // Original Game.method120, including the Android camera tile clamp.
    private int visiblePlane(int cameraX, int cameraY, int playerX, int playerY, int plane, int pitch) {
        int endX = playerX >> 7, endY = playerY >> 7;
        if (endX < 0 || endY < 0 || endX >= SCENE_SIZE || endY >= SCENE_SIZE) return plane;
        if ((tileFlags[plane][endX][endY] & 4) != 0) return plane;
        if (pitch >= 310) return 3;
        int x = Math.max(0, Math.min(SCENE_SIZE - 1, cameraX >> 7));
        int y = Math.max(0, Math.min(SCENE_SIZE - 1, cameraY >> 7));
        x = Math.max(endX - 5, Math.min(endX + 5, x));
        y = Math.max(endY - 5, Math.min(endY + 5, y));
        if ((tileFlags[plane][x][y] & 4) != 0) return plane;
        int dx = Math.abs(endX - x), dy = Math.abs(endY - y);
        if (dx == 0 && dy == 0) return 3;
        int accumulator = 32768;
        if (dx > dy) {
            int step = dy * 65536 / dx;
            while (x != endX) {
                x += Integer.compare(endX, x);
                if ((tileFlags[plane][x][y] & 4) != 0) return plane;
                accumulator += step;
                if (accumulator >= 65536) {
                    accumulator -= 65536;
                    y += Integer.compare(endY, y);
                    if ((tileFlags[plane][x][y] & 4) != 0) return plane;
                }
            }
        } else {
            int step = dx * 65536 / dy;
            while (y != endY) {
                y += Integer.compare(endY, y);
                if ((tileFlags[plane][x][y] & 4) != 0) return plane;
                accumulator += step;
                if (accumulator >= 65536) {
                    accumulator -= 65536;
                    x += Integer.compare(endX, x);
                    if ((tileFlags[plane][x][y] & 4) != 0) return plane;
                }
            }
        }
        return 3;
    }

    private Model player(int[] gear, WorldState.Actor actor, int[][] wornParts) {
        PlayerAppearance appearance = actor == null ? null : actor.appearance;
        if (appearance != null && appearance.npcId >= 0) {
            EntityDef def = EntityDef.forID(appearance.npcId);
            if(def==null)return null;
            if(actor.revision!=lastActionRevision){lastActionRevision=actor.revision;actionDelayUntil=tick+actor.delay;actionFinished=false;}
            int movement=actor.motion==0?def.anInt77:def.anInt67;
            int movingFrame=frameAt(movement,tick,true);
            int action=actionFrameAt(actor.animation,tick-actionDelayUntil,actor.local==null?-1:actor.local.repeatResetElapsed);
            if(action!=-1)return def.method164(movement==def.anInt77?-1:movingFrame,action,Animation.anims[actor.animation].anIntArray357);
            return def.method164(-1,movingFrame,null);
        }
        if (avatar == null || lastAppearance != appearance || (appearance == null && !Arrays.equals(equipped, gear))) {
            avatar = buildAvatar(appearance,gear,wornParts);
            lastAppearance=appearance;
            equipped=gear.clone();
        }
        if (avatar == null) return null;

        int motion = actor == null ? 0 : actor.local == null ? actor.motion : motion(actor.local).state;
        int movement = motion == 2 ? 824 : motion == 1 ? 819 : 808;
        if (appearance != null) {
            int id = directionalSequence(appearance, motion, localMovementAngle, localFacingAngle);
            if (id >= 0 && id < Animation.anims.length) movement = id;
        }
        boolean useAction = false;
        if (actor != null) {
            if (actor.revision != lastActionRevision) {
                lastActionRevision = actor.revision;
                actionDelayUntil = tick + actor.delay;
                actionFinished = false;
                sequenceId = -1;
            }
            if (actor.local != null && actor.local.repeatRevision != lastRepeatRevision) {
                lastRepeatRevision = actor.local.repeatRevision;
                actionLoops = 0;
            }
            useAction = !actionFinished && tick >= actionDelayUntil && actor.animation >= 0
                    && actor.animation < Animation.anims.length;
        }
        int animation = useAction ? actor.animation : movement;
        if (animation != sequenceId) {
            sequenceId = animation;
            frame = 0;
            actionLoops = 0;
            frameStart = tick;
        }
        if(animation<0||animation>=Animation.anims.length||Animation.anims[animation]==null||Animation.anims[animation].anInt352<=0){
            if(useAction){actionFinished=true;return player(gear,actor,wornParts);}
            return avatar;
        }
        Animation sequence = Animation.anims[animation];
        if (tick - frameStart > 100 || tick < frameStart) {
            frameStart = tick;
        }
        while (tick - frameStart > sequence.method258(frame)) {
            frameStart += Math.max(1, sequence.method258(frame) + (useAction ? 0 : 1));
            frame++;
            if (frame == sequence.anInt352) {
                if (useAction) {
                    frame -= sequence.anInt356;
                    actionLoops++;
                    if (actionLoops >= sequence.anInt362 || frame < 0 || frame >= sequence.anInt352) {
                        actionFinished = true;
                        return player(gear, actor, wornParts);
                    }
                } else {
                    frame = 0;
                }
            }
        }
        int transform = sequence.anIntArray353[frame];
        Model actionBase = useAction ? overrideAvatar(appearance, gear, wornParts, sequence, avatar) : avatar;
        Model pose = Model.aModel_1621;
        int movementFrame = useAction && (appearance == null ? motion != 0 : movement != appearance.stand) ? frameAt(movement, tick, true) : -1;
        pose.method464(actionBase, Class36.method532(transform) & Class36.method532(movementFrame));
        if (transform != -1 && movementFrame != -1) {
            pose.method471(sequence.anIntArray357, movementFrame, transform);
        } else if (transform != -1) {
            pose.method470(transform);
        }
        pose.method466();
        pose.anIntArrayArray1658 = null;
        pose.anIntArrayArray1657 = null;
        return pose;
    }

    private Model overrideAvatar(PlayerAppearance appearance, int[] gear, int[][] wornParts, Animation sequence, Model fallback) {
        if (appearance == null || (sequence.anInt360 < 0 && sequence.anInt361 < 0)) return fallback;
        Model model = buildAvatar(appearance, gear, wornParts, sequence);
        return model == null ? fallback : model;
    }

    private Model buildAvatar(PlayerAppearance appearance,int[] gear,int[][] wornParts) {
        return buildAvatar(appearance, gear, wornParts, null);
    }

    private static long appearanceKey(PlayerAppearance appearance, Animation override) {
        long key = 0L;
        for (int part : appearance.parts) {
            key <<= 4;
            if (part >= 256) key += part - 256;
        }
        if (appearance.parts[0] >= 256) key += (appearance.parts[0] - 256) >> 4;
        if (appearance.parts[1] >= 256) key += (appearance.parts[1] - 256) >> 8;
        for (int color : appearance.colors) key = (key << 3) + color;
        key = (key << 1) + appearance.gender;
        if (override != null) {
            if (override.anInt360 >= 0) key += (long)(override.anInt360 - appearance.parts[5]) << 40;
            if (override.anInt361 >= 0) key += (long)(override.anInt361 - appearance.parts[3]) << 48;
        }
        return key;
    }

    private Model buildAvatar(PlayerAppearance appearance,int[] gear,int[][] wornParts, Animation override) {
        boolean cacheable = appearance != null && appearance.parts[0] != 65535;
        long key = cacheable ? appearanceKey(appearance, override) : 0L;
        if (cacheable) {
            Model cached = appearanceModels.get(key);
            if (cached != null) return cached;
        }
        List<Model> parts = new ArrayList<>();
        if (appearance != null && appearance.parts[0] != 65535) {
            for (int i = 0; i < appearance.parts.length; i++) {
                int id = appearance.parts[i];
                int replacement = override == null ? -1 : i == 3 ? override.anInt361 : i == 5 ? override.anInt360 : -1;
                if (replacement >= 0) {
                    if (replacement >= 512) {
                        int itemId = replacement - 512;
                        if (itemId >= ItemDef.totalItems) return null;
                        ItemDef item = ItemDef.forID(itemId);
                        if (!item.method195(appearance.gender)) return null;
                        Model part = item.method196(appearance.gender);
                        if (part != null) parts.add(part);
                    } else if (replacement >= 256 && replacement - 256 < IDK.cache.length) {
                        IDK kit = IDK.cache[replacement - 256];
                        if (!kit.method537()) return null;
                        Model part = kit.method538();
                        if (part != null) parts.add(part);
                    }
                    continue;
                }
                if (id >= 256 && id < 512) {
                    if (id - 256 >= IDK.cache.length) return null;
                    IDK kit = IDK.cache[id - 256];
                    if (!kit.method537()) return null;
                    Model part = kit.method538();
                    if (part != null) parts.add(part);
                } else if (id >= 512) {
                    int itemId = id - 512;
                    if (itemId >= ItemDef.totalItems) return null;
                    ItemDef item = ItemDef.forID(itemId);
                    if (!item.method195(appearance.gender)) return null;
                    Model part = item.method196(appearance.gender);
                    if (part != null) parts.add(part);
                }
            }
        }
        if (parts.isEmpty()) {
            boolean[] body = new boolean[7];
            for (IDK kit : IDK.cache) {
                int type = kit.anInt657;
                if (type >= 0 && type < body.length && !body[type] && !kit.aBoolean662 && kit.method537()) {
                    Model part = kit.method538();
                    if (part != null) {
                        parts.add(part);
                        body[type] = true;
                    }
                }
            }
            for (int id : gear) {
                Model part = Model.method462(id);
                if (part != null) parts.add(part);
            }
        }
        if (parts.isEmpty()) return null;
        Model avatar = new Model(parts.size(), parts.toArray(new Model[0]));
        if (appearance != null) {
            for (int i = 0; i < BODY_COLORS.length; i++) {
                int color = appearance.colors[i];
                if (color > 0 && color < BODY_COLORS[i].length) {
                    avatar.method476(BODY_COLORS[i][0], BODY_COLORS[i][color]);
                    if (i == 1) avatar.method476(HAIR_COLORS[0], HAIR_COLORS[color]);
                }
            }
        }
        avatar.method469();
        avatar.method479(64, 850, -30, -50, -30, true);
        if (cacheable) appearanceModels.put(key, avatar);
        return avatar;
    }

    static int frameAt(int animation,int ticks,boolean loop) {
        if (Animation.anims==null || animation<0 || animation>=Animation.anims.length || ticks<0) return -1;
        Animation seq=Animation.anims[animation];
        if(seq==null || seq.anInt352<=0)return -1;
        int duration=0;
        for(int i=0;i<seq.anInt352;i++) duration+=seq.method258(i)+1;
        if(duration==0 || (!loop && ticks>=duration)) return -1;
        ticks%=duration;
        for(int i=0;i<seq.anInt352;i++) {
            ticks-=seq.method258(i)+1;
            if(ticks<0)return seq.anIntArray353[i];
        }
        return -1;
    }

    // Original Game.method101 action frame advancement and loop-back, evaluated from elapsed ticks.
    static int actionFrameAt(int animation, int elapsed) {
        return actionFrameAt(animation, elapsed, -1);
    }

    static int actionFrameAt(int animation, int elapsed, int resetElapsed) {
        if (Animation.anims == null || animation < 0 || animation >= Animation.anims.length || elapsed < 0) return -1;
        Animation sequence = Animation.anims[animation];
        if (sequence == null || sequence.anInt352 <= 0) return -1;
        int frame = 0, loops = 0;
        long cycle = (long) elapsed + 1;
        while (cycle > Math.max(1, sequence.method258(frame))) {
            cycle -= Math.max(1, sequence.method258(frame));
            frame++;
            if (frame >= sequence.anInt352) {
                frame -= sequence.anInt356;
                if ((long) elapsed + 1 - cycle > resetElapsed) loops++;
                if (loops >= sequence.anInt362 || frame < 0 || frame >= sequence.anInt352) return -1;
            }
        }
        return sequence.anIntArray353[frame];
    }

    private int[] project(int x,int y,int z,int width,int height) {
        x-=WorldController.anInt455;
        y-=WorldController.anInt457;
        z-=WorldController.anInt456;
        int side=(y*Model.modelIntArray1[viewYaw]+x*Model.modelIntArray2[viewYaw])>>16;
        int forward=(y*Model.modelIntArray2[viewYaw]-x*Model.modelIntArray1[viewYaw])>>16;
        int vertical=(z*Model.modelIntArray2[viewPitch]-forward*Model.modelIntArray1[viewPitch])>>16;
        int depth=(z*Model.modelIntArray1[viewPitch]+forward*Model.modelIntArray2[viewPitch])>>16;
        return depth<50 ? null : new int[]{width/2+(side<<9)/depth,height/2+(vertical<<9)/depth,depth};
    }

    private int viewYaw,viewPitch;

    private Model remoteModel(LiveWorld.Entity entity,EntityDef npc,Motion state) {
        int elapsed=tick-state.actionStart;
        int action=actionFrameAt(entity.animation,elapsed,entity.repeatResetElapsed);
        if(npc!=null) {
            int movementSequence = npcMovementSequence(npc, state.state, state.movementAngle, state.facingAngle);
            int movement=frameAt(movementSequence,tick-state.motionStart,true);
            // Original NPC.method450: blend movement only when it is not the idle sequence.
            if (action != -1) {
                return npc.method164(movementSequence == npc.anInt77 ? -1 : movement, action,
                        Animation.anims[entity.animation].anIntArray357);
            }
            return npc.method164(-1, movement, null);
        }
        PlayerAppearance appearance=entity.appearance;
        if(appearance==null)return null;
        if(appearance.npcId>=0) {
            EntityDef form=EntityDef.forID(appearance.npcId);
            return form==null?null:remoteModel(entity,form,state);
        }
        Model base=remoteModels.get(appearance);
        if(base==null) {
            int[][] gear=remoteGear.get(appearance);
            base=buildAvatar(appearance,new int[0],gear==null?new int[0][]:gear);
            if(base==null)return null;
            remoteModels.put(appearance,base);
        }
        if (action != -1) {
            int[][] gear = remoteGear.get(appearance);
            base = overrideAvatar(appearance, new int[0], gear == null ? new int[0][] : gear,
                    Animation.anims[entity.animation], base);
        }
        int sequence=directionalSequence(appearance, state.state, state.movementAngle, state.facingAngle);
        int frame=action==-1?frameAt(sequence,tick-state.motionStart,true):action;
        Model pose=Model.aModel_1621;
        int movementFrame = action != -1 && sequence != appearance.stand
                ? frameAt(sequence,tick-state.motionStart,true) : -1;
        pose.method464(base,Class36.method532(frame) & Class36.method532(movementFrame));
        if(frame != -1 && movementFrame != -1) {
            pose.method471(Animation.anims[entity.animation].anIntArray357,movementFrame,frame);
        } else if(frame != -1) {
            pose.method470(frame);
        }
        pose.method466();
        pose.anIntArrayArray1658 = null;
        pose.anIntArrayArray1657 = null;
        return pose;
    }

    // Direction ranges from the original desktop movement sequence selection.
    private static int npcMovementSequence(EntityDef npc, int motion, int movementAngle, int facingAngle) {
        if (motion == 0) return movementAngle != facingAngle && npc.anInt67 != -1 ? npc.anInt67 : npc.anInt77;
        int delta = (movementAngle - facingAngle) & 2047;
        if (delta > 1024) delta -= 2048;
        int sequence = npc.anInt58;
        if (delta >= -256 && delta <= 256) sequence = npc.anInt67;
        else if (delta >= 256 && delta < 768) sequence = npc.anInt55;
        else if (delta >= -768 && delta <= -256) sequence = npc.anInt83;
        return sequence == -1 ? npc.anInt67 : sequence;
    }

    private static int directionalSequence(PlayerAppearance appearance, int motion, int movementAngle, int facingAngle) {
        if (motion == 0) {
            if (movementAngle != facingAngle && appearance.standTurn >= 0 && appearance.standTurn < Animation.anims.length) return appearance.standTurn;
            return appearance.stand;
        }
        int delta = (movementAngle - facingAngle) & 2047;
        if (delta > 1024) delta -= 2048;
        int sequence = appearance.turnAround;
        if (delta >= -256 && delta <= 256) sequence = appearance.walk;
        else if (delta >= 256 && delta < 768) sequence = appearance.turnRight;
        else if (delta >= -768 && delta <= -256) sequence = appearance.turnLeft;
        if (sequence < 0 || sequence >= Animation.anims.length) sequence = appearance.walk;
        if (motion == 2 && sequence == appearance.walk && appearance.run >= 0 && appearance.run < Animation.anims.length) sequence = appearance.run;
        return sequence;
    }

    private static int turnToward(int current, int target, int elapsed, int speed) {
        if (current < 0) return target;
        int delta = (target - current) & 2047;
        if (delta > 1024) delta -= 2048;
        int step = Math.max(0, speed) * Math.min(64, Math.max(0, elapsed));
        if (Math.abs(delta) <= step) return target;
        return (current + (delta < 0 ? -step : step)) & 2047;
    }

    private Motion motion(LiveWorld.Entity entity) {
        long key=((long)entity.kind<<32)|(entity.index&0xffffffffL);
        Motion state=actorMotion.get(key);
        if(state==null) {
            state=new Motion();
            state.fromX=state.toX=entity.x*128;
            state.fromY=state.toY=entity.y*128;
            state.pathRevision=entity.movementRevision;state.pathTick=tick;
            actorMotion.put(key,state);
        }
        // Consume packet step history in chronological order using Game.method99 speeds.
        if (state.pathRevision != entity.movementRevision) {
            int count = entity.movementRevision - state.pathRevision;
            if (entity.smallXYIndex == 0 || count < 0 || count > entity.smallXYIndex) {
                state.path.clear();
                state.fromX=state.toX=entity.x*128;
                state.fromY=state.toY=entity.y*128;
            } else {
                for (int i=count-1;i>=0;i--) {
                    if (state.path.size() >= 9) state.path.removeFirst();
                    state.path.addLast(new int[]{entity.smallX[i]*128,entity.smallY[i]*128,entity.runningSteps[i]?1:0});
                }
            }
            state.pathRevision=entity.movementRevision;
        }
        if(state.animationRevision!=entity.revision) {
            state.animationRevision=entity.revision;
            state.actionStart=tick+entity.delay;
            state.actionPathSteps=state.path.size();
        }
        if(state.path.isEmpty()){state.movementBacklog=0;state.actionPathSteps=0;}
        int cycles=Math.max(0,Math.min(100,tick-state.pathTick));
        state.pathTick=tick;
        boolean movementBlocked=false;
        for(int c=0;c<cycles&&!state.path.isEmpty();c++){
            int elapsed=tick-cycles+c+1-state.actionStart;
            if(actionFrameAt(entity.animation,elapsed,entity.repeatResetElapsed)!=-1){
                Animation action=Animation.anims[entity.animation];
                if((state.actionPathSteps>0&&action.anInt363==0)
                        ||(state.actionPathSteps<=0&&action.anInt364==0)){
                    state.movementBacklog++;
                    movementBlocked=true;
                    continue;
                }
            }
            movementBlocked=false;
            int[] step=state.path.peekFirst();
            int dx=step[0]-state.toX,dy=step[1]-state.toY;
            int speed=4;
            int direction=(int)Math.round(Math.atan2(-dx,-dy)*1024/Math.PI)&2047;
            if(state.rotation>=0&&state.rotation!=direction&&entity.target==-1)speed=2;
            if(state.path.size()>2)speed=6;
            if(state.path.size()>3)speed=8;
            if(state.movementBacklog>0&&state.path.size()>1){speed=8;state.movementBacklog--;}
            if(step[2]!=0)speed<<=1;
            if(Math.abs(dx)>256||Math.abs(dy)>256){state.toX=step[0];state.toY=step[1];}
            else{
                state.toX+=Integer.signum(dx)*Math.min(Math.abs(dx),speed);
                state.toY+=Integer.signum(dy)*Math.min(Math.abs(dy),speed);
            }
            if(state.toX==step[0]&&state.toY==step[1]){state.path.removeFirst();if(state.actionPathSteps>0)state.actionPathSteps--;}
        }
        state.fromX=state.toX;state.fromY=state.toY;state.moveDuration=0;
        if(state.graphicRevision!=entity.graphicRevision){
            state.graphicRevision=entity.graphicRevision;
            state.graphicStart=tick+entity.graphicDelay-(int)Math.min(Integer.MAX_VALUE,Math.max(0L,(System.nanoTime()-entity.graphicReceived)/20_000_000L));
        }
        state.lastSeen=tick;
        if(state.animationRevision!=entity.revision) {
            state.animationRevision=entity.revision;
            state.actionStart=tick+entity.delay;
        }
        int queuedMotion=state.path.isEmpty()||movementBlocked?0:(state.path.peekFirst()[2]!=0?2:1);
        if(state.state!=queuedMotion) {
            state.state=queuedMotion;
            state.motionStart=tick;
        }
        if(state.overheadRevision!=entity.overheadRevision){state.overheadRevision=entity.overheadRevision;state.overheadStart=tick;}
        if(state.hitRevision!=entity.hitRevision) {
            state.hitRevision=entity.hitRevision;
            state.hitStart=tick;
        }
        return state;
    }

    private static int sceneCoordinate(int from,int to,Motion state){
        int time=Math.max(0,tick-state.moveStart);
        return time>=state.moveDuration?to:from+(to-from)*time/state.moveDuration;
    }

    private void placeGroundGraphics(LiveWorld.Snapshot live,int plane){
        if(live==null||SpotAnim.cache==null)return;
        for(LiveWorld.GroundGraphic g:live.graphics){
            int age=(int)((System.nanoTime()-g.received)/20_000_000L)-g.delay;
            if(age<0||g.plane!=plane||g.id<0||g.id>=SpotAnim.cache.length)continue;
            SpotAnim graphic=SpotAnim.cache[g.id];
            if(graphic==null)continue;
            int frame=frameAt(graphic.anInt406,age,false);
            if(graphic.aAnimation_407!=null?frame==-1:age>30)continue;
            int x=(g.x-baseX)*128+64,y=(g.y-baseY)*128+64;
            if(x<0||y<0||x>=103*128||y>=103*128)continue;
            Model base=graphic.getModel();
            if(base==null)continue;
            Model model=new Model(true,Class36.method532(frame),false,base);
            if(frame!=-1){
                model.method469();model.method470(frame);
                model.anIntArrayArray1658=null;model.anIntArrayArray1657=null;
            }
            model.method478(graphic.anInt410,graphic.anInt410,graphic.anInt411);
            for(int r=0;r<graphic.anInt412/90&&r<3;r++)model.method473();
            model.method479(64+graphic.anInt413,850+graphic.anInt414,-30,-50,-30,true);
            world.method285(plane,0,groundHeight(x,y,plane)-g.height,-1,y,60,x,model,false);
        }
    }

    // Original NPC.getRotatedModel: attach the translated spot model to the actor pose.
    private Model attachGraphic(Model actor, LiveWorld.Entity entity, Motion state) {
        if (actor == null || entity == null || state == null || SpotAnim.cache == null
                || entity.graphic < 0 || entity.graphic >= SpotAnim.cache.length || tick < state.graphicStart) return actor;
        SpotAnim graphic = SpotAnim.cache[entity.graphic];
        if (graphic == null) return actor;
        int age = tick - state.graphicStart;
        int frame = frameAt(graphic.anInt406, age, false);
        if (graphic.aAnimation_407 != null ? frame == -1 : age > 30) return actor;
        Model base = graphic.getModel();
        if (base == null) return actor;
        Model effect = new Model(true, Class36.method532(frame), false, base);
        effect.method475(0, -entity.graphicHeight, 0);
        effect.method469();
        if (frame != -1) effect.method470(frame);
        effect.anIntArrayArray1658 = null;
        effect.anIntArrayArray1657 = null;
        if (graphic.anInt410 != 128 || graphic.anInt411 != 128)
            effect.method478(graphic.anInt410, graphic.anInt410, graphic.anInt411);
        effect.method479(64 + graphic.anInt413, 850 + graphic.anInt414, -30, -50, -30, true);
        Model combined = new Model(new Model[]{actor, effect});
        combined.aBoolean1659 = actor.aBoolean1659;
        return combined;
    }

    private static int facing(LiveWorld.Entity entity,LiveWorld.Snapshot live,int localX,int localY,int fallback){
        if(entity==null||live==null||entity.target<0)return fallback;
        int kind=entity.target>=32768?LiveWorld.PLAYER:LiveWorld.NPC;
        int index=entity.target>=32768?entity.target-32768:entity.target;
        int dx=0,dy=0;
        if(kind==LiveWorld.PLAYER&&index==live.localPlayerIndex){
            dx=localX-entity.x;dy=localY-entity.y;
        }else{
            for(LiveWorld.Entity other:live.entities){
                if(other.kind==kind&&other.index==index){dx=other.x-entity.x;dy=other.y-entity.y;break;}
            }
        }
        return dx==0&&dy==0?fallback:(int)Math.round(Math.atan2(-dx,-dy)*1024/Math.PI)&2047;
    }

    private final java.util.Map<LiveWorld.Projectile,Animable_Sub4> activeProjectiles=new java.util.IdentityHashMap<>();
    private final java.util.Map<LiveWorld.Projectile,Integer> projectileAges=new java.util.IdentityHashMap<>();
    private void placeProjectiles(LiveWorld.Snapshot live,int plane,int localX,int localY){
        if(live==null||SpotAnim.cache==null)return;
        activeProjectiles.keySet().removeIf(p->!live.projectiles.contains(p)||(System.nanoTime()-p.received)/20_000_000L>p.duration);
        projectileAges.keySet().retainAll(activeProjectiles.keySet());
        for(LiveWorld.Projectile p:live.projectiles){
            int age=(int)((System.nanoTime()-p.received)/20_000_000L);
            if(p.plane!=plane||age<p.delay||age>p.duration||p.id<0||p.id>=SpotAnim.cache.length||SpotAnim.cache[p.id]==null)continue;
            int sx=(p.x-baseX)*128+64,sy=(p.y-baseY)*128+64;
            int ex=(p.endX-baseX)*128+64,ey=(p.endY-baseY)*128+64;
            if(sx<0||sy<0||ex<0||ey<0||sx>=103*128||sy>=103*128||ex>=103*128||ey>=103*128||(sx==ex&&sy==ey))continue;
            Animable_Sub4 projectile=activeProjectiles.get(p);
            if(projectile==null){
                projectile=new Animable_Sub4(p.slope,p.endHeight,p.delay,p.duration,p.offset,plane,
                    groundHeight(sx,sy,plane)-p.startHeight,sy,sx,p.target,p.id);
            projectile.method455(p.delay,ey,groundHeight(ex,ey,plane)-p.endHeight,ex);
                            activeProjectiles.put(p,projectile);
                projectileAges.put(p,p.delay-1);
            }
            int last=projectileAges.get(p);
            if(age>last){
                int tx=ex,ty=ey;
                if(p.target<0&&-p.target-1==live.localPlayerIndex){
                    tx=(localX-baseX)*128+64;ty=(localY-baseY)*128+64;
                }else if(p.target!=0){
                    int kind=p.target>0?LiveWorld.NPC:LiveWorld.PLAYER,index=Math.abs(p.target)-1;
                    for(LiveWorld.Entity e:live.entities)if(e.kind==kind&&e.index==index){
                        Motion moving=motion(e);
                        int size=1;
                        if(e.kind==LiveWorld.NPC){
                            EntityDef def=EntityDef.forID(e.id);
                            if(def!=null&&def.childrenIDs!=null)def=def.method161();
                            if(def!=null)size=Math.max(1,def.aByte68);
                        }
                        tx=sceneCoordinate(moving.fromX,moving.toX,moving)-baseX*128+size*64;
                        ty=sceneCoordinate(moving.fromY,moving.toY,moving)-baseY*128+size*64;
                        break;
                    }
                }
                // Advance one original client cycle at a time; only homing projectiles retarget.
                for (int cycle = last + 1; cycle <= age; cycle++) {
                    if (p.target != 0 && tx >= 0 && ty >= 0 && tx < 103*128 && ty < 103*128
                            && (cycle > p.delay || tx != sx || ty != sy))
                        projectile.method455(cycle,ty,groundHeight(tx,ty,plane)-p.endHeight,tx);
                    projectile.method456(1);
                }
                projectileAges.put(p,age);
            }
            int px=(int)projectile.aDouble1585,py=(int)projectile.aDouble1586;
            if(px<0||py<0||px>=103*128||py>=103*128)continue;
            world.method285(plane,projectile.anInt1595,(int)projectile.aDouble1587,-1,py,60,px,projectile,false);
        }
    }

    private void placeLive(LiveWorld.Snapshot live,int plane,int localX,int localY) {
        if(live==null)return;
        for(LiveWorld.Entity entity:live.entities) {
            int tx=entity.x-baseX,ty=entity.y-baseY;
            if(tx<1||ty<1||tx>=103||ty>=103)continue;
            EntityDef definition=entity.kind==LiveWorld.NPC?EntityDef.forID(entity.id):null;
            if(entity.kind==LiveWorld.NPC && definition==null)continue;
            if(definition!=null && definition.childrenIDs!=null)definition=definition.method161();
            if(entity.kind==LiveWorld.NPC && definition==null)continue;
            final EntityDef npc=definition;
            Motion state=motion(entity);
            int size=npc==null?1:Math.max(1,npc.aByte68);
            int x=sceneCoordinate(state.fromX,state.toX,state)-baseX*128+size*64;
            int y=sceneCoordinate(state.fromY,state.toY,state)-baseY*128+size*64;
            if(x<0||y<0||x>=103*128||y>=103*128)continue;
            int orientation=(int)Math.round(Math.atan2(-WorldState.DX[entity.direction],
                    -WorldState.DY[entity.direction])*1024/Math.PI)&2047;
            state.movementAngle = orientation;
            orientation=facing(entity,live,localX,localY,orientation);
            state.rotation = turnToward(state.rotation, orientation, tick - state.rotationTick, npc == null ? 32 : npc.anInt79);
            state.rotationTick = tick;
            if (state.state == 0) state.movementAngle = orientation;
            state.facingAngle = state.rotation;
            orientation = state.rotation;
            world.method285(plane,orientation,groundHeight(x,y,plane),-1,y,
                    (size-1)*64+60,x,new Animable() {
                        @Override public Model getRotatedModel() {Model model=remoteModel(entity,npc,state);if(model!=null)state.modelHeight=model.modelHeight;return attachGraphic(model,entity,state);}
                    },false);
        }
        for(long key:renderedPiles)world.method295((int)(key>>32),(int)((key>>16)&65535),(int)(key&65535));
        renderedPiles.clear();
        java.util.Map<Long,java.util.List<LiveWorld.TileEntity>> piles=new java.util.LinkedHashMap<>();
        for(LiveWorld.TileEntity item:live.items){
            int tx=item.x-baseX,ty=item.y-baseY;
            if(item.plane!=plane||tx<1||ty<1||tx>=103||ty>=103)continue;
            long key=((long)plane<<32)|((long)tx<<16)|ty;
            piles.computeIfAbsent(key,k->new java.util.ArrayList<>()).add(item);
        }
        for(java.util.Map.Entry<Long,java.util.List<LiveWorld.TileEntity>> entry:piles.entrySet()){
            java.util.List<LiveWorld.TileEntity> items=entry.getValue();
            items.sort((a,b)->Long.compare(groundValue(b),groundValue(a)));
            Model[] models=new Model[3];int count=0;
            java.util.Set<Integer> ids=new java.util.HashSet<>();
            for(LiveWorld.TileEntity item:items){
                if(!ids.add(item.id))continue;
                ItemDef def=ItemDef.forID(item.id);
                Model model=def==null?null:def.method201(Math.max(1,item.quantity));
                if(model!=null)models[count++]=model;
                if(count==3)break;
            }
            if(count==0)continue;
            long key=entry.getKey();int tx=(int)((key>>16)&65535),ty=(int)(key&65535);
            world.method281(tx,tx+(ty<<7)+0x60000000,models[1],groundHeight(tx*128+64,ty*128+64,plane),models[2],models[0],plane,ty);
            renderedPiles.add(key);
        }
        actorMotion.values().removeIf(state -> tick-state.lastSeen>500);
    }

    private int environmentTextureTick=-1;
    private void advanceEnvironmentTextures(){
        int elapsed=environmentTextureTick<0?0:Math.max(0,Math.min(100,tick-environmentTextureTick));
        environmentTextureTick=tick;
        if(elapsed==0||Texture.lowMem||Texture.aBackgroundArray1474s==null)return;
        // Classic indexed texture scrolling for animated texture slots.
        for(int id:new int[]{17,24,34,40}){
            if(id>=Texture.aBackgroundArray1474s.length)continue;
            Background texture=Texture.aBackgroundArray1474s[id];
            if(texture==null||texture.aByteArray1450==null)continue;
            byte[] source=texture.aByteArray1450;
            int length=source.length;
            if(length==0||texture.anInt1452<=0)continue;
            int shift=(int)((long)texture.anInt1452*elapsed*2%length);
            if(shift==0)continue;
            byte[] next=new byte[length];
            System.arraycopy(source,length-shift,next,0,shift);
            System.arraycopy(source,0,next,shift,length-shift);
            texture.aByteArray1450=next;
            Texture.method370(id);
        }
    }

    private static long groundValue(LiveWorld.TileEntity item){
        ItemDef def=ItemDef.forID(item.id);
        if(def==null)return 0;
        return def.stackable?(long)def.value*Math.max(1L,(long)item.quantity+1):def.value;
    }

    private void updateTargets(LiveWorld.Snapshot live,LiveWorld.Entity local,int plane,int x,int y) {
        targets=new ArrayList<>();
        if(live==null)return;
        for(LiveWorld.Entity entity:live.entities) {
            EntityDef def=entity.kind==LiveWorld.NPC?EntityDef.forID(entity.id):null;
            if(def!=null&&def.childrenIDs!=null)def=def.method161();
            if(entity.kind==LiveWorld.NPC && def==null)continue;
            if(entity.kind==LiveWorld.PLAYER && entity.appearance==null)continue;
            String name=def==null?entity.appearance.name:def.name;
            String[] actions=def==null?new String[]{"Attack","Trade with","Follow"}:def.actions;
            addTarget(entity,plane,name,actions,def==null?1:Math.max(1,def.aByte68));
        }
        if(local!=null && local.x==x && local.y==y) addTarget(local,plane,"",null,1);
        for(LiveWorld.TileEntity item:live.items) {
            if(item.plane!=plane)continue;
            int[] projection=point(item.x,item.y,plane,1,0);
            if(projection!=null){
                ItemDef def=ItemDef.forID(item.id);
                String[] actions=def!=null&&def.groundActions!=null?def.groundActions.clone():new String[5];
                if(actions[2]==null)actions[2]="Take";
                targets.add(new Target(LiveWorld.LOOT,item.id,item.x,item.y,plane,projection,"",actions,0,0,0,999));
            }
        }
    }

    private void addTarget(LiveWorld.Entity entity,int plane,String name,String[] actions,int size) {
        Motion state=motion(entity);
        int x=sceneCoordinate(state.fromX,state.toX,state)-baseX*128+size*64;
        int y=sceneCoordinate(state.fromY,state.toY,state)-baseY*128+size*64;
        if(x<0||y<0||x>=103*128||y>=103*128)return;
        int[] projection=project(x,y,groundHeight(x,y,plane)-115,viewportWidth,viewportHeight);
        if(projection==null)return;
        Target target=new Target(entity.kind,entity.index,entity.x,entity.y,plane,projection,name,
                actions==null?null:actions.clone(),entity.damage,entity.hp,entity.maxHp,tick-state.hitStart);
        target.hitType=entity.hitType;
        target.hitAmounts=entity.hitArray.clone();target.hitTypes=entity.hitMarkTypes.clone();
        target.hitExpiry=entity.hitsLoopCycle.clone();target.healthUntil=entity.healthUntil;
        int[] speechPoint=state.modelHeight>0?project(x,y,groundHeight(x,y,plane)-state.modelHeight,viewportWidth,viewportHeight):null;
        int[] head=state.modelHeight>0?project(x,y,groundHeight(x,y,plane)-state.modelHeight-15,viewportWidth,viewportHeight):null;
        int[] hit=state.modelHeight>0?project(x,y,groundHeight(x,y,plane)-state.modelHeight/2,viewportWidth,viewportHeight):null;
        target.headX=head==null?target.screenX:head[0];target.headY=head==null?target.screenY:head[1];
        target.hitX=hit==null?target.screenX:hit[0];target.hitY=hit==null?target.screenY:hit[1];
        if(entity.kind==LiveWorld.NPC){EntityDef def=EntityDef.forID(entity.id);if(def!=null&&def.childrenIDs!=null)def=def.method161();if(def!=null){target.prayerIcon=def.anInt75;target.combatLevel=def.combatLevel;target.description=def.description==null?null:new String(def.description,java.nio.charset.StandardCharsets.ISO_8859_1);}}
        target.speechX=speechPoint==null?target.screenX:speechPoint[0];target.speechY=speechPoint==null?target.screenY-54:speechPoint[1];
        if(tick-state.overheadStart<(entity.kind==LiveWorld.NPC?100:150)){target.overheadText=entity.overheadText;target.overheadColor=entity.overheadColor;target.overheadEffect=entity.overheadEffect;target.overheadAge=Math.max(0,tick-state.overheadStart);}
        if(entity.appearance!=null){
            target.prayerIcon=entity.appearance.prayerIcon;
            target.skullIcon=entity.appearance.skullIcon;
            target.combatLevel=entity.appearance.combatLevel;
            target.team=playerTeam(entity.appearance);
        }
        targets.add(target);
    }

    private int[] point(int x,int y,int plane,int size,int elevation) {
        int px=(x-baseX)*128+size*64,py=(y-baseY)*128+size*64;
        if(px<0||py<0||px>=103*128||py>=103*128)return null;
        return project(px,py,groundHeight(px,py,plane)-elevation,viewportWidth,viewportHeight);
    }

    List<Target> objectsAt(int[] tile) {
        return objectsAt(tile,false);
    }

    List<Target> objectsAt(int[] tile,boolean usingItem) {
        List<Target> found=new ArrayList<>();
        synchronized(OriginalScene.class) {
            if(active!=this || world==null)return found;
            int plane=tile==null?scenePlane:tile[2];
            for(int i=0;i<Math.min(Model.anInt1687,Model.anIntArray1688.length);i++){
                int uid=Model.anIntArray1688[i];
                if((uid>>29&3)==2)addObject(found,uid,baseX+(uid&127),baseY+(uid>>7&127),plane,usingItem);
            }
            if(tile==null)return found;
            int x=tile[0]-baseX,y=tile[1]-baseY,p=tile[2];
            if(active!=this||x<0||y<0||x>=103||y>=103)return found;
            Ground ground=world.groundArray[p][x][y];
            if(ground==null)return found;
            addObject(found,world.method300(p,x,y),tile[0],tile[1],p,usingItem);
            addObject(found,world.method301(p,x,y),tile[0],tile[1],p,usingItem);
            addObject(found,world.method303(p,x,y),tile[0],tile[1],p,usingItem);
            for(int i=0;i<ground.anInt1317;i++) {
                Object5 object=ground.obj5Array[i];
                if((object.uid>>29&3)==2)addObject(found,object.uid,baseX+object.anInt523,baseY+object.anInt525,p,usingItem);
            }
        }
        return found;
    }

    private void addObject(List<Target> found,int uid,int x,int y,int plane,boolean usingItem) {
        if(uid==0)return;
        int id=uid>>14&32767;
        ObjectDef def=ObjectDef.forID(id);
        if(def.childrenIDs!=null)def=def.method580();
        if(def!=null&&def.name!=null&&!def.name.equals("null")){
            Target target=new Target(LiveWorld.OBJECT,id,x,y,plane,new int[3],def.name,
                    def.actions==null?new String[0]:def.actions.clone(),0,0,0,999);
            target.description=def.description==null?null:new String(def.description,java.nio.charset.StandardCharsets.ISO_8859_1);
            found.add(target);
        }
    }

    int[] minimap(int x,int y,int plane,int radius) {
        synchronized(OriginalScene.class) {
            int width=(radius*2+1)*4;
            if(active!=this||world==null||tileFlags==null||plane<0||plane>=tileFlags.length||scenePlane!=plane)return new int[width*width];
            // A destination on a previous floor must not reappear after returning upstairs.
            if(destinationPlane!=-1&&destinationPlane!=plane)destinationPlane=-1;
            if(mapDirty||plane!=mapPlane||fullMinimap==null) {
                if(fullMinimap==null)fullMinimap=new int[512*512];
                else Arrays.fill(fullMinimap,0);
                for(int tx=1;tx<103;tx++)for(int ty=1;ty<103;ty++) {
                    int offset=(103-ty)*4*512+tx*4;
                    if((tileFlags[plane][tx][ty]&0x18)==0)world.method309(fullMinimap,offset,plane,tx,ty);
                    if(plane<3&&(tileFlags[plane+1][tx][ty]&8)!=0)world.method309(fullMinimap,offset,plane+1,tx,ty);
                }
                for(int tx=1;tx<103;tx++)for(int ty=1;ty<103;ty++) {
                    int offset=(103-ty)*4*512+tx*4;
                    wallOnMap(fullMinimap,offset,plane,tx,ty);
                    mapObject(fullMinimap,world.method302(plane,tx,ty),tx,ty);
                    mapObject(fullMinimap,world.method303(plane,tx,ty),tx,ty);
                }
                mapPlane=plane;mapDirty=false;minimap=null;
            }
            if(minimap==null||x!=mapX||y!=mapY||radius!=mapRadius) {
                if(minimap==null||minimap.length!=width*width)minimap=new int[width*width];
                for(int row=0;row<width;row++)for(int col=0;col<width;col++) {
                    int px=(x-baseX-radius)*4+col,py=(103-y+baseY-radius)*4+row;
                    int color=px<0||py<0||px>=512||py>=512?0:fullMinimap[py*512+px];
                    minimap[row*width+col]=0xff000000|(color==0?0x1c221a:color);
                }
                mapX=x;mapY=y;mapRadius=radius;
            }
            int[] result=minimap.clone();
            if(destinationPlane==plane&&x==destinationX&&y==destinationY)destinationPlane=-1;
            if(destinationPlane==plane&&destinationFlag!=null){
                Background flag=destinationFlag;
                int left=(destinationX-x+radius)*4+2-flag.anInt1456/2+flag.anInt1454;
                int top=(y-destinationY+radius)*4+2-flag.anInt1457/2+flag.anInt1455;
                for(int row=0;row<flag.anInt1453;row++)for(int col=0;col<flag.anInt1452;col++){
                    int px=left+col,py=top+row,index=flag.aByteArray1450[row*flag.anInt1452+col]&255;
                    if(index!=0&&px>=0&&py>=0&&px<width&&py<width)result[py*width+px]=0xff000000|flag.anIntArray1451[index];
                }
            }
            return result;
        }
    }

    private void wallOnMap(int[] map,int offset,int plane,int x,int y) {
        int wall=world.method300(plane,x,y);
        if(wall==0||mapObject(map,wall,x,y))return;
        int info=world.method304(plane,x,y,wall),type=info&31,rotation=info>>6&3;
        if(type!=0&&type!=2&&type!=3)return;
        int color=wall>0?0xd1ab75:0xb5aa94;
        for(int side=0;side<(type==2?2:1);side++) {
            int r=(rotation+side)&3;
            int start=(r==2?3:r==3?1536:0);
            int stride=(r&1)==0?512:1;
            for(int i=0;i<(type==3?1:4);i++)map[offset+start+i*stride]=color;
        }
    }

    private boolean mapObject(int[] pixels,int uid,int x,int y){
        if(uid==0)return false;
        ObjectDef definition=ObjectDef.forID(uid>>14&32767);
        int icon=definition.anInt758;
        if(icon<0)return false;
        if(!mapSprites.containsKey(icon)){
            Background sprite;
            try{sprite=new Background(minimapArchive,"mapscene",icon);}
            catch(RuntimeException missing){sprite=null;}
            mapSprites.put(icon,sprite);
        }
        Background sprite=mapSprites.get(icon);
        if(sprite==null)return false;
        int left=x*4+(definition.anInt744*4-sprite.anInt1452)/2;
        int top=(104-y-definition.anInt761)*4+(definition.anInt761*4-sprite.anInt1453)/2;
        for(int row=0;row<sprite.anInt1453;row++)for(int col=0;col<sprite.anInt1452;col++){
            int dx=left+col,dy=top+row;
            int index=sprite.aByteArray1450[row*sprite.anInt1452+col]&255;
            if(index!=0&&dx>=0&&dx<512&&dy>=0&&dy<512)pixels[dy*512+dx]=sprite.anIntArray1451[index];
        }
        return true;
    }

    private void applyObjects(List<LiveWorld.TileEntity> updates,CollisionMap[] collision) {
        for(LiveWorld.TileEntity update:updates) {
            int x=update.x-baseX,y=update.y-baseY,p=update.plane;
            if(x<1||x>101||y<1||y>101||p<0||p>3)continue;
            if(update.type<0||update.type>=LiveWorld.OBJECT_GROUP.length)continue;
            int group=LiveWorld.OBJECT_GROUP[update.type];
            int hash=group==0?world.method300(p,x,y):group==1?world.method301(p,x,y):group==2?world.method302(p,x,y):world.method303(p,x,y);
            if(hash!=0){
                int info=world.method304(p,x,y,hash);
                ObjectDef old=ObjectDef.forID((hash>>14)&0x7fff);
                if(info>=0&&old!=null&&old.aBoolean767){
                    int type=info&31,rotation=(info>>6)&3;
                    if(group==0)collision[p].method215(rotation,type,old.aBoolean757,x,y);
                    else if(group==2)collision[p].method216(rotation,old.anInt744,x,y,old.anInt761,old.aBoolean757);
                    else if(group==3&&old.hasActions)collision[p].method218(y,x);
                }
            }
            switch(group) {
                case 0:world.method291(x,p,y,(byte)-119);break;
                case 1:world.method292(y,p,x);break;
                case 2:world.method293(p,x,y);break;
                case 3:world.method294(p,y,x);break;
            }
            int heightPlane=p<3&&(tileFlags[1][x][y]&2)!=0?p+1:p;
            if(update.id>=0)ObjectManager.method188(world,update.rotation,y,update.type,heightPlane,
                    collision[p],heights,x,update.id,p);
        }
    }

    int[] equipmentPreview(WorldState.Actor actor,OriginalInterface widget,int width,int height)throws IOException {
        synchronized(OriginalScene.class){
            if(active!=this||pixels==null||actor==null||actor.appearance==null||width<=0||height<=0)return null;
            try(RandomAccessFile data=open("dat");RandomAccessFile index=open("idx1")){
                models=new Decompressor(data,index,2);
                Model base=buildAvatar(actor.appearance,new int[0],new int[0][]);
                if(base==null)return null;
                int[] image=new int[width*height];
                DrawingArea.initDrawingArea(height,width,image);
                Texture.method365(width,height);
                int pitch=widget.anInt270&2047;
                int y=Texture.anIntArray1470[pitch]*widget.anInt269>>16;
                int z=Texture.anIntArray1471[pitch]*widget.anInt269>>16;
                int transform=frameAt(actor.appearance.stand,(int)(android.os.SystemClock.elapsedRealtime()/20),true);
                Model pose=Model.aModel_1621;
                pose.method464(base,Class36.method532(transform));
                if(transform!=-1)pose.method470(transform);
                pose.method466();
                pose.method482(widget.anInt271,0,pitch,0,y,z);
                for(int i=0;i<image.length;i++)if(image[i]!=0)image[i]|=0xff000000;
                return image;
            }catch(ModelReadException error){throw (IOException)error.getCause();}
            finally{
                models=null;
                DrawingArea.initDrawingArea(viewportHeight,viewportWidth,pixels);
                Texture.method365(viewportWidth,viewportHeight);
            }
        }
    }

    int[] npcPortrait(int id,int size)throws IOException {return npcPortrait(id,size,-1,0);}
    int[] npcPortrait(int id,int size,int sequence,int elapsed)throws IOException {return dialoguePortrait(id,null,size,sequence,elapsed);}
    int[] playerPortrait(PlayerAppearance appearance,int size,int sequence,int elapsed)throws IOException {return dialoguePortrait(-1,appearance,size,sequence,elapsed);}
    int[] creationPreview(int[] values,int size,int yaw)throws IOException {
        synchronized(OriginalScene.class) {
            if(active!=this||pixels==null)return null;
            try(RandomAccessFile data=open("dat");RandomAccessFile index=open("idx1")){
                models=new Decompressor(data,index,2);
                java.util.List<Model> parts=new java.util.ArrayList<>();
                for(int i=1;i<=7;i++){
                    int id=values[i];if(id<0)continue;
                    if(id>=IDK.cache.length)return null;
                    IDK kit=IDK.cache[id];if(!kit.method537())return null;
                    Model part=kit.method538();if(part!=null)parts.add(part);
                }
                if(parts.isEmpty())return null;
                Model model=new Model(parts.size(),parts.toArray(new Model[0]));
                for(int i=0;i<5;i++){
                    int color=values[8+i];
                    if(color>0&&color<BODY_COLORS[i].length){
                        model.method476(BODY_COLORS[i][0],BODY_COLORS[i][color]);
                        if(i==1)model.method476(HAIR_COLORS[0],HAIR_COLORS[color]);
                    }
                }
                int minY=Integer.MAX_VALUE,maxY=Integer.MIN_VALUE;
                for(int i=0;i<model.anInt1626;i++){minY=Math.min(minY,model.anIntArray1628[i]);maxY=Math.max(maxY,model.anIntArray1628[i]);}
                if(model.anInt1626==0)return null;
                int[] image=new int[size*size];
                DrawingArea.initDrawingArea(size,size,image);Texture.method365(size,size);
                model.method479(64,850,-30,-50,-30,true);
                model.method482(0,yaw,0,0,-(minY+maxY)/2,Math.max(100,(maxY-minY)*640/size));
                for(int i=0;i<image.length;i++)if(image[i]!=0)image[i]|=0xff000000;
                return image;
            }catch(ModelReadException error){throw (IOException)error.getCause();}
            finally{models=null;DrawingArea.initDrawingArea(viewportHeight,viewportWidth,pixels);Texture.method365(viewportWidth,viewportHeight);}
        }
    }

    private int[] dialoguePortrait(int id,PlayerAppearance appearance,int size,int sequence,int elapsed)throws IOException {
        synchronized(OriginalScene.class) {
            if(active!=this||pixels==null)return null;
            try(RandomAccessFile data=open("dat");RandomAccessFile index=open("idx1")) {
                models=new Decompressor(data,index,2);
                Model head;
                if(appearance!=null&&appearance.parts[0]!=65535){
                    java.util.List<Model> parts=new java.util.ArrayList<>();
                    for(int part:appearance.parts){
                        Model model=null;
                        if(part>=256&&part<512){
                            if(part-256>=IDK.cache.length)return null;
                            IDK kit=IDK.cache[part-256];if(!kit.method539())return null;model=kit.method540();
                        }else if(part>=512){
                            if(part-512>=ItemDef.totalItems)return null;
                            ItemDef item=ItemDef.forID(part-512);if(!item.method192(appearance.gender))return null;model=item.method194(appearance.gender);
                        }
                        if(model!=null)parts.add(model);
                    }
                    if(parts.isEmpty())return null;
                    head=new Model(parts.size(),parts.toArray(new Model[0]));
                    for(int i=0;i<BODY_COLORS.length;i++){
                        int color=appearance.colors[i];
                        if(color>0&&color<BODY_COLORS[i].length){
                            head.method476(BODY_COLORS[i][0],BODY_COLORS[i][color]);
                            if(i==1)head.method476(HAIR_COLORS[0],HAIR_COLORS[color]);
                        }
                    }
                }else{
                    int npc=appearance==null?id:appearance.parts[1];
                    EntityDef def=EntityDef.forID(npc);head=def==null?null:def.method160();
                }
                if(head==null)return null;
                int frame=frameAt(sequence,elapsed,true);
                if(frame!=-1){
                    head.method469();
                    head.method470(frame);
                }
                int minY=Integer.MAX_VALUE,maxY=Integer.MIN_VALUE,radius=1;
                for(int i=0;i<head.anInt1626;i++){
                    int y=head.anIntArray1628[i];
                    minY=Math.min(minY,y);
                    maxY=Math.max(maxY,y);
                    radius=Math.max(radius,Math.abs(head.anIntArray1627[i]));
                    radius=Math.max(radius,Math.abs(head.anIntArray1629[i]));
                }
                if(head.anInt1626==0)return null;
                int[] image=new int[size*size];
                DrawingArea.initDrawingArea(size,size,image);
                Texture.method365(size,size);
                head.method479(64,768,-50,-10,-50,true);
                int diameter=Math.max(radius*2,maxY-minY);
                head.method482(190,0,0,0,-(minY+maxY)/2,Math.max(100,radius+diameter*640/size));
                for(int i=0;i<image.length;i++)if(image[i]!=0)image[i]|=0xff000000;
                return image;
            }catch(ModelReadException error){
                throw (IOException)error.getCause();
            }finally{
                models=null;
                DrawingArea.initDrawingArea(viewportHeight,viewportWidth,pixels);
                Texture.method365(viewportWidth,viewportHeight);
            }
        }
    }

    int[] render(int x, int y, int plane, int radius, int rotation, float heading,
                 int[] gear, WorldState.Actor actor, int[][] wornParts, int width, int height, int cycle,
                 int pickX, int pickY) throws IOException {
        // The original renderer owns static raster, texture, model and visibility state.
        synchronized (OriginalScene.class) {
            return renderFrame(x, y, plane, radius, rotation, heading, gear, actor, wornParts,
                    width, height, cycle, pickX, pickY);
        }
    }

    private int[] renderFrame(int x, int y, int plane, int radius, int rotation, float heading,
                              int[] gear, WorldState.Actor actor, int[][] wornParts, int width, int height,
                              int cycle, int pickX, int pickY) throws IOException {
        if (width <= 0 || height <= 0) return null;
        if (pickX >= 0 && (pickX >= width || pickY < 0 || pickY >= height)) return null;
        tick = cycle;
        try (RandomAccessFile data = open("dat"); RandomAccessFile modelFile = open("idx1")) {
            models = new Decompressor(data, modelFile, 2);
            if (active != this) {
                active = null;
                initialize(data, (int) (modelFile.length() / 6));
                active = this;
            }
            if(appliedBrightness!=brightness){
                Texture.method372(brightness);
                appliedBrightness=brightness;
                scenePlane=-1;
            }
            LiveWorld.Snapshot live=actor==null?null:actor.world;
            if(live!=null)for(Map.Entry<Integer,Integer> entry:live.settings.entrySet()) {
                int slot=entry.getKey();
                if(slot>=0&&slot<settings.length)settings[slot]=entry.getValue();
            }
            int revision=live==null?0:live.objectRevision;
            if (sceneObjectRevision != revision || scenePlane != plane || x < baseX + 24 || x >= baseX + 80 || y < baseY + 24 || y >= baseY + 80) {
                scenePlane = -1;
                loadRegion(data, x, y, plane,live);
                sceneObjectRevision=revision;
            }
            if (pixels == null || width != viewportWidth || height != viewportHeight) {
                viewportWidth = width;
                viewportHeight = height;
                pixels = new int[width * height];
                DrawingArea.initDrawingArea(height, width, pixels);
                Texture.method365(width, height);
                int[] samples = new int[9];
                for (int i = 0; i < samples.length; i++) {
                    int pitch = 143 + i * 32;
                    samples[i] = (600 + pitch * 3) * Model.modelIntArray1[pitch] >> 16;
                }
                WorldController.method310(500, 800, width, height, samples);
            } else {
                // Portrait and interface rendering can temporarily bind another raster.
                DrawingArea.initDrawingArea(height, width, pixels);
            }

            int playerX = ((x - baseX) << 7) + 64;
            int playerY = ((y - baseY) << 7) + 64;
            if(actor!=null&&actor.local!=null){
                Motion localState=motion(actor.local);
                int px=localState.toX-baseX*128+64,py=localState.toY-baseY*128+64;
                if(px>=0&&py>=0&&px<103*128&&py<103*128){playerX=px;playerY=py;}
            }
            int elevation = groundHeight(playerX, playerY, plane);
            int pitch=cameraPitch;
            int distance = 500 + Math.round((cameraYaw<0?radius:cameraZoom)*54);
            int yaw = (cameraYaw<0?rotation*512+256:cameraYaw)&2047;
            // Original Game.setCameraPos fixed-point inverse pitch and yaw rotations.
            int inversePitch = (2048 - pitch) & 2047;
            int inverseYaw = (2048 - yaw) & 2047;
            int offsetX = 0, offsetZ = 0, offsetY = distance;
            if (inversePitch != 0) {
                int sin = Model.modelIntArray1[inversePitch], cos = Model.modelIntArray2[inversePitch];
                int nextZ = (offsetZ * cos - offsetY * sin) >> 16;
                offsetY = (offsetZ * sin + offsetY * cos) >> 16;
                offsetZ = nextZ;
            }
            if (inverseYaw != 0) {
                int sin = Model.modelIntArray1[inverseYaw], cos = Model.modelIntArray2[inverseYaw];
                int nextX = (offsetY * sin + offsetX * cos) >> 16;
                offsetY = (offsetY * cos - offsetX * sin) >> 16;
                offsetX = nextX;
            }
            int cameraX = playerX - offsetX;
            int cameraY = playerY - offsetY;
            int cameraZ = elevation - 96 - offsetZ;
            int orientation = Math.round(heading * (1024f / (float) Math.PI)) & 2047;
            Arrays.fill(pixels, 0x101412);
            Model.anInt1687=0;
            Model.aBoolean1684=pickX>=0;
            if (pickX >= 0) {
                Model.anInt1685=pickX;
                Model.anInt1686=pickY;
                world.method312(pickY, pickX);
            }
            localMovementAngle = orientation;
            orientation=facing(actor==null?null:actor.local,live,x,y,orientation);
            localRotation = turnToward(localRotation, orientation, tick - localRotationTick, 32);
            localRotationTick = tick;
            if (actor == null || actor.motion == 0) localMovementAngle = orientation;
            localFacingAngle = localRotation;
            orientation = localRotation;
            world.method285(plane, orientation, elevation, -1, playerY, 60, playerX, new Animable() {
                @Override public Model getRotatedModel() {Model model=player(gear,actor,wornParts);Motion state=actor==null||actor.local==null?null:motion(actor.local);if(model!=null&&state!=null)state.modelHeight=model.modelHeight;return attachGraphic(model,actor==null?null:actor.local,state);}
            }, false);
            placeLive(live,plane,x,y);
            placeProjectiles(live,plane,x,y);
            placeGroundGraphics(live,plane);
            if(pickX<0)advanceEnvironmentTextures();
            try {
                world.method313(cameraX, cameraY, yaw, cameraZ,
                        visiblePlane(cameraX, cameraY, playerX, playerY, plane, pitch), pitch);
            } finally {
                Model.aBoolean1684=false;
                world.clearObj5Cache();
            }
            // Keep overlay projection aligned with the actual rendered camera, including picking passes.
            viewYaw=yaw;viewPitch=pitch;
            if (pickX >= 0) {
                if(WorldController.anInt470>=0){crossX=pickX;crossY=pickY;crossTick=tick;crossType=1;}
                return WorldController.anInt470 < 0 ? null
                        : new int[]{baseX + WorldController.anInt470, baseY + WorldController.anInt471, plane};
            }
            updateTargets(live,actor==null?null:actor.local,plane,x,y);
            int[] framePixels = pixels.clone();
            for (int i = 0; i < framePixels.length; i++) {
                framePixels[i] |= 0xff000000;
            }
            int age=tick-crossTick;
            if(crossType!=0&&age>=0&&age<20){
                Background cross=clickCrosses[(crossType-1)*4+age/5];
                if(cross!=null){
                    int left=crossX-8+cross.anInt1454,top=crossY-8+cross.anInt1455;
                    for(int row=0;row<cross.anInt1453;row++)for(int col=0;col<cross.anInt1452;col++){
                        int px=left+col,py=top+row,index=cross.aByteArray1450[row*cross.anInt1452+col]&255;
                        if(index!=0&&px>=0&&py>=0&&px<width&&py<height)framePixels[py*width+px]=0xff000000|cross.anIntArray1451[index];
                    }
                }
            }else crossType=0;
            return framePixels;
        } catch (ModelReadException error) {
            throw (IOException) error.getCause();
        } finally {
            models = null;
        }
    }
}
