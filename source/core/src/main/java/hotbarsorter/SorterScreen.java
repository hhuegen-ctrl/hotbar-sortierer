package hotbarsorter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.text.Text;

/**
 * Das Menue als Inventar-Raster: Hotbar, Rucksack, Ruestung und Zweithand.
 * Linksklick: Hotbar = naechste Kategorie, andere Slots = leeren. Rechtsklick: Item suchen.
 */
public class SorterScreen extends Screen {
    private static final String[] ARMOR_NAMES = { "Schuhe", "Hose", "Brustplatte", "Helm" };

    private int selected = 0;
    /** Zu jedem Button der Inventar-Index (0-40). */
    private final List<ButtonWidget> slotButtons = new ArrayList<>();
    private final List<Integer> slotIndex = new ArrayList<>();

    public SorterScreen() {
        super(Text.literal("Hotbar-Sortierer"));
    }

    private Text autoBuyLabel() {
        return Text.literal("Fehlende Teile kaufen (/shop, /ah): "
                + (SorterConfig.get().autoBuy ? "AN" : "AUS"));
    }

    private static String slotName(int idx) {
        if (idx < SorterConfig.HOTBAR) {
            return "Hotbar " + (idx + 1);
        }
        if (idx < SorterConfig.MAIN_END) {
            return "Rucksack " + (idx - 8);
        }
        if (idx == SorterConfig.OFFHAND) {
            return "Zweithand";
        }
        return ARMOR_NAMES[idx - 36];
    }

    private void addSlot(int idx, int x, int y) {
        SorterConfig cfg = SorterConfig.get();
        ButtonWidget b = ButtonWidget.builder(Text.empty(), btn -> {
            if (idx < SorterConfig.HOTBAR) {
                Category next = cfg.getRule(selected, idx).category()
                        .next(MinecraftClient.getInstance().isShiftPressed());
                cfg.setCategory(selected, idx, next);
            } else {
                cfg.setCategory(selected, idx, Category.NONE);
            }
            cfg.save();
        }).dimensions(x, y, 20, 20).build();
        slotButtons.add(addDrawableChild(b));
        slotIndex.add(idx);
    }

    @Override
    protected void init() {
        slotButtons.clear();
        slotIndex.clear();
        SorterConfig cfg = SorterConfig.get();
        int cx = width / 2;

        for (int i = 0; i < SorterConfig.LAYOUTS; i++) {
            final int idx = i;
            String label = (i == selected ? "> " : "") + "Layout " + (i + 1) + (i == selected ? " <" : "");
            addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                selected = idx;
                clearAndInit();
            }).dimensions(cx - 178 + i * 72, 28, 68, 20).build());
        }

        int gx = cx - 99 + 14;     // Raster 9 x 22
        int top = 58;
        // Rucksack 3 Zeilen
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(9 + r * 9 + c, gx + c * 22, top + r * 22);
            }
        }
        // Hotbar darunter
        for (int c = 0; c < 9; c++) {
            addSlot(c, gx + c * 22, top + 3 * 22 + 6);
        }
        // Ruestung + Zweithand links: Helm oben bis Schuhe, dann Zweithand
        int ax = gx - 30;
        addSlot(39, ax, top);
        addSlot(38, ax, top + 22);
        addSlot(37, ax, top + 44);
        addSlot(36, ax, top + 66);
        addSlot(SorterConfig.OFFHAND, ax, top + 94);

        int y = top + 3 * 22 + 6 + 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("Jetzt sortieren"), b -> {
            cfg.save();
            Sorter.start(MinecraftClient.getInstance(), selected);
        }).dimensions(cx - 154, y, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Rucksack setzen"), b -> openSearch(-1)).dimensions(cx - 50, y, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Fertig"), b -> close())
                .dimensions(cx + 54, y, 100, 20).build());

        addDrawableChild(ButtonWidget.builder(autoBuyLabel(), b -> {
            cfg.autoBuy = !cfg.autoBuy;
            cfg.save();
            b.setMessage(autoBuyLabel());
        }).dimensions(cx - 154, y + 24, 308, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2;
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Hotbar-Sortierer  Version " + VersionInfo.current()), cx, 8, 0xFFFFFF);
        String pending = VersionInfo.pending();
        if (pending != null) {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal("Neue Version " + pending + " ist geladen und gilt nach einem Neustart des Spiels."),
                    cx, 18, 0x55FF55);
        }
        SorterConfig cfg = SorterConfig.get();
        int hovered = -1;
        for (int i = 0; i < slotButtons.size(); i++) {
            ButtonWidget b = slotButtons.get(i);
            int idx = slotIndex.get(i);
            SlotRule r = cfg.getRule(selected, idx);
            if (!r.isNone()) {
                context.drawItem(r.icon(), b.getX() + 2, b.getY() + 2);
            }
            if (b.isMouseOver(mouseX, mouseY)) {
                hovered = idx;
            }
        }
        int top = 58 + 3 * 22 + 6 + 28 + 24 + 28;
        String info = hovered < 0 ? " "
                : slotName(hovered) + ": " + (cfg.getRule(selected, hovered).isNone()
                        ? "leer" : cfg.getRule(selected, hovered).fullName());
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(info), cx, top, 0xFFDD55);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Rechtsklick: Item suchen (Shift: Enchants). Linksklick: Hotbar = Kategorie, sonst leeren."),
                cx, top + 14, 0xAAAAAA);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Rucksack, Rüstung, Zweithand zählen nur beim Einkauf und für Rüstung/Zweithand."),
                cx, top + 26, 0xAAAAAA);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Tasten ändern: Optionen > Steuerung > Hotbar-Sortierer"),
                cx, top + 38, 0xAAAAAA);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 1) {
            for (int i = 0; i < slotButtons.size(); i++) {
                ButtonWidget b = slotButtons.get(i);
                if (b.isMouseOver(click.x(), click.y())) {
                    openSearch(slotIndex.get(i));
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    /** slot -1 = alle Rucksack-Slots auf einmal. */
    private void openSearch(int slot) {
        SorterConfig cfg = SorterConfig.get();
        final int layout = selected;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (slot >= 0) {
            SlotRule current = cfg.getRule(layout, slot);
            if (current.isItem() && mc.isShiftPressed()) {
                openEnchants(slot, current.item(), current.enchants()); // Shift + Rechtsklick: nur Enchants
                return;
            }
        }
        String what = slot < 0 ? "alle Rucksack-Slots" : slotName(slot);
        mc.setScreen(new ItemSearchScreen(this, what, item -> {
            apply(layout, slot, item, Collections.emptyMap());
            cfg.save();
            openEnchants(slot, item, Collections.emptyMap());
        }));
    }

    private void apply(int layout, int slot, Item item, Map<String, Integer> enchants) {
        SorterConfig cfg = SorterConfig.get();
        if (slot < 0) {
            for (int i = SorterConfig.HOTBAR; i < SorterConfig.MAIN_END; i++) {
                cfg.setItem(layout, i, item, enchants);
            }
        } else {
            cfg.setItem(layout, slot, item, enchants);
        }
    }

    private void openEnchants(int slot, Item item, Map<String, Integer> start) {
        SorterConfig cfg = SorterConfig.get();
        final int layout = selected;
        MinecraftClient.getInstance().setScreen(new EnchantScreen(this, item, start, chosen -> {
            apply(layout, slot, item, chosen);
            cfg.save();
        }));
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (CoreMain.openKey.matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        SorterConfig.get().save();
        super.close();
    }
}
