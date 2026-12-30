package rucksack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Welcher Mob was produziert (Mob, Gegenstand, Stueck pro Minute). Erzeugt aus tools/mobs.txt. */
public final class SpawnerMobs {
    public record Prod(String mob, String item, double perMinute) {
    }

    public static final Map<String, Prod> TABLE = new LinkedHashMap<>();

    private static final String[] ROWS = {
        "chicken chicken 30.0",
        "cow beef 42.0",
        "pig porkchop 42.0",
        "sheep mutton 36.0",
        "rabbit rabbit 30.0",
        "mooshroom red_mushroom 42.0",
        "horse leather 30.0",
        "donkey wheat 30.0",
        "mule bread 30.0",
        "camel cactus 12.0",
        "camel_husk sandstone 48.0",
        "llama white_carpet 30.0",
        "trader_llama blue_carpet 30.0",
        "cat string 12.0",
        "ocelot cocoa_beans 12.0",
        "wolf bone_meal 12.0",
        "parrot feather 36.0",
        "armadillo armadillo_scute 12.0",
        "bat charcoal 12.0",
        "bee honeycomb 12.0",
        "fox sweet_berries 12.0",
        "goat ice 12.0",
        "snow_golem snowball 90.0",
        "polar_bear packed_ice 22.5",
        "panda bamboo 12.0",
        "axolotl clay_ball 12.0",
        "frog lily_pad 12.0",
        "tadpole frogspawn 12.0",
        "cod cod 12.0",
        "salmon salmon 12.0",
        "pufferfish pufferfish 12.0",
        "tropical_fish tropical_fish 12.0",
        "dolphin sea_pickle 24.0",
        "squid ink_sac 42.0",
        "glow_squid glow_ink_sac 42.0",
        "turtle turtle_scute 30.0",
        "nautilus nautilus_shell 0.96",
        "zombie_nautilus prismarine_crystals 36.0",
        "allay amethyst_shard 12.0",
        "sniffer torchflower_seeds 12.0",
        "sulfur_cube sulfur 12.0",
        "copper_golem copper_ingot 42.0",
        "iron_golem iron_ingot 48.0",
        "villager emerald 12.0",
        "wandering_trader lead 12.0",
        "zombie rotten_flesh 30.0",
        "husk sand 30.0",
        "drowned gold_nugget 30.0",
        "zombie_villager iron_nugget 30.0",
        "zombie_horse golden_carrot 48.0",
        "skeleton_horse bone_block 30.0",
        "skeleton bone 30.0",
        "stray arrow 30.0",
        "bogged brown_mushroom 30.0",
        "wither_skeleton wither_skeleton_skull 0.66",
        "wither nether_star 0.5",
        "parched dead_bush 30.0",
        "frostbite snow_block 36.0",
        "spider spider_eye 18.0",
        "cave_spider poisonous_potato 30.0",
        "breeze breeze_rod 72.0",
        "creaking resin_clump 12.0",
        "creeper gunpowder 30.0",
        "elder_guardian wet_sponge 0.5",
        "guardian prismarine_shard 30.0",
        "phantom phantom_membrane 24.0",
        "silverfish cobblestone 12.0",
        "slime slime_ball 21.0",
        "warden sculk_catalyst 0.5",
        "witch glowstone_dust 8.57",
        "evoker totem_of_undying 12.0",
        "pillager white_banner 12.0",
        "vindicator iron_axe 24.0",
        "ravager saddle 12.0",
        "vex iron_sword 12.0",
        "blaze blaze_rod 24.0",
        "ghast ghast_tear 24.0",
        "happy_ghast white_dye 12.0",
        "hoglin cooked_porkchop 54.0",
        "zoglin crimson_fungus 42.0",
        "piglin gold_ingot 12.0",
        "piglin_brute golden_axe 12.0",
        "strider warped_fungus 60.0",
        "zombified_piglin golden_sword 24.0",
        "magma_cube magma_cream 12.0",
        "enderman ender_pearl 24.0",
        "endermite end_stone 12.0",
        "shulker shulker_shell 8.25",
        "ender_dragon dragon_breath 0.5"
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
