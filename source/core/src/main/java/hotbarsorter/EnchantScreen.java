package hotbarsorter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;

/** Enchantments fuer ein Item festlegen: Klick erhoeht die Stufe, Shift + Klick senkt sie. */
public class EnchantScreen extends Screen {
    private static final class Ench {
        final String id;
        final Text name;
        final int max;
        final net.minecraft.registry.entry.RegistryEntry<Enchantment> entry;

        Ench(String id, Text name, int max, net.minecraft.registry.entry.RegistryEntry<Enchantment> entry) {
            this.id = id;
            this.name = name;
            this.max = max;
            this.entry = entry;
        }
    }

    private final Screen parent;
    private final Item item;
    private final Map<String, Integer> chosen;
    private final Consumer<Map<String, Integer>> onDone;
    private final List<Ench> list = new ArrayList<>();
    private final List<ButtonWidget> buttons = new ArrayList<>();

    public EnchantScreen(Screen parent, Item item, Map<String, Integer> start,
            Consumer<Map<String, Integer>> onDone) {
        super(Text.literal("Enchantments"));
        this.parent = parent;
        this.item = item;
        this.chosen = new LinkedHashMap<>(start);
        this.onDone = onDone;
    }

    private Text label(Ench e) {
        int lvl = chosen.getOrDefault(e.id, 0);
        return Text.literal(e.name.getString() + "  " + (lvl == 0 ? "–" : String.valueOf(lvl)));
    }

    @Override
    protected void init() {
        list.clear();
        buttons.clear();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != null) {
            ItemStack probe = new ItemStack(item);
            mc.world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).streamEntries().forEach(entry -> {
                Enchantment en = entry.value();
                String id = entry.registryKey().getValue().toString();
                if (!id.contains("curse") && en.isSupportedItem(probe)) {
                    list.add(new Ench(id, en.description(), en.getMaxLevel(), entry));
                }
            });
        }
        list.sort((a, b) -> a.name.getString().compareToIgnoreCase(b.name.getString()));

        int cx = width / 2;
        int cols = 3;
        int rows = (list.size() + cols - 1) / cols;
        for (int i = 0; i < list.size(); i++) {
            final Ench e = list.get(i);
            int col = i % cols;
            int row = i / cols;
            buttons.add(addDrawableChild(ButtonWidget.builder(label(e), btn -> {
                int lvl = chosen.getOrDefault(e.id, 0);
                int next = MinecraftClient.getInstance().isShiftPressed()
                        ? (lvl - 1 + e.max + 1) % (e.max + 1)
                        : (lvl + 1) % (e.max + 1);
                if (next == 0) {
                    chosen.remove(e.id);
                } else {
                    chosen.put(e.id, next);
                    // Passt nicht zusammen (z. B. Schaerfe und Bann): das andere auf 0 setzen
                    for (Ench o : list) {
                        if (o != e && chosen.containsKey(o.id)
                                && !Enchantment.canBeCombined(e.entry, o.entry)) {
                            chosen.remove(o.id);
                        }
                    }
                }
                for (int k = 0; k < list.size(); k++) {
                    buttons.get(k).setMessage(label(list.get(k)));
                }
            }).dimensions(cx - 156 + col * 105, 40 + row * 22, 102, 20).build()));
        }
        int y = 40 + rows * 22 + 8;
        addDrawableChild(ButtonWidget.builder(Text.literal("Fertig"), b -> {
            onDone.accept(new LinkedHashMap<>(chosen));
            MinecraftClient.getInstance().setScreen(parent);
        }).dimensions(cx - 102, y, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Alle löschen"), b -> {
            chosen.clear();
            clearAndInit();
        }).dimensions(cx + 2, y, 100, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2;
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Enchantments für " + item.getName().getString()), cx, 12, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Klick: Stufe rauf. Shift + Klick: runter. Unverträgliche (z. B. Schärfe/Bann) ersetzen sich."),
                cx, 26, 0xAAAAAA);
        if (list.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal("Für dieses Item gibt es keine Enchantments."), cx, 60, 0xFFAAAA);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(parent);
    }
}
