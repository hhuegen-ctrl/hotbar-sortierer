package hotbarsorter;

import org.lwjgl.glfw.GLFW;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;

public final class CoreMain {
    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(Identifier.of("hotbarsorter", "main"));

    public static KeyBinding openKey;
    public static final KeyBinding[] LAYOUT_KEYS = new KeyBinding[SorterConfig.LAYOUTS];

    public static void init() {
        SorterConfig.get();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hotbarsorter.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY));
        for (int i = 0; i < SorterConfig.LAYOUTS; i++) {
            LAYOUT_KEYS[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.hotbarsorter.layout" + (i + 1), InputUtil.Type.KEYSYM,
                    GLFW.GLFW_KEY_UNKNOWN, CATEGORY));
        }

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) {
                if (!Buyer.isActive()) { // waehrend eines Einkaufs bricht K nur ab
                    mc.setScreen(new SorterScreen());
                }
            }
            for (int i = 0; i < SorterConfig.LAYOUTS; i++) {
                while (LAYOUT_KEYS[i].wasPressed()) {
                    Sorter.start(mc, i);
                }
            }
            Sorter.tick(mc);
            Buyer.tick(mc);
        });
    }
}
