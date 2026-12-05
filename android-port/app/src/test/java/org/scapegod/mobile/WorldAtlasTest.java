package org.scapegod.mobile;

import org.junit.Test;
import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

public class WorldAtlasTest {
    @Test public void everyIndexedRegionIsBrowsableWithoutAddingUncachedLandmarks() throws Exception {
        CacheMap map=new CacheMap(new File("../../2006Scape Server/data/cache"));
        List<WorldAtlas.Destination> entries=map.destinations();
        Set<Integer> regions=new HashSet<>();
        for(WorldAtlas.Destination destination:entries){
            assertTrue(map.index.containsKey(destination.region()));
            if(destination.name.startsWith("Region "))regions.add(destination.region());
        }
        assertEquals(map.index.keySet(),regions);
        assertTrue(regions.size()>200);
        assertTrue(entries.stream().anyMatch(place->place.name.equals("Lumbridge")));
        assertTrue(entries.stream().anyMatch(place->place.name.equals("Fremennik Slayer Dungeon")));
        assertNotNull(map.region(2808/64,10002/64));
    }

    @Test public void baseSkillLevelsUseServerXpAndCapAtNinetyNine() {
        ServerUi ui=new ServerUi();
        assertEquals(-1,ui.snapshot().experience(18));
        int xp=ServerUi.levelXp(99);
        assertEquals(13_034_431,xp);
        assertEquals(98,ServerUi.level(xp-1));
        assertEquals(99,ServerUi.level(xp));
        assertTrue(ui.update(134,new byte[]{18,0,83,0,0,4}));
        assertEquals(83,ui.snapshot().experience(18));
        assertEquals(2,ServerUi.level(ui.snapshot().experience(18)));
    }

    @Test public void treasureRewardsDisplayTheFullServerStackCount() {
        byte[] payload={(byte)27,51,0,1,(byte)255,0,0,(byte)130,1,100,3};
        ServerUi ui=new ServerUi();
        assertTrue(ServerUi.panel(ServerUi.TREASURE_REWARD));
        assertTrue(ui.update(53,payload));
        ServerUi.Stack reward=ui.snapshot().items(ServerUi.TREASURE_ITEMS)[0];
        assertEquals(995,reward.id);
        assertEquals(386,reward.quantity);
    }
}
