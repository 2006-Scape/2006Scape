package org.scapegod.mobile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

final class WorldAtlas {
    static final class Destination {
        final String name;
        final int x, y, plane;
        Destination(String name,int x,int y,int plane) {
            this.name=name;this.x=x;this.y=y;this.plane=plane;
        }
        int region() {return x/64<<8|y/64;}
        @Override public String toString() {return name+"  ·  "+x+", "+y;}
    }

    // Named anchors refer to coordinates in the existing map and travel scripts.
    private static final Destination[] LANDMARKS={
        new Destination("Tutorial Island",3094,3107,0),
        new Destination("Lumbridge",3222,3218,0),
        new Destination("Draynor Village",3095,3252,0),
        new Destination("Varrock",3213,3422,0),
        new Destination("Falador",2965,3378,0),
        new Destination("Taverley",2897,3445,0),
        new Destination("Camelot",2757,3479,0),
        new Destination("Seers’ Village",2726,3485,0),
        new Destination("Ardougne",2662,3304,0),
        new Destination("Watchtower",2547,3112,1),
        new Destination("Trollheim",2893,3679,0),
        new Destination("Ape Atoll",2798,2798,1),
        new Destination("Fremennik Slayer Dungeon",2808,10002,0),
        new Destination("Port Phasmatys",3671,3487,0),
        new Destination("Mort’ton",3488,3288,0),
        new Destination("Barrows",3565,3290,0),
        new Destination("Canifis",3493,3472,0),
        new Destination("Al Kharid",3293,3180,0),
        new Destination("Edgeville",3093,3492,0),
        new Destination("Karamja",2924,3150,0)
    };

    private WorldAtlas() {}

    static List<Destination> destinations(Set<Integer> mapIndex) {
        List<Destination> entries=new ArrayList<>();
        for(Destination landmark:LANDMARKS) {
            if(mapIndex.contains(landmark.region()))entries.add(landmark);
        }
        List<Integer> sorted=new ArrayList<>(mapIndex);
        Collections.sort(sorted);
        for(int key:sorted) {
            int rx=key>>>8,ry=key&255;
            entries.add(new Destination("Region "+rx+", "+ry,rx*64+32,ry*64+32,0));
        }
        return entries;
    }
}
