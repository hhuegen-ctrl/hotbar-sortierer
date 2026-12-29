package hotbarsorter;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Eine Regel fuer einen Hotbar-Slot: entweder eine Kategorie oder ein bestimmtes Item
 * (optional mit Mindest-Enchantments). Text-Format: "item:minecraft:netherite_sword#minecraft:sharpness=5,...".
 */
public final class SlotRule {
    public static final String ITEM_PREFIX = "item:";

    private final Category category;
    private final Item item; // nur gesetzt, wenn die Regel ein bestimmtes Item ist
    private final Map<String, Integer> enchants;
    private ItemStack iconStack;

    private SlotRule(Category category, Item item, Map<String, Integer> enchants) {
        this.category = category;
        this.item = item;
        this.enchants = enchants;
    }

    public static SlotRule parse(String text) {
        if (text != null && text.startsWith(ITEM_PREFIX)) {
            String body = text.substring(ITEM_PREFIX.length());
            String enchText = "";
            int hash = body.indexOf('#');
            if (hash >= 0) {
                enchText = body.substring(hash + 1);
                body = body.substring(0, hash);
            }
            Identifier id = Identifier.tryParse(body);
            if (id != null && Registries.ITEM.containsId(id)) {
                Item it = Registries.ITEM.get(id);
                if (it != Items.AIR) {
                    return new SlotRule(Category.NONE, it, parseEnchants(enchText));
                }
            }
            return new SlotRule(Category.NONE, null, Collections.emptyMap());
        }
        return new SlotRule(Category.fromName(text), null, Collections.emptyMap());
    }

    private static Map<String, Integer> parseEnchants(String text) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (String part : text.split(",")) {
            int eq = part.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            try {
                int lvl = Integer.parseInt(part.substring(eq + 1).trim());
                if (lvl > 0) {
                    map.put(part.substring(0, eq).trim(), lvl);
                }
            } catch (NumberFormatException e) {
                // kaputter Eintrag: ignorieren
            }
        }
        return map;
    }

    public static String toText(Item item, Map<String, Integer> enchants) {
        StringBuilder sb = new StringBuilder(ITEM_PREFIX).append(Registries.ITEM.getId(item));
        boolean first = true;
        for (Map.Entry<String, Integer> e : enchants.entrySet()) {
            if (e.getValue() <= 0) {
                continue;
            }
            sb.append(first ? '#' : ',').append(e.getKey()).append('=').append(e.getValue());
            first = false;
        }
        return sb.toString();
    }

    /** Enchantments eines Stacks als "minecraft:mending" -> Stufe. */
    public static Map<String, Integer> levelsOf(ItemStack stack) {
        Map<String, Integer> map = new LinkedHashMap<>();
        ItemEnchantmentsComponent comp = stack.getEnchantments();
        for (Object2IntMap.Entry<net.minecraft.registry.entry.RegistryEntry<net.minecraft.enchantment.Enchantment>> e
                : comp.getEnchantmentEntries()) {
            e.getKey().getKey().ifPresent(k -> map.put(k.getValue().toString(), e.getIntValue()));
        }
        return map;
    }

    /** Eindeutiger Schluessel der Regel (Item + Enchants). */
    public String key() {
        return item == null ? category.name() : toText(item, enchants);
    }

    public boolean isItem() {
        return item != null;
    }

    public Item item() {
        return item;
    }

    public Map<String, Integer> enchants() {
        return enchants;
    }

    public Category category() {
        return category;
    }

    public boolean isNone() {
        return item == null && category == Category.NONE;
    }

    public boolean matches(ItemStack stack) {
        if (item != null) {
            if (stack.isEmpty() || !stack.isOf(item)) {
                return false;
            }
            if (enchants.isEmpty()) {
                return true;
            }
            Map<String, Integer> have = levelsOf(stack);
            for (Map.Entry<String, Integer> e : enchants.entrySet()) {
                Integer lvl = have.get(e.getKey());
                if (lvl == null || lvl < e.getValue()) {
                    return false;
                }
            }
            return true;
        }
        return category.matches(stack);
    }

    /** Suchtext fuers Auktionshaus, englisch, z. B. "netherite sword sharpness 5 mending". */
    public String searchQuery() {
        StringBuilder sb = new StringBuilder(Registries.ITEM.getId(item).getPath().replace('_', ' '));
        for (Map.Entry<String, Integer> e : enchants.entrySet()) {
            String name = e.getKey();
            int colon = name.indexOf(':');
            sb.append(' ').append(name.substring(colon + 1).replace('_', ' '));
            if (e.getValue() > 1) {
                sb.append(' ').append(e.getValue());
            }
        }
        return sb.toString();
    }

    public String label() {
        if (item != null) {
            String n = item.getName().getString();
            if (!enchants.isEmpty()) {
                n = (n.length() > 9 ? n.substring(0, 8) + "…" : n) + " +" + enchants.size();
            } else if (n.length() > 13) {
                n = n.substring(0, 12) + "…";
            }
            return n;
        }
        return category.label;
    }

    /** Voller Name fuer Listen, z. B. "Netherit-Helm (Mending, ...)". */
    public String fullName() {
        if (item == null) {
            return category.label;
        }
        String n = item.getName().getString();
        if (enchants.isEmpty()) {
            return n;
        }
        StringBuilder sb = new StringBuilder(n).append(" (");
        boolean first = true;
        for (Map.Entry<String, Integer> e : enchants.entrySet()) {
            if (!first) {
                sb.append(", ");
            }
            String key = e.getKey();
            sb.append(key.substring(key.indexOf(':') + 1).replace('_', ' ')).append(' ').append(e.getValue());
            first = false;
        }
        return sb.append(')').toString();
    }

    public ItemStack icon() {
        if (item != null) {
            if (iconStack == null) {
                iconStack = new ItemStack(item);
            }
            return iconStack;
        }
        return category.iconStack();
    }
}
