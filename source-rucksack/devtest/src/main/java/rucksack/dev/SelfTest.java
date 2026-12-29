package rucksack.dev;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.VillagerProfession;
import rucksack.Backpack;
import rucksack.BackpackHandler;
import rucksack.BackpackView;

/** Prueft auf einem echten Test-Server, was sich ohne Spieler pruefen laesst. */
public final class SelfTest {
    private static int fails = 0;

    private static void check(String name, Callable<Boolean> c) {
        try {
            boolean ok = c.call();
            if (!ok) {
                fails++;
            }
            System.out.println("[SELFTEST] " + (ok ? "OK    " : "FEHLER") + " " + name);
        } catch (Throwable t) {
            fails++;
            System.out.println("[SELFTEST] FEHLER " + name + " -> " + t);
            t.printStackTrace(System.out);
        }
    }

    private static boolean step(boolean ok, String label) {
        if (!ok) {
            System.out.println("[SELFTEST]   Schritt fehlgeschlagen: " + label);
        }
        return ok;
    }

    static void run(MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        RegistryOps<JsonElement> ops = server.getRegistryManager().getOps(JsonOps.INSTANCE);

        // ----- Stapelgroesse -----
        check("Erde stapelt bis 128", () -> new ItemStack(Items.DIRT).getMaxCount() == 128);
        check("Ender-Perle bleibt bei 16", () -> new ItemStack(Items.ENDER_PEARL).getMaxCount() == 16);
        check("Schwert bleibt bei 1", () -> new ItemStack(Items.DIAMOND_SWORD).getMaxCount() == 1);
        check("Stapel mit 128 wird gespeichert und gelesen", () -> {
            ItemStack st = new ItemStack(Items.DIRT, 128);
            DataResult<JsonElement> enc = ItemStack.CODEC.encodeStart(ops, st);
            if (enc.result().isEmpty()) {
                System.out.println("[SELFTEST]   Speichern: " + enc.error());
                return false;
            }
            DataResult<ItemStack> dec = ItemStack.CODEC.parse(ops, enc.result().get());
            return dec.result().isPresent() && dec.result().get().getCount() == 128;
        });
        check("Inventar-Slot fasst 128", () -> {
            SimpleInventory inv = new SimpleInventory(2);
            ItemStack left = inv.addStack(new ItemStack(Items.DIRT, 128));
            return inv.getMaxCountPerStack() == 128 && left.isEmpty() && inv.getStack(0).getCount() == 128;
        });

        // ----- Netherit mit Fortune -----
        check("Altes Trümmerteil: Fortune gibt Netherit-Schrott, ohne Fortune das Trümmerteil", () -> {
            RegistryKey<LootTable> key = RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of("minecraft", "blocks/ancient_debris"));
            LootTable table = server.getReloadableRegistries().getLootTable(key);
            RegistryEntry<Enchantment> fortune = server.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
            ItemStack withFortune = new ItemStack(Items.NETHERITE_PICKAXE);
            withFortune.addEnchantment(fortune, 3);
            ItemStack plain = new ItemStack(Items.NETHERITE_PICKAXE);
            boolean scrap = false;
            boolean debris = false;
            for (int i = 0; i < 20; i++) {
                LootWorldContext a = new LootWorldContext.Builder(world).add(LootContextParameters.ORIGIN, Vec3d.ZERO)
                        .add(LootContextParameters.TOOL, withFortune)
                        .add(LootContextParameters.BLOCK_STATE, Blocks.ANCIENT_DEBRIS.getDefaultState())
                        .build(LootContextTypes.BLOCK);
                for (ItemStack s : table.generateLoot(a)) {
                    if (s.isOf(Items.NETHERITE_SCRAP)) {
                        scrap = true;
                    }
                    if (s.isOf(Items.ANCIENT_DEBRIS)) {
                        return false; // mit Fortune darf es kein Truemmerteil geben
                    }
                }
            }
            LootWorldContext b = new LootWorldContext.Builder(world).add(LootContextParameters.ORIGIN, Vec3d.ZERO)
                    .add(LootContextParameters.TOOL, plain)
                    .add(LootContextParameters.BLOCK_STATE, Blocks.ANCIENT_DEBRIS.getDefaultState())
                    .build(LootContextTypes.BLOCK);
            for (ItemStack s : table.generateLoot(b)) {
                if (s.isOf(Items.ANCIENT_DEBRIS)) {
                    debris = true;
                }
            }
            return scrap && debris;
        });

        // ----- Villager -----
        check("Pfeilmacher Stufe 3 bietet Windstoss-Handel", () -> {
            VillagerEntity v = EntityType.VILLAGER.create(world, SpawnReason.COMMAND);
            RegistryEntry<VillagerProfession> fletcher = server.getRegistryManager()
                    .getOrThrow(RegistryKeys.VILLAGER_PROFESSION).getOrThrow(VillagerProfession.FLETCHER);
            v.setVillagerData(v.getVillagerData().withProfession(fletcher).withLevel(3));
            boolean sells = false;
            boolean buys = false;
            for (TradeOffer o : v.getOffers()) {
                if (o.getSellItem().isOf(Items.WIND_CHARGE)) {
                    sells = true;
                }
                if (o.getDisplayedFirstBuyItem().isOf(Items.WIND_CHARGE)) {
                    buys = true;
                }
            }
            return sells && buys;
        });

