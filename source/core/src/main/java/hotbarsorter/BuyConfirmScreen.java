package hotbarsorter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Zeigt, was fehlt und was es kostet. Gekauft wird erst nach "Kaufen". */
public class BuyConfirmScreen extends Screen {
    private static final class Line {
        String text;
        int color;
    }

    private final List<Line> lines = new ArrayList<>();
    private final double total;
    private boolean decided = false;

    public BuyConfirmScreen(List<Buyer.Want> wants, double total) {
        super(Text.literal("Fehlende Teile kaufen"));
        this.total = total;
        // Gleiche Teile zu einer Zeile zusammenfassen
        Map<String, double[]> sums = new LinkedHashMap<>();   // Schluessel -> {Anzahl, gefunden, Summe}
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, String> sources = new LinkedHashMap<>();
        for (Buyer.Want w : wants) {
            String k = w.rule.key();
            double[] a = sums.computeIfAbsent(k, x -> new double[3]);
            names.putIfAbsent(k, w.rule.fullName());
            a[0]++;
            if (w.source != null) {
                a[1]++;
                a[2] += Math.max(w.price, 0);
                sources.putIfAbsent(k, w.source);
            }
        }
        for (Map.Entry<String, double[]> e : sums.entrySet()) {
            double[] a = e.getValue();
            Line l = new Line();
            String n = (a[0] > 1 ? (int) a[0] + "× " : "") + names.get(e.getKey());
            if (a[1] == 0) {
                l.text = n + " – nicht gefunden, wird ausgelassen";
                l.color = 0xFF7777;
            } else if (a[1] < a[0]) {
                l.text = (int) a[1] + " von " + (int) a[0] + "× " + names.get(e.getKey()) + " – "
                        + PriceParser.format(a[2]) + " (" + sources.get(e.getKey()) + "), Rest nicht gefunden";
                l.color = 0xFFCC77;
            } else {
                l.text = n + " – " + PriceParser.format(a[2]) + " (" + sources.get(e.getKey()) + ")";
                l.color = 0xFFFFFF;
            }
            lines.add(l);
        }
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int y = 40 + lines.size() * 12 + 40;
        addDrawableChild(ButtonWidget.builder(Text.literal("Kaufen für " + PriceParser.format(total)), b -> {
            decided = true;
            MinecraftClient.getInstance().setScreen(null);
            Buyer.confirmed();
        }).dimensions(cx - 122, y, 120, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Abbrechen"), b -> close())
                .dimensions(cx + 2, y, 120, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2;
        context.drawCenteredTextWithShadow(textRenderer, title, cx, 12, 0xFFFFFF);
        int y = 32;
        for (Line l : lines) {
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(l.text), cx, y, l.color);
            y += 12;
        }
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Summe: " + PriceParser.format(total)), cx, y + 8, 0xFFDD55);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Auktionshaus inkl. 2 % Steuer geschätzt. Shop-Preise sind ungefähr."),
                cx, y + 20, 0xAAAAAA);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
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
        if (!decided) {
            decided = true;
            Buyer.cancel(true);
        }
        MinecraftClient.getInstance().setScreen(null);
    }
}
