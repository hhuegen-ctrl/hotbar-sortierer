package de.pvphud;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.*;
public class PvpMod implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("PvP-Mod");
    static final KeyMapping.Category CAT = KeyMapping.Category.register(id("main"));
    public static final KeyMapping MENU = key("menu", GLFW.GLFW_KEY_J), MARK = key("mark", GLFW.GLFW_KEY_B), WP = key("waypoints", GLFW.GLFW_KEY_U), PING = key("ping", GLFW.GLFW_KEY_Z), CHEST = key("chest", GLFW.GLFW_KEY_K), SHOP = key("shop", GLFW.GLFW_KEY_O), CAM = key("cam", GLFW.GLFW_KEY_N), MAP = key("map", GLFW.GLFW_KEY_M), RULE = key("rule", GLFW.GLFW_KEY_H), WHEEL = key("wheel", GLFW.GLFW_KEY_R), REC = key("rec", GLFW.GLFW_KEY_F9), RECMARK = key("recmark", GLFW.GLFW_KEY_F10), PLAN = key("plan", GLFW.GLFW_KEY_I), SCAN = key("scan", GLFW.GLFW_KEY_G);
    static Identifier id(String s) { return Identifier.fromNamespaceAndPath("pvphud", s); }
    static KeyMapping key(String n, int k) { return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.pvphud." + n, InputConstants.Type.KEYSYM, k, CAT)); }
    static String name(KeyMapping k) { return k.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT); }
    static void chat(String s) { Minecraft mc = Minecraft.getInstance(); if (mc.player != null) mc.player.displayClientMessage(Component.literal("[PvP-Mod] ").withColor(Draw.ACCENT & 0xFFFFFF).append(Component.literal(s).withColor(0xF2F4F7)), false); }
    static void msg(String s) { Minecraft mc = Minecraft.getInstance(); if (mc.player != null) mc.player.displayClientMessage(Component.literal(s), true); }
    @Override public void onInitializeClient() {
        Clicks.init(); Style.init(); Deco.init(); net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_TRANSLUCENT.register(c -> Plan.ghosts(c.matrices())); TitleLook.init(); Arena.init(); net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.ALLOW_COMMAND.register(Limit::allow);
        HudElementRegistry.addFirst(id("rot"), (g, t) -> { Fps.frame(); Draw.tick(); PvpHud.red(g); });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("waypoints"), (g, t) -> WaypointView.hud(g));
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("pvp"), (g, t) -> { PvpHud.render(g); if (!Focus.on()) MiniMap.render(g); Warn.render(g); Ruler.render(g); Combo.render(g); PvpHud.number(g); Combat.cooldowns(g); Alerts.render(g); KillFx.render(g); Training.render(g); Fun.hud(g); Plan.render(g); Lab.render(g); if (!Focus.on()) Sounds2.render(g); });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("freunde"), (g, t) -> { if (!Focus.on()) FriendsHud.render(g); });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(mc -> { Boost.apply(Boost.level()); Friends.refresh(); Update.check(false); });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { Rec.quit(); CamWindow.close(); Friends.bye(); Media.stop(); Playtime.save(); Fun.save(); Update.stopping(); });
        HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, old -> (g, t) -> { if (Effects.active()) Effects.render(g); else old.render(g, t); });
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((p, w, h, r) -> { if (w.isClientSide() && w.getBlockState(r.getBlockPos()).is(net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR)) Fight.boom(); if (w.isClientSide()) Chests.use(w, r.getBlockPos()); return net.minecraft.world.InteractionResult.PASS; });
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((p, w, h, e, r) -> { if (w.isClientSide() && e instanceof net.minecraft.world.entity.player.Player o) Fight.hitOther(o); if (w.isClientSide() && e instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal) Fight.boom(); return net.minecraft.world.InteractionResult.PASS; });
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((p, w, h, x, r) -> { if (w.isClientSide()) Trades.use(x); return net.minecraft.world.InteractionResult.PASS; });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Finder::serverTick);
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((m, overlay) -> { if (!overlay) { Fight.said(m.getString(), false); Limit.said(m.getString()); } });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Marker.tick(mc); Arena.clientTick(mc); Arena.result(mc); Fight.tick(mc); Report.tick(mc); Gear.tick(mc); Warn.tick(mc); Perf.tick(mc); Style.cursor(mc); Deco.tick(mc); Fun.tick(mc); Rec.tick(mc); Plan.tick(mc); Film.tick(mc); Sounds2.tick(mc); Media.tick(); Playtime.tick(mc); Finder.tick(mc); Chests.tick(mc); MiniMap.tick(mc); Trades.tick(mc); Combo.tick(mc); Cape.tick(mc); Cams.tick(mc); CamWindow.tick(mc); Tones.tick(mc); Alarm.tick(mc); Extras.tick(mc); Friends.tick(mc); Share.tick(mc); Combat.tick(mc); Music.tick(mc);
            if (mc.player == null) return;
            PvpHud.warn(mc.player); Update.tick();
            while (WHEEL.consumeClick()) if (mc.screen == null && !Marker.active) mc.setScreen(new Wheel());
            while (CHEST.consumeClick()) if (mc.screen == null && mc.player != null) Chests.key(mc);
            while (MAP.consumeClick()) if (mc.screen == null) { Config c = Config.get(); c.map = !c.map; Config.save(); msg("Minimap: " + (c.map ? "AN" : "AUS")); }
            while (RULE.consumeClick()) if (mc.screen == null) Ruler.key(mc);
            while (CAM.consumeClick()) if (mc.screen == null) { if (Marker.drone && Cams.allowed()) { String x = Cams.place(mc, Marker.position(), Marker.yaw(), Marker.pitch()); msg(x == null ? "Kamera " + Cams.list().size() + " von " + Cams.MAX + " aufgestellt" : x); if (x == null) Alerts.sound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, .8f, 1.4f); } else { Marker.stop(); Cams.open(mc); } }
            while (SHOP.consumeClick()) if (mc.screen == null) mc.setScreen(new ShopScreen(null));
            while (PING.consumeClick()) if (mc.screen == null) Share.ping(mc);
            while (MENU.consumeClick()) if (mc.screen == null) { Marker.stop(); if (!Extras.open().isEmpty() || !Extras.kits.isEmpty() || Talk.open().stream().anyMatch(c -> System.currentTimeMillis() - c.at() < 60_000)) MenuScreen.open = 4; mc.setScreen(!Config.get().introSeen && Config.get().seenNews.isEmpty() ? new Intro(new MenuScreen()) : new MenuScreen()); if (!Config.get().introSeen) { Config.get().introSeen = true; Config.save(); } }
            while (MARK.consumeClick()) if (mc.screen == null) Marker.toggle();
            while (WP.consumeClick()) if (mc.screen == null) { Config c = Config.get(); c.waypoints = !c.waypoints; Config.save(); msg("Waypoints: " + (c.waypoints ? "AN" : "AUS")); }
        });
    }
}
