package hotbarsorter;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/** Das Menue: Layout waehlen, fuer jeden der 9 Slots eine Kategorie einstellen. */
public class SorterScreen extends Screen {
    private int selected = 0;
    private final List<ButtonWidget> slotButtons = new ArrayList<>();

    public SorterScreen() {
        super(Text.literal("Hotbar-Sortierer"));
    }

    private Text autoBuyLabel() {
        return Text.literal("Fehlende Teile kaufen (/shop, /ah): "
                + (SorterConfig.get().autoBuy ? "AN" : "AUS"));
    }

    private Text slotLabel(int slot) {
        SlotRule c = SorterConfig.get().getRule(selected, slot);
        return Text.literal((slot + 1) + "  " + c.label());
    }

    @Override
    protected void init() {
        slotButtons.clear();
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

        for (int i = 0; i < SorterConfig.SLOTS; i++) {
            final int slot = i;
            int col = i % 3;
            int row = i / 3;
            ButtonWidget b = ButtonWidget.builder(slotLabel(i), btn -> {
                Category next = cfg.getRule(selected, slot).category().next(MinecraftClient.getInstance().isShiftPressed());
                cfg.setCategory(selected, slot, next);
                cfg.save();
                btn.setMessage(slotLabel(slot));
            }).dimensions(cx - 176 + col * 120, 62 + row * 24, 112, 20).build();
            slotButtons.add(addDrawableChild(b));
        }

        addDrawableChild(ButtonWidget.builder(autoBuyLabel(), b -> {
            cfg.autoBuy = !cfg.autoBuy;
            cfg.save();
            b.setMessage(autoBuyLabel());
        }).dimensions(cx - 116, 166, 232, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Jetzt sortieren"), b -> {
            cfg.save();
            Sorter.start(MinecraftClient.getInstance(), selected);
        }).dimensions(cx - 116, 142, 112, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Fertig"), b -> close())
                .dimensions(cx + 4, 142, 112, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2;
        context.drawCenteredTextWithShadow(textRenderer, title, cx, 10, 0xFFFFFF);
        SorterConfig cfg = SorterConfig.get();
        for (int i = 0; i < slotButtons.size(); i++) {
            ButtonWidget b = slotButtons.get(i);
            context.drawItem(cfg.getRule(selected, i).icon(), b.getX() + 3, b.getY() + 2);
        }
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Linksklick: nächste Kategorie (Shift: zurück). Rechtsklick: Item suchen (Shift: Enchants)."),
                cx, 194, 0xAAAAAA);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Tasten ändern: Optionen > Steuerung > Hotbar-Sortierer"),
                cx, 206, 0xAAAAAA);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 1) {
            for (int i = 0; i < slotButtons.size(); i++) {
                ButtonWidget b = slotButtons.get(i);
                if (b.isMouseOver(click.x(), click.y())) {
                    openSearch(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private void openSearch(int slot) {
        SorterConfig cfg = SorterConfig.get();
        final int layout = selected;
        MinecraftClient mc = MinecraftClient.getInstance();
        SlotRule current = cfg.getRule(layout, slot);
        if (current.isItem() && mc.isShiftPressed()) {
            openEnchants(slot, current.item(), current.enchants()); // Shift + Rechtsklick: nur Enchants aendern
            return;
        }
        mc.setScreen(new ItemSearchScreen(this, "Slot " + (slot + 1), item -> {
            cfg.setItem(layout, slot, item, java.util.Collections.emptyMap());
            cfg.save();
            openEnchants(slot, item, java.util.Collections.emptyMap());
        }));
    }

    private void openEnchants(int slot, net.minecraft.item.Item item, java.util.Map<String, Integer> start) {
        SorterConfig cfg = SorterConfig.get();
        final int layout = selected;
        MinecraftClient.getInstance().setScreen(new EnchantScreen(this, item, start, chosen -> {
            cfg.setItem(layout, slot, item, chosen);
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
