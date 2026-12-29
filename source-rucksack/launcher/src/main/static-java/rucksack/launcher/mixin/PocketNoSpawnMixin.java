package rucksack.launcher.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In der Basis-Dimension spawnen keine Tiere und Monster von selbst. Spawner-Bloecke funktionieren weiter. */
@Mixin(NaturalSpawner.class)
public abstract class PocketNoSpawnMixin {
    @Inject(method = "spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private static void rucksackplus$noNaturalSpawns(MobCategory group, ServerLevel world, ChunkAccess chunk, BlockPos pos, NaturalSpawner.SpawnPredicate checker,
            NaturalSpawner.AfterSpawnCallback runner, CallbackInfo ci) {
        if (world.dimension().identifier().equals(net.minecraft.resources.Identifier.fromNamespaceAndPath("rucksackplus", "pocket"))) {
            ci.cancel();
        }
    }
}