        // ----- Rucksack -----
        check("Rucksack: 3 Reihen am Anfang, Inhalt bleibt erhalten, Ausbau kostet 10 Level", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            fp.addExperienceLevels(25);
            if (!step(Backpack.rows(fp) == 3, "3 Reihen am Anfang")) {
                return false;
            }
            BackpackView view = new BackpackView(fp);
            view.setStack(0, new ItemStack(Items.DIRT, 128));
            BackpackView again = new BackpackView(fp);
            if (!step(again.getStack(0).getCount() == 128 && again.getStack(0).isOf(Items.DIRT), "Inhalt bleibt erhalten, ist: " + again.getStack(0))) {
                return false;
            }
            BackpackHandler h = new BackpackHandler(1, fp.getInventory(), again, fp);
            // Gesperrte Reihe: Klick mit Item in der Hand aendert nichts
            h.setCursorStack(new ItemStack(Items.STONE, 5));
            h.onSlotClick(30, 0, SlotActionType.PICKUP, fp);
            if (!step(again.getStack(30).isOf(Items.BARRIER) && h.getCursorStack().getCount() == 5, "gesperrter Slot unveraendert, ist: " + again.getStack(30) + ", Cursor " + h.getCursorStack())) {
                return false;
            }
            h.setCursorStack(ItemStack.EMPTY);
            // Ausbau
            int before = fp.experienceLevel;
            h.onSlotClick(BackpackView.UPGRADE_SLOT, 0, SlotActionType.PICKUP, fp);
            if (!step(Backpack.rows(fp) == 4 && fp.experienceLevel == before - 10, "Ausbau auf 4 Reihen, Reihen=" + Backpack.rows(fp) + " Level " + before + "->" + fp.experienceLevel)) {
                return false;
            }
            if (!step(again.getStack(27).isEmpty() && again.getStack(0).isOf(Items.DIRT), "neue Reihe leer, Slot 27: " + again.getStack(27))) {
                return false;
            }
            h.onSlotClick(BackpackView.UPGRADE_SLOT, 0, SlotActionType.PICKUP, fp);
            h.onSlotClick(BackpackView.UPGRADE_SLOT, 0, SlotActionType.PICKUP, fp); // jetzt ist Schluss
            return Backpack.rows(fp) == 5 && fp.experienceLevel == before - 20;
        });
        check("Rucksack: zu wenig Level -> kein Ausbau", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            Backpack.setLevel(fp, 0);
            fp.setExperienceLevel(3);
            BackpackView view = new BackpackView(fp);
            BackpackHandler h = new BackpackHandler(2, fp.getInventory(), view, fp);
            h.onSlotClick(BackpackView.UPGRADE_SLOT, 0, SlotActionType.PICKUP, fp);
            return Backpack.rows(fp) == 3 && fp.experienceLevel == 3;
        });
        world.setChunkForced(0, 0, true);
        int[] ticks = { 0 };
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(srv -> {
            if (++ticks[0] == 60) {
                deathTest(srv, world);
                System.out.println("[SELFTEST] ENDE: " + (fails == 0 ? "ALLES OK" : fails + " FEHLER"));
                srv.stop(false);
            }
        });
    }

    private static void deathTest(MinecraftServer server, ServerWorld world) {
        check("Rucksack: beim Tod fallen die Items", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            Backpack.setLevel(fp, 0);
            BackpackView view = new BackpackView(fp);
            view.setStack(1, new ItemStack(Items.GOLD_INGOT, 7));
            ServerLivingEntityEvents.AFTER_DEATH.invoker().afterDeath(fp, world.getDamageSources().generic());
            boolean empty = Backpack.contents(fp).stream().allMatch(ItemStack::isEmpty);
            List<ItemEntity> drops = world.getEntitiesByClass(ItemEntity.class, new Box(fp.getX() - 3, fp.getY() - 3, fp.getZ() - 3, fp.getX() + 3, fp.getY() + 3, fp.getZ() + 3), e -> true);
            boolean found = drops.stream().anyMatch(e -> e.getStack().isOf(Items.GOLD_INGOT) && e.getStack().getCount() == 7);
            System.out.println("[SELFTEST]   Spieler bei " + fp.getX() + "," + fp.getY() + "," + fp.getZ() + " Chunk geladen: " + world.isChunkLoaded(fp.getBlockPos()));
            List<ItemEntity> all = world.getEntitiesByClass(ItemEntity.class, new Box(-200, -100, -200, 200, 400, 200), e -> true);
            System.out.println("[SELFTEST]   Item-Entities in der Welt: " + all.size());
            step(empty, "Rucksack leer nach Tod");
            step(found, "Items als Drops gefunden (" + drops.size() + " Entities)");
            return empty && found;
        });

    }
}
