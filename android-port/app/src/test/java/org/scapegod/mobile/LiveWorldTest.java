package org.scapegod.mobile;

import org.junit.Test;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class LiveWorldTest {
    @Test public void decodesNpcAdditionMovementDamageAndRemoval() {
        LiveWorld world=new LiveWorld();
        Bits packet=new Bits();
        packet.put(8,0).put(14,17).put(5,2).put(5,31).put(1,1).put(12,1).put(1,1).put(14,16383);
        world.npcs(packet.finish(0x18,0x26,1,0,132,255,134,10),3222,3218);
        LiveWorld.Entity npc=world.snapshot().entities.get(0);
        assertEquals(17,npc.index);
        assertEquals(3221,npc.x);
        assertEquals(3220,npc.y);
        assertEquals(294,npc.animation);
        assertEquals(4,npc.damage);
        assertEquals(6,npc.hp);
        assertEquals(10,npc.maxHp);

        Bits moved=new Bits();
        moved.put(8,1).put(1,1).put(2,1).put(3,4).put(1,0);
        world.npcs(moved.finish(),3222,3218);
        assertEquals(3222,world.snapshot().entities.get(0).x);
        assertEquals(3221,npc.x);

        world.npcs(new Bits().put(8,1).put(1,1).put(2,3).finish(),3222,3218);
        assertTrue(world.snapshot().entities.isEmpty());
    }

    @Test public void decodesRemotePlayerRunAndKeepsTheLocalPosition() {
        WorldState world=new WorldState();
        world.baseX=3200;world.baseY=3200;world.x=22;world.y=18;
        Bits add=new Bits();
        byte[] appearance=new byte[34];
        add.put(1,0).put(8,0).put(11,21).put(1,1).put(1,1).put(5,31).put(5,2).put(11,2047);
        int[] tail=new int[appearance.length+2];
        tail[0]=16;tail[1]=256-appearance.length;
        world.packet(81,add.finish(tail));
        LiveWorld.Entity player=world.actor().world.entities.get(0);
        assertNotNull(player.appearance);
        assertEquals(3224,player.x);
        assertEquals(3217,player.y);

        Bits run=new Bits();
        run.put(1,0).put(8,1).put(1,1).put(2,2).put(3,4).put(3,4).put(1,0);
        world.packet(81,run.finish());
        assertEquals(2,world.actor().world.entities.get(0).motion);
        assertEquals(3226,world.actor().world.entities.get(0).x);
        assertEquals(22,world.x);
    }

    @Test public void tracksLootAndObjectDeltasAndEncodesServerActions() {
        LiveWorld world=new LiveWorld();
        world.region(3200,3200);
        world.packet(85,new byte[]{-8,-16},3200,3200,0);
        world.packet(44,new byte[]{(byte)(995+128),3,0,3,0x12},3200,3200,0);
        assertEquals(3217,world.snapshot().items.get(0).x);
        assertEquals(3210,world.snapshot().items.get(0).y);
        assertTrue(world.contains(new WorldAction(236,995,3217,3210,0,0)));
        world.packet(156,new byte[]{(byte)0x92,3,(byte)227},3200,3200,0);
        assertTrue(world.snapshot().items.isEmpty());
        world.packet(151,new byte[]{(byte)0x92,42,0,127},3200,3200,0);
        assertEquals(42,world.snapshot().objects.get(0).id);
        world.packet(101,new byte[]{-1,0x12},3200,3200,0);
        assertEquals(-1,world.snapshot().objects.get(0).id);

        assertArrayEquals(new byte[]{(byte)155,52,18},new WorldAction(155,0x1234,0,0,0,0).encode(0));
        assertArrayEquals(new byte[]{72,18,(byte)180},new WorldAction(72,0x1234,0,0,0,0).encode(0));
        assertArrayEquals(new byte[]{(byte)132,(byte)180,18,0,42,86,(byte)248},
                new WorldAction(132,42,0x1234,0x5678,0,0).encode(0));
        assertArrayEquals(new byte[]{(byte)236,120,86,3,(byte)227,52,18},
                new WorldAction(236,995,0x1234,0x5678,0,0).encode(0));
        assertArrayEquals(new byte[]{(byte)185,70,80},WorldAction.button(70080).encode(0));
    }

    @Test public void drawsCacheBackedLiveNpcAndDetailedMinimap() throws Exception {
        OriginalScene scene=new OriginalScene(new File("../../2006Scape Server/data/cache"));
        int[] empty=scene.render(3222,3218,0,14,0,0,new int[0],null,new int[0][],520,350,1,-1,-1);
        LiveWorld.Entity npc=new LiveWorld.Entity(LiveWorld.NPC,17);
        npc.id=1;npc.x=3223;npc.y=3219;
        List<LiveWorld.Entity> entities=new ArrayList<>();
        entities.add(npc);
        LiveWorld.Snapshot world=new LiveWorld.Snapshot(entities,Collections.emptyList(),Collections.emptyList(),
                Collections.emptyMap(),Collections.emptyMap(),0);
        WorldState.Actor actor=new WorldState.Actor(null,0,-1,0,0,world,null);
        int[] populated=scene.render(3222,3218,0,14,0,0,new int[0],actor,new int[0][],520,350,1,-1,-1);
        assertFalse(Arrays.equals(empty,populated));
        assertEquals(17,scene.targets().get(0).id);
        assertTrue(Arrays.stream(scene.minimap(3222,3218,0,8)).distinct().count()>10);
    }

    @Test public void treeModelCanBePickedAndOffersTheServerChopAction() throws Exception {
        OriginalScene scene=new OriginalScene(new File("../../2006Scape Server/data/cache"));
        LiveWorld.TileEntity tree=new LiveWorld.TileEntity(1276,3224,3219,0,10,0,0);
        LiveWorld.Snapshot world=new LiveWorld.Snapshot(Collections.emptyList(),Collections.singletonList(tree),
                Collections.emptyList(),Collections.emptyMap(),Collections.emptyMap(),1);
        WorldState.Actor actor=new WorldState.Actor(null,0,-1,0,0,world,null);
        OriginalScene.Target picked=null;
        for(int y=65;y<=245 && picked==null;y+=12){
            for(int x=210;x<=390 && picked==null;x+=12){
                scene.render(3222,3218,0,14,0,0,new int[0],actor,new int[0][],520,350,1,x,y);
                for(OriginalScene.Target result:scene.objectsAt(null)){
                    if(result.id==1276 && result.x==3224 && result.y==3219){
                        picked=result;
                        break;
                    }
                }
            }
        }
        assertNotNull("The visible tree model should be hittable without a terrain hit",picked);
        assertEquals("Chop down",picked.actions[0]);
        WorldAction chop=new WorldAction(WorldAction.OBJECT_OPTIONS[0],picked.id,picked.x,picked.y,picked.plane,0);
        assertArrayEquals(new byte[]{(byte)132,24,12,4,(byte)252,12,19},chop.encode(0));
        WorldState player=new WorldState();
        player.baseX=3200;player.baseY=3200;player.x=0;player.y=18;player.plane=0;
        assertTrue(player.accepts(chop));
        player.x=60;
        assertTrue("The server routes object actions beyond the pickup radius",player.accepts(chop));
        player.plane=1;
        assertFalse(player.accepts(chop));
    }

    private static final class Bits {
        private final byte[] bytes=new byte[32];
        private int bit;
        Bits put(int count,int value){
            for(int i=count-1;i>=0;i--,bit++)bytes[bit>>3]|=((value>>i)&1)<<(7-(bit&7));
            return this;
        }
        byte[] finish(int... append){
            ByteArrayOutputStream result=new ByteArrayOutputStream();
            result.write(bytes,0,(bit+7)/8);
            for(int value:append)result.write(value);
            return result.toByteArray();
        }
    }
}
