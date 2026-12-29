package rucksack.launcher.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.entity.SpawnGroup;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.chunk.Chunk;

/** In der Basis-Dimension spawnen keine Tiere und Monster von selbst. Spawner-Bloecke funktionieren weiter. */
@Mixin(SpawnHelper.class)
public abstract class PocketNoSpawnMixin {
    @Inject(method = "spawnEntitiesInChunk(Lnet/minecraft/entity/SpawnGroup;Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/world/chunk/Chunk;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/world/SpawnHelper$Checker;Lnet/minecraft/world/SpawnHelper$Runner;)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private static void rucksackplus$noNaturalSpawns(SpawnGroup group, ServerWorld world, Chunk chunk, BlockPos pos, SpawnHelper.Checker checker,
            SpawnHelper.Runner runner, CallbackInfo ci) {
        if (world.getRegistryKey().getValue().equals(net.minecraft.util.Identifier.of("rucksackplus", "pocket"))) {
            ci.cancel();
        }
    }
}
