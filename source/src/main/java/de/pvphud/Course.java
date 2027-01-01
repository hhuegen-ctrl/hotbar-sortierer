package de.pvphud;
import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import java.util.*;
/** Parkour, Wind-Charge-Parkour und Minigolf in der Arena. */
final class Course {
    private static final int F = Arena.FLOOR; private static final Random rnd = new Random(); private static final Block[] COL = {Blocks.LIGHT_BLUE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.LIME_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE};
    // ---- Parkour ----
    static final List<BlockPos> steps = new ArrayList<>(); static int at, check; private static boolean wind;
    static void parkour(ServerLevel lv, boolean w) {
        wind = w; steps.clear(); at = check = 0; int n = w ? 12 : 24; double x = 0, z = -24, dir = 0; int y = F + 3; for (int i = 0; i < n; i++) { steps.add(new BlockPos((int) java.lang.Math.round(x), y, (int) java.lang.Math.round(z))); boolean big = last(i) || i % 6 == 0; int r = i == 0 || last(i, n) ? 1 : w ? 1 : big ? 1 : 0; for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) lv.setBlock(steps.get(i).offset(a, 0, b), (i == n - 1 ? Blocks.EMERALD_BLOCK : i % 6 == 0 ? Blocks.GOLD_BLOCK : COL[i % COL.length]).defaultBlockState(), 2);
            for (int q = 0; q < 40; q++) { double d = dir + (rnd.nextDouble() - .5) * 1.5, len = w ? 5 + rnd.nextDouble() * 2 : 3.2 + rnd.nextDouble() * .7 + (i % 6 == 0 ? 1 : 0), nx = x + java.lang.Math.sin(d) * len, nz = z + java.lang.Math.cos(d) * len; if (java.lang.Math.hypot(nx, nz) < 38 && clear(nx, nz)) { x = nx; z = nz; dir = d; break; } dir += .35; }
            y += w ? y > F + 20 ? -4 : 3 + rnd.nextInt(2) : y > F + 16 ? -1 : rnd.nextInt(3) == 0 ? 0 : 1; } }
    private static boolean last(int i) { return false; } private static boolean last(int i, int n) { return i == n - 1; } private static boolean clear(double x, double z) { for (int i = 0; i < steps.size() - 1; i++) if (java.lang.Math.hypot(steps.get(i).getX() - x, steps.get(i).getZ() - z) < 4) return false; return true; }
    static void back(ServerPlayer p) { BlockPos b = steps.get(check); BlockPos n = steps.get(java.lang.Math.min(steps.size() - 1, check + 1)); float yaw = (float) java.lang.Math.toDegrees(java.lang.Math.atan2(-(n.getX() - b.getX()), n.getZ() - b.getZ())); p.teleportTo(p.level(), b.getX() + .5, b.getY() + 1, b.getZ() + .5, Set.of(), yaw, 0, true); p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); }
    /** true, wenn das Ziel erreicht ist. */
    static boolean step(ServerLevel lv, ServerPlayer p) { if (wind && p.getInventory().countItem(Items.WIND_CHARGE) < 32) p.getInventory().setItem(0, new ItemStack(Items.WIND_CHARGE, 64)); if (p.onGround()) for (int i = at + 1; i < steps.size(); i++) { BlockPos b = steps.get(i); if (java.lang.Math.abs(p.getX() - b.getX() - .5) < 1.9 && java.lang.Math.abs(p.getZ() - b.getZ() - .5) < 1.9 && java.lang.Math.abs(p.getY() - b.getY() - 1) < .3) { at = i; lv.playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.MASTER, .5f, 1 + i * .03f); if (i % 6 == 0) { check = i; lv.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, .6f, 1.4f); } } } if (at == steps.size() - 1) return true; if (p.getY() < F + 2) { at = check; back(p); } return false; }
    // ---- Minigolf ----
    static int hole, strokes; private static double bx, bz, vx, vz; private static Display.ItemDisplay ball; private static BlockPos cup; private static final String[] CLUB = {"Sanft", "Mittel", "Kräftig"}; static final int HOLES = 6;
    static void golf(ServerLevel lv, ServerPlayer p) {
        hole = strokes = 0; BlockState g = Blocks.GREEN_CONCRETE.defaultBlockState(), w = Blocks.STONE_BRICK_SLAB.defaultBlockState(), o = Blocks.RED_CONCRETE.defaultBlockState(); for (int i = 0; i < HOLES; i++) { int x0 = ox(i); for (int x = -3; x <= 3; x++) for (int z = -16; z <= 16; z++) { boolean edge = java.lang.Math.abs(x) == 3 || java.lang.Math.abs(z) == 16; lv.setBlock(new BlockPos(x0 + x, F, z), edge ? Blocks.STONE_BRICKS.defaultBlockState() : g, 2); if (edge) lv.setBlock(new BlockPos(x0 + x, F + 1, z), Blocks.STONE_BRICKS.defaultBlockState(), 2); }
            switch (i) { case 1 -> wall(lv, x0, -1, 2, 0, o); case 2 -> { wall(lv, x0, -2, 0, -5, o); wall(lv, x0, 0, 2, 5, o); } case 3 -> { wall(lv, x0, -2, -1, 0, o); wall(lv, x0, 1, 2, 0, o); } case 4 -> { for (int z = -8; z <= 8; z += 4) lv.setBlock(new BlockPos(x0 + (z / 4 & 1) * 2 - 1, F + 1, z), o, 2); } case 5 -> { wall(lv, x0, -2, 1, -6, o); wall(lv, x0, -1, 2, 0, o); wall(lv, x0, -2, 1, 6, o); } default -> {} }
            BlockPos c = new BlockPos(x0 + (i % 3 - 1), F, 13); lv.setBlock(c, Blocks.BLACK_CONCRETE.defaultBlockState(), 2); } tee(lv, p);
        for (int i = 0; i < 3; i++) { ItemStack s = new ItemStack(new Item[]{Items.STICK, Items.BONE, Items.BLAZE_ROD}[i]); s.set(DataComponents.CUSTOM_NAME, Component.literal(CLUB[i] + " schlagen (Rechtsklick)").withStyle(q -> q.withItalic(false))); p.getInventory().setItem(i, s); } }
    private static int ox(int i) { return -25 + i * 10; } private static void wall(ServerLevel lv, int x0, int a, int b, int z, BlockState s) { for (int x = a; x <= b; x++) lv.setBlock(new BlockPos(x0 + x, F + 1, z), s, 2); }
    private static void tee(ServerLevel lv, ServerPlayer p) { bx = ox(hole) + .5; bz = -12.5; vx = vz = 0; cup = new BlockPos(ox(hole) + (hole % 3 - 1), F, 13); if (ball != null) ball.discard(); ball = EntityType.ITEM_DISPLAY.create(lv, EntitySpawnReason.COMMAND); ball.setItemStack(new ItemStack(Items.SNOW_BLOCK)); ball.setTransformation(new Transformation(null, null, new Vector3f(.35f), null)); ball.setPosRotInterpolationDuration(1); ball.setPos(bx, F + 1.18, bz); ball.setGlowingTag(true); lv.addFreshEntity(ball); p.teleportTo(lv, bx, F + 1, bz - 1.6, Set.of(), 0, 25, true); }
    static boolean moving() { return java.lang.Math.hypot(vx, vz) > .004; }
    /** null, wenn geschlagen wurde. */
    static String hit(ServerPlayer p, int club) { if (moving()) return "Der Ball rollt noch"; if (java.lang.Math.hypot(p.getX() - bx, p.getZ() - bz) > 4) return "Geh näher zum Ball"; double a = java.lang.Math.toRadians(p.getYRot()), v = new double[]{.16, .42, .85}[club]; vx = -java.lang.Math.sin(a) * v; vz = java.lang.Math.cos(a) * v; strokes++; p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.MASTER, 1, .8f + club * .2f); return null; }
    private static boolean solid(ServerLevel lv, double x, double z) { return !lv.getBlockState(BlockPos.containing(x, F + 1.2, z)).isAir(); }
    /** true, wenn alle Löcher geschafft sind. */
    static boolean golfTick(ServerLevel lv, ServerPlayer p) { if (ball == null) return false; for (int i = 0; i < 4; i++) { double r = .17, nx = bx + vx / 4, nz = bz + vz / 4; if (solid(lv, nx + java.lang.Math.signum(vx) * r, bz)) { vx = -vx * .75; nx = bx; } if (solid(lv, bx, nz + java.lang.Math.signum(vz) * r)) { vz = -vz * .75; nz = bz; } bx = nx; bz = nz; if (java.lang.Math.hypot(bx - cup.getX() - .5, bz - cup.getZ() - .5) < .5 && java.lang.Math.hypot(vx, vz) < .5) { hole++; lv.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, .7f, 1.3f); if (hole >= HOLES) { ball.discard(); ball = null; return true; } tee(lv, p); return false; } } vx *= .965; vz *= .965; if (!moving()) vx = vz = 0; ball.setPos(bx, F + 1.18, bz); return false; }
    static void clear() { if (ball != null) ball.discard(); ball = null; }
    static void put(double x, double z) { bx = x; bz = z; } static BlockPos cup() { return cup; }
}
