package hotbarsorter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

/** Suchleiste: ein beliebiges Item suchen und fuer einen Slot auswaehlen. */
public class ItemSearchScreen extends Screen {
    private static final int ROWS = 8;
    private static final int ROW_H = 20;
    private static final int LIST_W = 220;

    private static final class Entry {
        final Item item;
        final String name;
        final String lower;
        final String id;
        final ItemStack stack;

        Entry(Item item) {
            this.item = item;
            this.name = item.getName().getString();
            this.lower = name.toLowerCase(Locale.ROOT);
            this.id = Registries.ITEM.getId(item).getPath();
            this.stack = new ItemStack(item);
        }
    }

    private static List<Entry> all;

    private final Screen parent;
    private final Consumer<Item> onPick;
    private final String slotInfo;
    private TextFieldWidget field;
    private List<Entry> results = new ArrayList<>();
    private int offset = 0;

    public ItemSearchScreen(Screen parent, String slotInfo, Consumer<Item> onPick) {
        super(Text.literal("Item suchen"));
        this.parent = parent;
        this.slotInfo = slotInfo;
        this.onPick = onPick;
    }

    private static List<Entry> allEntries() {
        if (all == null) {
            List<Entry> list = new ArrayList<>();
            Registries.ITEM.stream().filter(i -> i != Items.AIR).forEach(i -> list.add(new Entry(i)));
            list.sort((a, b) -> a.lower.compareTo(b.lower));
            all = list;
        }
        return all;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        field = new TextFieldWidget(textRenderer, cx - LIST_W / 2, 34, LIST_W, 20, Text.literal("Suche"));
        field.setMaxLength(50);
        field.setPlaceholder(Text.literal("Item suchen, z. B. Axt, Totem, Perle ..."));
        field.setChangedListener(s -> refresh());
        addDrawableChild(field);
        setInitialFocus(field);
        refresh();
    }

    private void refresh() {
        String q = field == null ? "" : field.getText().trim().toLowerCase(Locale.ROOT);
        List<Entry> starts = new ArrayList<>();
        List<Entry> contains = new ArrayList<>();
        for (Entry e : allEntries()) {
            if (q.isEmpty() || e.lower.startsWith(q)) {
                starts.add(e);
            } else if (e.lower.contains(q) || e.id.contains(q.replace(' ', '_'))) {
                contains.add(e);
            }
        }
        starts.addAll(contains);
        results = starts;
        offset = 0;
    }

    private int rowAt(double mx, double my) {
        int left = width / 2 - LIST_W / 2;
        int top = 60;
        if (mx < left || mx >= left + LIST_W || my < top || my >= top + ROWS * ROW_H) {
            return -1;
        }
        int row = (int) ((my - top) / ROW_H);
        int index = offset + row;
        return index < results.size() ? index : -1;
    }

    private void pick(Entry e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        onPick.accept(e.item);
        if (mc.currentScreen == this) {
            mc.setScreen(parent);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2;
        int left = cx - LIST_W / 2;
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Item für " + slotInfo), cx, 14, 0xFFFFFF);

        int hover = rowAt(mouseX, mouseY);
        for (int r = 0; r < ROWS; r++) {
            int index = offset + r;
            if (index >= results.size()) {
                break;
            }
            Entry e = results.get(index);
            int y = 60 + r * ROW_H;
            context.fill(left, y, left + LIST_W, y + ROW_H - 1, index == hover ? 0xAA5577FF : 0x88000000);
            context.drawItem(e.stack, left + 2, y + 1);
            context.drawTextWithShadow(textRenderer, Text.literal(e.name), left + 24, y + 6, 0xFFFFFF);
        }
        String info = results.isEmpty() ? "Nichts gefunden"
                : results.size() + " Treffer – Mausrad: blättern, Klick oder Enter: wählen";
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(info), cx, 60 + ROWS * ROW_H + 6, 0xAAAAAA);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Esc: zurück ohne Änderung"),
                cx, 60 + ROWS * ROW_H + 18, 0xAAAAAA);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            int index = rowAt(click.x(), click.y());
            if (index >= 0) {
                pick(results.get(index));
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int max = Math.max(0, results.size() - ROWS);
        offset = Math.max(0, Math.min(max, offset - (int) Math.signum(verticalAmount) * 2));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if ((key == 257 || key == 335) && !results.isEmpty()) { // Enter
            pick(results.get(0));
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
        MinecraftClient.getInstance().setScreen(parent);
    }
}
