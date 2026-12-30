import json, os
import sys,os
sys.path.insert(0,'/home/claude/rk26/tools')
import loot
rows=[l.split() for l in open('/home/claude/rk26/tools/mobs.txt') if l.strip() and not l.startswith('#')]
BASE=6.0      # Mobs pro Minute, die ein normaler Spawner (mit Spieler-Kills) real liefert
BOSS={'wither':0.25,'ender_dragon':0.25,'warden':0.25,'elder_guardian':0.25}
def realitems(mob):
    p=loot.base+mob+'.json'
    if not os.path.exists(p): return {}
    import json
    s=set()
    def walk(o):
        if isinstance(o,dict):
            if str(o.get('type','')).endswith(':item') and 'name' in o: s.add(o['name'].replace('minecraft:',''))
            for v in o.values(): walk(v)
        elif isinstance(o,list):
            for v in o: walk(v)
    walk(json.load(open(p)))
    return {i:loot.mobexp(mob,i) for i in s}
out=[]
for r in rows:
    mob,item=r[0],r[1]
    x=loot.mobexp(mob,item)
    if x is None or x<0.05 or (mob not in ('wither_skeleton','nautilus','magma_cream') and x<0.5):
        its=realitems(mob)
        best=max(its.values()) if its else 0
        d=best if best>=0.5 else 1.0
        if x is not None and x>=0.05 and mob in ('wither_skeleton','nautilus'): d=x
    else:
        d=x
    kills=BOSS.get(mob,BASE)
    rate=round(2*kills*d,2)
    out.append((mob,item,d,kills,rate))
    r[2]=str(rate)
with open('/home/claude/rk26/tools/raten.txt','w') as f:
    f.write('# mob item drops_pro_kill(Looting3) kills_pro_min rate_pro_min(doppelt)\n')
    for o in out: f.write('%s %s %.2f %.2f %.2f\n'%o)

# Java-Tabelle
lines=',\n'.join('        "%s %s %s"'%(m,i,r) for m,i,r in rows)
java='''package rucksack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Welcher Mob was produziert (Mob, Gegenstand, Stueck pro Minute). Erzeugt aus tools/mobs.txt. */
public final class SpawnerMobs {
    public record Prod(String mob, String item, double perMinute) {
    }

    public static final Map<String, Prod> TABLE = new LinkedHashMap<>();

    private static final String[] ROWS = {
%s
    };

    static {
        for (String r : ROWS) {
            String[] p = r.split(" ");
            TABLE.put("minecraft:" + p[0], new Prod(p[0], "minecraft:" + p[1], Double.parseDouble(p[2])));
        }
        // Diamant-Spawner (Traeger-Mob Illusionist): 1 Diamantblock alle 10 Minuten
        TABLE.put("minecraft:illusioner", new Prod("illusioner", "minecraft:diamond_block", 0.1));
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

# Diamant-Spawner: 8 Diamantbloecke + Diamant, liefert Diamantbloecke
rec={"type":"minecraft:crafting_shaped","category":"misc","pattern":["DDD","DXD","DDD"],
     "key":{"D":"minecraft:diamond_block","X":"minecraft:diamond"},
     "result":{"id":"minecraft:spawner","count":1,"components":{
        "minecraft:block_entity_data":{"id":"minecraft:mob_spawner","SpawnData":{"entity":{"id":"minecraft:illusioner"}}},
        "minecraft:item_name":{"text":"Diamant-Spawner"}}}}
json.dump(rec,open(os.path.join(d,'spawner_illusioner.json'),'w'),indent=1)
