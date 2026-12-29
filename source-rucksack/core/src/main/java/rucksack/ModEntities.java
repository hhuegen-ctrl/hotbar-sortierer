package rucksack;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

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
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of("rucksackplus", "fluggeraet"));
        FLUGGERAET = Registry.register(Registries.ENTITY_TYPE, key,
                EntityType.Builder.<FluggeraetEntity>create(FluggeraetEntity::new, SpawnGroup.MISC)
                        .dimensions(5.0f, 3.0f).maxTrackingRange(10).trackingTickInterval(1).disableSummon().build(key));
    }
}
