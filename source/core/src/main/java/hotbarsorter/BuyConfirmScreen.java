package hotbarsorter;

import java.util.List;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Zeigt, was fehlt und was es kostet. Gekauft wird erst nach "Kaufen". */
public class BuyConfirmScreen extends Screen {
    private final List<Buyer.Want> wants;
    private final double total;
    private boolean decided = false;

    public BuyConfirmScreen(List<Buyer.Want> wants, double total) {
        super(Text.literal("Fehlende Teile kaufen"));
        this.wants = wants;
        this.total = total;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int y = 40 + wants.size() * 12 + 40;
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
        for (Buyer.Want w : wants) {
            String line;
            int color;
            if (w.source == null) {
                line = w.rule.fullName() + " – nicht gefunden, wird ausgelassen";
                color = 0xFF7777;
            } else {
                line = w.rule.fullName() + " – " + PriceParser.format(w.price) + " (" + w.source + ")";
                color = 0xFFFFFF;
            }
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(line), cx, y, color);
            y += 12;
        }
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Summe: " + PriceParser.format(total)), cx, y + 8, 0xFFDD55);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Auktionshaus inkl. 2 % Steuer geschätzt. Shop-Preise sind ungefähr."),
                cx, y + 20, 0xAAAAAA);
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
