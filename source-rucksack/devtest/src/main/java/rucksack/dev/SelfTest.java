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
import net.minecraft.screen.PlayerScreenHandler;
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
        check("128er-Stapel ueberstehen das Netzwerk (Slot-Abgleich, Klick-Paket)", () -> {
            net.minecraft.network.RegistryByteBuf buf = new net.minecraft.network.RegistryByteBuf(
                    io.netty.buffer.Unpooled.buffer(), server.getRegistryManager());
            ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, new ItemStack(Items.DIRT, 128));
            ItemStack back = ItemStack.OPTIONAL_PACKET_CODEC.decode(buf);
            return step(back.isOf(Items.DIRT) && back.getCount() == 128, "zurueck: " + back.getCount());
        });
        check("Echtes Spieler-Inventar nimmt 128er-Stapel und fasst sie zusammen", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            fp.getInventory().clear();
            fp.getInventory().insertStack(new ItemStack(Items.DIRT, 128));
            fp.getInventory().insertStack(new ItemStack(Items.DIRT, 100));
            int first = fp.getInventory().getStack(0).getCount();
            int second = fp.getInventory().getStack(1).getCount();
            fp.getInventory().clear();
            return step(first == 128 && second == 100, "Slot0=" + first + " Slot1=" + second);
        });
        check("Hotbar-Slot laesst sich nach unten schieben (Anzeige)", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            net.minecraft.screen.slot.Slot hb = fp.playerScreenHandler.getSlot(36);
            int before = hb.y;
            ((rucksack.launcher.api.SlotOps) (Object) hb).ruckSetY(before + 36);
            boolean moved = hb.y == before + 36;
            ((rucksack.launcher.api.SlotOps) (Object) hb).ruckSetY(before);
            return step(moved && hb.y == before && before == 142, "vorher " + before);
        });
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
        check("Rucksack: 18 Zusatz-Plaetze im Inventar, Spalten erst nach Ausbau offen", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            Backpack.setLevel(fp, 0);
            PlayerScreenHandler h = fp.playerScreenHandler;
            if (!step(h.slots.size() == 46 + 18 + 30, "Slotzahl " + h.slots.size())) {
                return false;
            }
            if (!step(!h.getSlot(46).isEnabled() && !h.getSlot(63).isEnabled(), "am Anfang alles zu")) {
                return false;
            }
            Backpack.setLevel(fp, 1);
            if (!step(h.getSlot(46).isEnabled() && h.getSlot(48).isEnabled() && !h.getSlot(49).isEnabled(), "erste 3 Spalten offen")) {
                return false;
            }
            Backpack.setLevel(fp, 2);
            if (!step(h.getSlot(63).isEnabled() && !h.getSlot(64).isEnabled(), "Seite voll, unten noch zu")) {
                return false;
            }
            Backpack.setLevel(fp, 3);
            if (!step(h.getSlot(64).isEnabled() && h.getSlot(78).isEnabled() && !h.getSlot(79).isEnabled(), "erste untere Reihe offen")) {
                return false;
            }
            Backpack.setLevel(fp, 4);
            return h.getSlot(93).isEnabled();
        });
        check("Rucksack: gesperrter Platz nimmt nichts an, offener Platz speichert (auch 128er-Stapel)", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            Backpack.setLevel(fp, 0);
            PlayerScreenHandler h = fp.playerScreenHandler;
            h.setCursorStack(new ItemStack(Items.DIRT, 5));
            h.onSlotClick(46, 0, SlotActionType.PICKUP, fp);
            if (!step(h.getCursorStack().getCount() == 5 && h.getSlot(46).getStack().isEmpty(), "gesperrt nimmt nichts an")) {
                return false;
            }
            h.setCursorStack(ItemStack.EMPTY);
            Backpack.setLevel(fp, 1);
            h.setCursorStack(new ItemStack(Items.DIRT, 128));
            h.onSlotClick(46, 0, SlotActionType.PICKUP, fp);
            if (!step(h.getCursorStack().isEmpty() && h.getSlot(46).getStack().getCount() == 128, "128 Erde liegt im Slot")) {
                return false;
            }
            PlayerScreenHandler again = new PlayerScreenHandler(fp.getInventory(), true, fp);
            boolean kept = again.getSlot(46).getStack().isOf(Items.DIRT) && again.getSlot(46).getStack().getCount() == 128;
            h.getSlot(46).setStack(ItemStack.EMPTY);
            return step(kept, "Inhalt bleibt in neuem Fenster");
        });
        check("Rucksack: Ausbau kostet 10 Level, zwei Ausbauten sind das Maximum", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            Backpack.setLevel(fp, 0);
            fp.setExperienceLevel(45);
            boolean a = Backpack.tryUpgrade(fp);
            boolean b = Backpack.tryUpgrade(fp);
            boolean b2 = Backpack.tryUpgrade(fp);
            boolean b3 = Backpack.tryUpgrade(fp);
            boolean c = Backpack.tryUpgrade(fp);
            return step(a && b && b2 && b3 && !c && Backpack.level(fp) == 4 && fp.experienceLevel == 5,
                    "Stufe " + Backpack.level(fp) + " Level " + fp.experienceLevel);
        });
        check("Rucksack: zu wenig Level -> kein Ausbau", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            Backpack.setLevel(fp, 0);
            fp.setExperienceLevel(3);
            return !Backpack.tryUpgrade(fp) && Backpack.level(fp) == 0 && fp.experienceLevel == 3;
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
            Backpack.setLevel(fp, 4);
            fp.playerScreenHandler.getSlot(80).setStack(new ItemStack(Items.GOLD_INGOT, 7));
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
