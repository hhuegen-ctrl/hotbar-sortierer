import json, os
rows=[l.split() for l in open('/home/claude/rk26/tools/mobs.txt') if l.strip() and not l.startswith('#')]
# Java-Tabelle
lines=',\n'.join('        "%s %s %s"'%(m,i,r) for m,i,r in rows)
java='''package rucksack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Welcher Mob was produziert (Mob, Gegenstand, Stueck pro Minute). Erzeugt aus tools/mobs.txt. */
public final class SpawnerMobs {
    public record Prod(String mob, String item, int perMinute) {
    }

    public static final Map<String, Prod> TABLE = new LinkedHashMap<>();

    private static final String[] ROWS = {
%s
    };

    static {
        for (String r : ROWS) {
            String[] p = r.split(" ");
            TABLE.put("minecraft:" + p[0], new Prod(p[0], "minecraft:" + p[1], Integer.parseInt(p[2])));
        }
    }

    private SpawnerMobs() {
    }
}
'''%lines
open('/home/claude/rk26/core/src/main/java/rucksack/SpawnerMobs.java','w').write(java)
# Rezepte: 8 Diamantbloecke + Drop in der Mitte
d='/home/claude/rk26/launcher/src/main/static-resources/data/rucksackplus/recipe'
for f in os.listdir(d):
    if f.startswith('spawner_'): os.remove(os.path.join(d,f))
for m,i,r in rows:
    rec={"type":"minecraft:crafting_shaped","category":"misc","pattern":["DDD","DXD","DDD"],
         "key":{"D":"minecraft:diamond_block","X":"minecraft:"+i},
         "result":{"id":"minecraft:spawner","count":1,"components":{
            "minecraft:block_entity_data":{"id":"minecraft:mob_spawner","SpawnData":{"entity":{"id":"minecraft:"+m}}},
            "minecraft:item_name":{"translate":"entity.minecraft."+m,"extra":[{"text":"-Spawner"}]}}}}
    json.dump(rec,open(os.path.join(d,'spawner_%s.json'%m),'w'),indent=1)
print(len(rows),'Rezepte')
