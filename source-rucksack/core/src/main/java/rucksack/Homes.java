package rucksack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

/** Bis zu 5 Homes pro Spieler mit einem Menue (/home), dazu /sethome, /delhome und /home 1-5. */
public final class Homes {
    public static final int COUNT = 5;

    /** Ein gespeicherter Ort. Leere Dimension = Platz frei. */
    public record Home(String dim, double x, double y, double z, float yaw, float pitch) {
        public static final Home EMPTY = new Home("", 0, 0, 0, 0, 0);
        public static final Codec<Home> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("dim").forGetter(Home::dim),
                Codec.DOUBLE.fieldOf("x").forGetter(Home::x),
                Codec.DOUBLE.fieldOf("y").forGetter(Home::y),
                Codec.DOUBLE.fieldOf("z").forGetter(Home::z),
                Codec.FLOAT.fieldOf("yaw").forGetter(Home::yaw),
                Codec.FLOAT.fieldOf("pitch").forGetter(Home::pitch)).apply(i, Home::new));

        public boolean isSet() {
            return !dim.isEmpty();
        }
    }

    public static AttachmentType<List<Home>> HOMES;
    private static boolean inited;

    private Homes() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        HOMES = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("rucksackplus", "homes"),
                b -> b.persistent(Home.CODEC.listOf()).copyOnDeath().initializer(ArrayList::new));
    }

    public static Home get(ServerPlayer p, int slot) {
        List<Home> l = p.getAttached(HOMES);
        return l == null || slot >= l.size() ? Home.EMPTY : l.get(slot);
    }

    private static void put(ServerPlayer p, int slot, Home h) {
        List<Home> l = new ArrayList<>();
        List<Home> old = p.getAttached(HOMES);
        for (int i = 0; i < COUNT; i++) {
            l.add(old != null && i < old.size() ? old.get(i) : Home.EMPTY);
        }
        l.set(slot, h);
        p.setAttached(HOMES, l);
    }

    public static void set(ServerPlayer p, int slot) {
        put(p, slot, new Home(p.level().dimension().identifier().toString(), p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot()));
        p.sendSystemMessage(Component.literal("Home " + (slot + 1) + " gesetzt: " + describe(get(p, slot))).withStyle(ChatFormatting.GREEN));
    }

    public static void delete(ServerPlayer p, int slot) {
        put(p, slot, Home.EMPTY);
        p.sendSystemMessage(Component.literal("Home " + (slot + 1) + " gelöscht.").withStyle(ChatFormatting.YELLOW));
    }

    /** Teleportiert zum Home. Gibt false zurueck, wenn der Platz leer ist oder die Welt fehlt. */
    public static boolean go(ServerPlayer p, int slot) {
        Home h = get(p, slot);
        if (!h.isSet()) {
            p.sendSystemMessage(Component.literal("Home " + (slot + 1) + " ist noch leer. Setzen mit /sethome " + (slot + 1) + " oder im Menü /home.").withStyle(ChatFormatting.RED));
            return false;
        }
        ServerLevel w = p.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(h.dim())));
        if (w == null) {
            p.sendSystemMessage(Component.literal("Die Welt von Home " + (slot + 1) + " gibt es nicht mehr.").withStyle(ChatFormatting.RED));
            return false;
        }
        w.getChunk((int) Math.floor(h.x()) >> 4, (int) Math.floor(h.z()) >> 4);
        p.teleportTo(w, h.x(), h.y(), h.z(), Set.of(), h.yaw(), h.pitch(), true);
        p.sendSystemMessage(Component.literal("Willkommen in Home " + (slot + 1) + ".").withStyle(ChatFormatting.GREEN));
        return true;
    }

    static String dimName(String dim) {
        return switch (dim) {
            case "minecraft:overworld" -> "Oberwelt";
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "End";
            default -> dim;
        };
    }

    static String describe(Home h) {
        return dimName(h.dim()) + " " + Math.round(h.x()) + " " + Math.round(h.y()) + " " + Math.round(h.z());
    }

    // ---------------------------------------------------------------- Menue

    private static final int[] BED = { 11, 12, 13, 14, 15 };
    private static final int[] SET = { 2, 3, 4, 5, 6 };
    private static final int[] DEL = { 20, 21, 22, 23, 24 };

    static final class Menu extends ChestMenu {
        private final ServerPlayer owner;
        private final SimpleContainer box;

        Menu(int id, Inventory inv, ServerPlayer owner, SimpleContainer box) {
            super(MenuType.GENERIC_9x3, id, inv, box, 3);
            this.owner = owner;
            this.box = box;
            refresh(owner, box);
        }

        @Override
        public void clicked(int slot, int button, ContainerInput input, Player player) {
            if (slot >= 0 && slot < 27) {
                if (player instanceof ServerPlayer sp && input == ContainerInput.PICKUP) {
                    for (int i = 0; i < COUNT; i++) {
                        if (slot == BED[i]) {
                            sp.closeContainer();
                            go(sp, i);
                            return;
                        }
                        if (slot == SET[i]) {
                            set(sp, i);
                            refresh(sp, box);
                            return;
                        }
                        if (slot == DEL[i]) {
                            delete(sp, i);
                            refresh(sp, box);
                            return;
                        }
                    }
                }
                return;                                  // sonst nichts im Menue bewegen
            }
            if (input == ContainerInput.PICKUP_ALL || input == ContainerInput.QUICK_MOVE) {
                return;
            }
            super.clicked(slot, button, input, player);
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    static ItemStack named(net.minecraft.world.item.Item item, Component name, Component... lore) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, name);
        if (lore.length > 0) {
            s.set(DataComponents.LORE, new ItemLore(List.of(lore)));
        }
        return s;
    }

    static void refresh(ServerPlayer p, SimpleContainer box) {
        for (int i = 0; i < 27; i++) {
            box.setItem(i, named(Items.STAINED_GLASS_PANE.gray(), Component.literal(" ")));
        }
        for (int i = 0; i < COUNT; i++) {
            Home h = get(p, i);
            String n = "Home " + (i + 1);
            if (h.isSet()) {
                box.setItem(BED[i], named(Items.BED.red(), Component.literal(n).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                        Component.literal(describe(h)).withStyle(ChatFormatting.GRAY),
                        Component.literal("Klick: hinteleportieren").withStyle(ChatFormatting.YELLOW)));
                box.setItem(DEL[i], named(Items.DYE.red(), Component.literal(n + " löschen").withStyle(ChatFormatting.RED)));
                box.setItem(SET[i], named(Items.DYE.lime(), Component.literal(n + " hier neu setzen").withStyle(ChatFormatting.GREEN),
                        Component.literal("überschreibt das alte Home").withStyle(ChatFormatting.GRAY)));
            } else {
                box.setItem(BED[i], named(Items.BED.white(), Component.literal(n + " (frei)").withStyle(ChatFormatting.GRAY)));
                box.setItem(SET[i], named(Items.DYE.lime(), Component.literal(n + " hier setzen").withStyle(ChatFormatting.GREEN)));
            }
        }
    }

    public static void openMenu(ServerPlayer p) {
        SimpleContainer box = new SimpleContainer(27);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new Menu(id, inv, p, box), Component.literal("Deine Homes")));
    }
}
