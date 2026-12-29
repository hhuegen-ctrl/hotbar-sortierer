package rucksack;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static EntityType<FluggeraetEntity> FLUGGERAET;
    private static boolean inited;

    private ModEntities() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("rucksackplus", "fluggeraet"));
        FLUGGERAET = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.<FluggeraetEntity>of(FluggeraetEntity::new, MobCategory.MISC)
                        .sized(5.0f, 3.0f).clientTrackingRange(10).updateInterval(1).noSummon().build(key));
    }
}
