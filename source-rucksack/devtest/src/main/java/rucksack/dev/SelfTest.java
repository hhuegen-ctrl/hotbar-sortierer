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
        check("Layout: linke Spalten links, rechte rechts vom Inventar, untere Reihe 15 breit", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            PlayerScreenHandler h = fp.playerScreenHandler;
            int xl = h.getSlot(46).x; int xr = h.getSlot(49).x; int xb0 = h.getSlot(64).x; int xb14 = h.getSlot(78).x;
            System.out.println("[SELFTEST]   x links " + xl + " rechts " + xr + " unten " + xb0 + ".." + xb14);
            return step(xl == 8 && xr == 224 && xb0 == 8 && xb14 == 224 + 18 * 2 && h.getSlot(46).y == 84, "Positionen");
        });
        check("Items: Multitool/Sichel registriert, Werkzeug-Eigenschaften", () -> {
            boolean reg = rucksack.ModItems.MULTITOOL_IRON != null && net.minecraft.registry.Registries.ITEM.getId(rucksack.ModItems.SICKLE_NETHERITE).toString().equals("rucksackplus:sickle_netherite");
            ItemStack m = new ItemStack(rucksack.ModItems.MULTITOOL_DIAMOND);
            net.minecraft.component.type.ToolComponent tc = m.get(net.minecraft.component.DataComponentTypes.TOOL);
            boolean stone = m.getMiningSpeedMultiplier(Blocks.STONE.getDefaultState()) > 1.0f && m.isSuitableFor(Blocks.OBSIDIAN.getDefaultState());
            boolean wood = m.getMiningSpeedMultiplier(Blocks.OAK_LOG.getDefaultState()) > 1.0f;
            boolean dirt = m.getMiningSpeedMultiplier(Blocks.DIRT.getDefaultState()) > 1.0f;
            boolean web = m.getMiningSpeedMultiplier(Blocks.COBWEB.getDefaultState()) > 5.0f;
            boolean ironNoObs = !new ItemStack(rucksack.ModItems.MULTITOOL_IRON).isSuitableFor(Blocks.OBSIDIAN.getDefaultState());
            boolean durab = m.getMaxDamage() == 1561 * 2;
            boolean fire = rucksack.ModItems.MULTITOOL_NETHERITE.getComponents().contains(net.minecraft.component.DataComponentTypes.DAMAGE_RESISTANT);
            return step(reg && tc != null, "registriert") & step(stone, "Stein+Obsidian") & step(wood, "Holz") & step(dirt, "Erde")
                    & step(web, "Spinnennetz") & step(ironNoObs, "Eisen kein Obsidian") & step(durab, "Haltbarkeit " + m.getMaxDamage()) & step(fire, "feuerfest");
        });
        check("Items: Tags (Verzauberbar mit Schwert/Spitzhacke/Axt/Schaufel/Hacke-Verzauberungen)", () -> {
            ItemStack m = new ItemStack(rucksack.ModItems.MULTITOOL_IRON);
            ItemStack sk = new ItemStack(rucksack.ModItems.SICKLE_IRON);
            boolean t = m.isIn(net.minecraft.registry.tag.ItemTags.SWORDS) && m.isIn(net.minecraft.registry.tag.ItemTags.PICKAXES)
                    && m.isIn(net.minecraft.registry.tag.ItemTags.AXES) && m.isIn(net.minecraft.registry.tag.ItemTags.SHOVELS)
                    && m.isIn(net.minecraft.registry.tag.ItemTags.HOES) && sk.isIn(net.minecraft.registry.tag.ItemTags.HOES);
            var reg = world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
            boolean silk = reg.getOrThrow(Enchantments.SILK_TOUCH).value().isAcceptableItem(m);
            boolean fort = reg.getOrThrow(Enchantments.FORTUNE).value().isAcceptableItem(m);
            boolean sharp = reg.getOrThrow(Enchantments.SHARPNESS).value().isAcceptableItem(m);
            boolean eff = reg.getOrThrow(Enchantments.EFFICIENCY).value().isAcceptableItem(m);
            return step(t, "Tags") & step(silk && fort, "Behutsamkeit/Glueck") & step(sharp && eff, "Schaerfe/Effizienz");
        });
        check("Multitool: 10 % schneller als das Einzelwerkzeug der gleichen Stufe", () -> {
            Object[][] t = {
                { rucksack.ModItems.MULTITOOL_IRON, Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_HOE },
                { rucksack.ModItems.MULTITOOL_DIAMOND, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE },
                { rucksack.ModItems.MULTITOOL_NETHERITE, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE } };
            net.minecraft.block.BlockState[] b = { Blocks.STONE.getDefaultState(), Blocks.OAK_LOG.getDefaultState(), Blocks.DIRT.getDefaultState(), Blocks.HAY_BLOCK.getDefaultState() };
            boolean ok = true;
            for (Object[] r : t) {
                float multi = ((net.minecraft.item.Item) r[0]).getDefaultStack().getMiningSpeedMultiplier(b[0]);
                for (int i = 0; i < 4; i++) {
                    float single = ((net.minecraft.item.Item) r[i + 1]).getDefaultStack().getMiningSpeedMultiplier(b[i]);
                    float mm = ((net.minecraft.item.Item) r[0]).getDefaultStack().getMiningSpeedMultiplier(b[i]);
                    boolean good = Math.abs(mm / single - 1.1f) < 0.01f;
                    System.out.println("[SELFTEST]   " + r[0] + " " + b[i].getBlock().getName().getString() + ": " + mm + " vs " + single + (good ? "" : "  <-- ABWEICHUNG"));
                    ok &= good;
                }
            }
            return ok;
        });
        check("Labortisch: Rezept braucht 4 verschiedene Fleischsorten, Laborraum-Rezept", () -> {
            var rm = server.getRecipeManager();
            var key = RegistryKey.of(RegistryKeys.RECIPE, Identifier.of("rucksackplus", "lab_table"));
            var rec = rm.get(key).orElseThrow().value();
            java.util.function.BiFunction<ItemStack[], Boolean, Boolean> m = (meats, ignored) -> {
                List<ItemStack> g = new ArrayList<>();
                ItemStack d = new ItemStack(Items.DIAMOND_BLOCK);
                ItemStack e = new ItemStack(Items.ENCHANTING_TABLE);
                g.add(d.copy()); g.add(meats[0]); g.add(d.copy());
                g.add(meats[1]); g.add(e); g.add(meats[2]);
                g.add(d.copy()); g.add(meats[3]); g.add(d.copy());
                return ((net.minecraft.recipe.CraftingRecipe) rec).matches(net.minecraft.recipe.input.CraftingRecipeInput.create(3, 3, g), world);
            };
            boolean four = m.apply(new ItemStack[] { new ItemStack(Items.BEEF), new ItemStack(Items.PORKCHOP), new ItemStack(Items.CHICKEN), new ItemStack(Items.COOKED_COD) }, false);
            boolean dup = m.apply(new ItemStack[] { new ItemStack(Items.BEEF), new ItemStack(Items.BEEF), new ItemStack(Items.CHICKEN), new ItemStack(Items.COOKED_COD) }, false);
            boolean notMeat = m.apply(new ItemStack[] { new ItemStack(Items.BEEF), new ItemStack(Items.PORKCHOP), new ItemStack(Items.CHICKEN), new ItemStack(Items.APPLE) }, false);
            var rk2 = RegistryKey.of(RegistryKeys.RECIPE, Identifier.of("rucksackplus", "lab_room"));
            boolean roomRec = rm.get(rk2).isPresent();
            boolean res = ((net.minecraft.recipe.CraftingRecipe) rec).craft(net.minecraft.recipe.input.CraftingRecipeInput.create(3, 3, java.util.Collections.nCopies(9, new ItemStack(Items.STONE))), world.getRegistryManager()).isOf(rucksack.ModBlocks.LAB_TABLE_ITEM);
            return step(four, "4 verschiedene -> passt") & step(!dup, "doppelte Sorte -> passt nicht") & step(!notMeat, "kein Fleisch -> passt nicht") & step(roomRec, "Laborraum-Rezept") & step(res, "Ergebnis Labortisch");
        });
        check("Laborraum: 10x10x5, Tuer, grosser Labortisch in der Mitte, Platzpruefung", () -> {
            net.minecraft.util.math.BlockPos base = new net.minecraft.util.math.BlockPos(200, 100, 200);
            net.minecraft.util.math.Direction door = net.minecraft.util.math.Direction.NORTH;
            net.minecraft.util.math.BlockPos o = rucksack.LabRoomItem.origin(base, door);
            for (int x = -2; x <= 12; x++) for (int y = -1; y <= 7; y++) for (int z = -2; z <= 12; z++)
                world.setBlockState(o.add(x, y, z), y == -1 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
            boolean space = rucksack.LabRoomItem.hasSpace(world, o);
            world.setBlockState(o.add(3, 2, 3), Blocks.OBSIDIAN.getDefaultState());
            boolean blocked = !rucksack.LabRoomItem.hasSpace(world, o);
            world.setBlockState(o.add(3, 2, 3), Blocks.DIRT.getDefaultState());
            boolean soft = rucksack.LabRoomItem.hasSpace(world, o);
            rucksack.LabRoomItem.build(world, o, door);
            boolean table = true;
            for (int dx = 4; dx <= 5; dx++) for (int dz = 4; dz <= 5; dz++) table &= world.getBlockState(o.add(dx, 0, dz)).isOf(rucksack.ModBlocks.LAB_TABLE) && world.getBlockEntity(o.add(dx, 0, dz)) instanceof rucksack.LabTableEntity;
            boolean doorOpen = true;
            for (int dy = 0; dy <= 2; dy++) for (int dx = 4; dx <= 5; dx++) doorOpen &= world.getBlockState(o.add(dx, dy, 0)).isAir();
            boolean doorLintel = world.getBlockState(o.add(4, 3, 0)).isOf(Blocks.QUARTZ_BRICKS);
            boolean wallS = world.getBlockState(o.add(0, 0, 5)).isOf(Blocks.QUARTZ_BRICKS) && world.getBlockState(o.add(9, 1, 6)).isOf(Blocks.GLASS) && world.getBlockState(o.add(9, 0, 6)).isOf(Blocks.QUARTZ_BRICKS) && world.getBlockState(o.add(3, 2, 9)).isOf(Blocks.GLASS) && world.getBlockState(o.add(9, 1, 5)).isOf(Blocks.QUARTZ_BRICKS);
            boolean pillar = world.getBlockState(o.add(0, 3, 9)).isOf(Blocks.QUARTZ_PILLAR);
            boolean roof = world.getBlockState(o.add(0, 4, 0)).isOf(Blocks.SMOOTH_QUARTZ) && world.getBlockState(o.add(9, 4, 9)).isOf(Blocks.SMOOTH_QUARTZ) && world.getBlockState(o.add(4, 4, 4)).isOf(Blocks.SEA_LANTERN);
            boolean outside = world.getBlockState(o.add(10, 1, 4)).isAir() && world.getBlockState(o.add(4, 5, 4)).isAir() && world.getBlockState(o.add(-1, 1, 4)).isAir();
            boolean inside = world.getBlockState(o.add(2, 2, 2)).isAir() && world.getBlockState(o.add(7, 3, 7)).isAir() && world.getBlockState(o.add(3, 2, 3)).isAir();
            return step(space, "Platz") & step(blocked, "Obsidian blockiert") & step(soft, "Erde wird ueberbaut") & step(table, "2x2 Labortisch + Block-Entity") & step(doorOpen, "Tuer 2x3 offen")
                    & step(doorLintel, "Tuersturz") & step(wallS, "Wand+Fenster") & step(pillar, "Eckpfeiler") & step(roof, "Dach+Lampe") & step(outside, "nichts ausserhalb") & step(inside, "Innenraum frei");
        });
        check("Labortisch: merkt sich den Spieler (auch nach Speichern/Laden)", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            net.minecraft.util.math.BlockPos p = new net.minecraft.util.math.BlockPos(230, 100, 230);
            world.setBlockState(p, rucksack.ModBlocks.LAB_TABLE.getDefaultState());
            rucksack.LabTableEntity be = (rucksack.LabTableEntity) world.getBlockEntity(p);
            be.setOwner(fp.getUuid(), "Hannes");
            var nbt = be.createNbt(world.getRegistryManager());
            boolean saved = nbt.getString("owner", "").equals(fp.getUuid().toString()) && nbt.getString("owner_name", "").equals("Hannes");
            rucksack.LabTableEntity be2 = new rucksack.LabTableEntity(p, world.getBlockState(p));
            try (var logging = new net.minecraft.util.ErrorReporter.Logging(net.minecraft.util.Util.class.getSimpleName() == null ? null : new net.minecraft.util.ErrorReporter.Context() { public String getName() { return "test"; } }, org.slf4j.LoggerFactory.getLogger("lab"))) {
                be2.read(net.minecraft.storage.NbtReadView.create(logging, world.getRegistryManager(), nbt));
            }
            boolean loaded = fp.getUuid().equals(be2.getOwner()) && be2.getOwnerName().equals("Hannes");
            return step(saved, "gespeichert") & step(loaded, "geladen");
        });
        check("Labortisch: Besitzer wird an alle Tische des 2x2-Tischs weitergegeben und an den Client geschickt", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            net.minecraft.util.math.BlockPos p = new net.minecraft.util.math.BlockPos(260, 100, 260);
            for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) world.setBlockState(p.add(dx, 0, dz), rucksack.ModBlocks.LAB_TABLE.getDefaultState());
            // Weitergabe wie beim Rechtsklick
            world.getBlockState(p).onUse(world, fp, new net.minecraft.util.hit.BlockHitResult(Vec3d.ofCenter(p), net.minecraft.util.math.Direction.UP, p, false));
            boolean all = true;
            for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) all &= world.getBlockEntity(p.add(dx, 0, dz)) instanceof rucksack.LabTableEntity t && fp.getUuid().equals(t.getOwner());
            rucksack.LabTableEntity be = (rucksack.LabTableEntity) world.getBlockEntity(p);
            var pkt = be.toUpdatePacket();
            var init = be.toInitialChunkDataNbt(world.getRegistryManager());
            return step(all, "alle 4 Tische haben den Besitzer") & step(pkt != null, "Update-Paket") & step(init.getString("owner", "").equals(fp.getUuid().toString()), "Besitzer im Chunk-Paket");
        });
        check("Items: Rezepte vorhanden", () -> {
            var rm = server.getRecipeManager();
            int n = 0;
            for (String id : new String[] { "multitool_iron", "multitool_diamond", "multitool_netherite", "sickle_iron", "sickle_diamond", "sickle_netherite" }) {
                var key = RegistryKey.of(net.minecraft.registry.RegistryKeys.RECIPE, Identifier.of("rucksackplus", id));
                boolean has = rm.get(key).isPresent();
                System.out.println("[SELFTEST]   Rezept " + id + ": " + has);
                if (has) n++;
            }
            return n == 6;
        });
        check("Multitool: Umschalten Behutsamkeit <-> Glueck", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            var reg = world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
            var silk = reg.getOrThrow(Enchantments.SILK_TOUCH);
            var fort = reg.getOrThrow(Enchantments.FORTUNE);
            ItemStack m = new ItemStack(rucksack.ModItems.MULTITOOL_DIAMOND);
            net.minecraft.enchantment.EnchantmentHelper.apply(m, b -> { b.set(silk, 1); });
            fp.getInventory().setStack(fp.getInventory().getSelectedSlot(), m);
            int ls = net.minecraft.enchantment.EnchantmentHelper.getLevel(silk, m);
            rucksack.ModeSwitch.toggle(fp);
            int s1 = net.minecraft.enchantment.EnchantmentHelper.getLevel(silk, m);
            int f1 = net.minecraft.enchantment.EnchantmentHelper.getLevel(fort, m);
            // Glueck III per Amboss/Tisch hinzufuegen, waehrend Behutsamkeit geparkt ist
            net.minecraft.enchantment.EnchantmentHelper.apply(m, b -> b.set(fort, 3));
            rucksack.ModeSwitch.toggle(fp); // Glueck aktiv -> parken, Behutsamkeit zurueck
            int s2 = net.minecraft.enchantment.EnchantmentHelper.getLevel(silk, m);
            int f2 = net.minecraft.enchantment.EnchantmentHelper.getLevel(fort, m);
            rucksack.ModeSwitch.toggle(fp); // zurueck zu Glueck III
            int s3 = net.minecraft.enchantment.EnchantmentHelper.getLevel(silk, m);
            int f3 = net.minecraft.enchantment.EnchantmentHelper.getLevel(fort, m);
            return step(ls == 1, "Start Behutsamkeit") & step(s1 == 0 && f1 == 0, "nach 1. Umschalten nichts aktiv (kein Glueck vorhanden): " + s1 + "," + f1)
                    & step(s2 == 1 && f2 == 0, "2. Umschalten: Behutsamkeit " + s2 + " Glueck " + f2)
                    & step(s3 == 0 && f3 == 3, "3. Umschalten: " + s3 + "," + f3);
        });
        check("Hardcore-Startpaket: Full Iron", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            rucksack.StarterKit.give(fp);
            return step(fp.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD).isOf(Items.IRON_HELMET)
                    && fp.getEquippedStack(net.minecraft.entity.EquipmentSlot.FEET).isOf(Items.IRON_BOOTS)
                    && fp.getInventory().count(Items.IRON_PICKAXE) >= 1 && fp.getInventory().count(Items.IRON_HOE) >= 1 && fp.getInventory().count(Items.IRON_AXE) >= 1 && fp.getInventory().count(Items.IRON_SHOVEL) >= 1 && fp.getInventory().count(Items.IRON_SWORD) >= 1, "Ruestung + Werkzeug");
        });
        check("Sichel: erntet Gras, Blumen, reifen Weizen, Zuckerrohr (Basis bleibt)", () -> {
            ServerPlayerEntity fp = FakePlayer.get(world);
            net.minecraft.util.math.BlockPos base = new net.minecraft.util.math.BlockPos(40, 100, 40);
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                world.setBlockState(base.add(x, -1, z), Blocks.GRASS_BLOCK.getDefaultState());
                world.setBlockState(base.add(x, 0, z), Blocks.SHORT_GRASS.getDefaultState());
            }
            world.setBlockState(base.add(1, 0, 0), Blocks.POPPY.getDefaultState());
            world.setBlockState(base.add(0, -1, 1), Blocks.FARMLAND.getDefaultState());
            world.setBlockState(base.add(-1, -1, 0), Blocks.FARMLAND.getDefaultState());
            world.setBlockState(base.add(0, 0, 1), Blocks.WHEAT.getDefaultState().with(net.minecraft.block.CropBlock.AGE, 7));
            world.setBlockState(base.add(-1, 0, 0), Blocks.WHEAT.getDefaultState().with(net.minecraft.block.CropBlock.AGE, 2)); // unreif
            world.setBlockState(base.add(0, -1, -1), Blocks.SAND.getDefaultState());
            world.setBlockState(base.add(1, -1, -1), Blocks.WATER.getDefaultState());
            for (int y = 0; y < 3; y++) world.setBlockState(base.add(0, y, -1), Blocks.SUGAR_CANE.getDefaultState());
            ItemStack sk = new ItemStack(rucksack.ModItems.SICKLE_IRON);
            int n = rucksack.SickleHarvest.harvestArea(world, fp, base, sk, 1);
            boolean grassGone = world.getBlockState(base.add(1, 0, 1)).isAir();
            boolean farOk = world.getBlockState(base.add(3, 0, 3)).isOf(Blocks.SHORT_GRASS);
            boolean unripe = world.getBlockState(base.add(-1, 0, 0)).isOf(Blocks.WHEAT);
            boolean caneBase = world.getBlockState(base.add(0, 0, -1)).isOf(Blocks.SUGAR_CANE) && world.getBlockState(base.add(0, 1, -1)).isAir();
            boolean dmg = sk.getDamage() > 0;
            return step(n > 5, "geerntet: " + n) & step(grassGone, "Gras weg") & step(farOk, "Fern bleibt") & step(unripe, "unreifer Weizen bleibt")
                    & step(caneBase, "Zuckerrohr-Basis bleibt, oben weg") & step(dmg, "Sichel nimmt Schaden");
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
