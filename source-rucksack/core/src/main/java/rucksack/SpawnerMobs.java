package rucksack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Welcher Mob was produziert (Mob, Gegenstand, Stueck pro Minute). Erzeugt aus tools/mobs.txt. */
public final class SpawnerMobs {
    public record Prod(String mob, String item, int perMinute) {
    }

    public static final Map<String, Prod> TABLE = new LinkedHashMap<>();

    private static final String[] ROWS = {
        "chicken chicken 40",
        "cow beef 40",
        "pig porkchop 40",
        "sheep mutton 40",
        "rabbit rabbit 40",
        "mooshroom red_mushroom 40",
        "horse leather 40",
        "donkey wheat 40",
        "mule bread 40",
        "camel cactus 40",
        "camel_husk sandstone 30",
        "llama white_carpet 20",
        "trader_llama blue_carpet 20",
        "cat string 40",
        "ocelot cocoa_beans 40",
        "wolf bone_meal 40",
        "parrot feather 40",
        "armadillo armadillo_scute 20",
        "bat charcoal 40",
        "bee honeycomb 30",
        "fox sweet_berries 40",
        "goat ice 20",
        "snow_golem snowball 60",
        "polar_bear packed_ice 20",
        "panda bamboo 60",
        "axolotl clay_ball 40",
        "frog lily_pad 40",
        "tadpole frogspawn 20",
        "cod cod 40",
        "salmon salmon 40",
        "pufferfish pufferfish 30",
        "tropical_fish tropical_fish 30",
        "dolphin sea_pickle 30",
        "squid ink_sac 40",
        "glow_squid glow_ink_sac 30",
        "turtle turtle_scute 15",
        "nautilus nautilus_shell 6",
        "zombie_nautilus prismarine_crystals 20",
        "allay amethyst_shard 30",
        "sniffer torchflower_seeds 20",
        "sulfur_cube sulfur 40",
        "copper_golem copper_ingot 30",
        "iron_golem iron_ingot 30",
        "villager emerald 12",
        "wandering_trader lead 20",
        "zombie rotten_flesh 60",
        "husk sand 60",
        "drowned gold_nugget 30",
        "zombie_villager iron_nugget 40",
        "zombie_horse golden_carrot 20",
        "skeleton_horse bone_block 10",
        "skeleton bone 60",
        "stray arrow 60",
        "bogged brown_mushroom 40",
        "wither_skeleton wither_skeleton_skull 2",
        "wither nether_star 1",
        "parched dead_bush 40",
        "frostbite snow_block 30",
        "spider spider_eye 40",
        "cave_spider poisonous_potato 40",
        "breeze breeze_rod 20",
        "creaking resin_clump 30",
        "creeper gunpowder 60",
        "elder_guardian wet_sponge 4",
        "guardian prismarine_shard 40",
        "phantom phantom_membrane 20",
        "silverfish cobblestone 60",
        "slime slime_ball 40",
        "warden sculk_catalyst 2",
        "witch glowstone_dust 40",
        "evoker totem_of_undying 1",
        "pillager white_banner 6",
        "vindicator iron_axe 4",
        "ravager saddle 3",
        "vex iron_sword 4",
        "blaze blaze_rod 20",
        "ghast ghast_tear 10",
        "happy_ghast white_dye 40",
        "hoglin cooked_porkchop 30",
        "zoglin crimson_fungus 30",
        "piglin gold_ingot 20",
        "piglin_brute golden_axe 3",
        "strider warped_fungus 30",
        "zombified_piglin golden_sword 4",
        "magma_cube magma_cream 40",
        "enderman ender_pearl 15",
        "endermite end_stone 60",
        "shulker shulker_shell 6",
        "ender_dragon dragon_breath 10"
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
