package rucksack;

import net.minecraft.commands.arguments.IntegerArgument;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Chat-Befehle der Mod: /home, /sethome, /delhome, /rtp. */
public final class Commands2 {
    private static boolean inited;

    private Commands2() {
    }

    public static synchronized void init() {
        if (inited) {
            return;
        }
        inited = true;
        Homes.init();
        HardcoreStart.init();
        Cage.init();
        BigEnderChest.init();
        TreeFeller.init();
        FletcherTrade.init();
        Rank.init();
        Skills.init();
        Magnet.init();
        XpBank.init();
        CommandRegistrationCallback.EVENT.register((d, access, env) -> {
            d.register(Commands.literal("home")
                    .executes(c -> {
                        Homes.openMenu(c.getSource().getPlayerOrException());
                        return 1;
                    })
                    .then(Commands.argument("nr", IntegerArgument.integer(1, Homes.COUNT)).executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        return Homes.go(p, IntegerArgument.getInteger(c, "nr") - 1) ? 1 : 0;
                    })));
            d.register(Commands.literal("homes").executes(c -> {
                Homes.openMenu(c.getSource().getPlayerOrException());
                return 1;
            }));
            d.register(Commands.literal("sethome")
                    .executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        Homes.set(p, firstFree(p));
                        return 1;
                    })
                    .then(Commands.argument("nr", IntegerArgument.integer(1, Homes.COUNT)).executes(c -> {
                        Homes.set(c.getSource().getPlayerOrException(), IntegerArgument.getInteger(c, "nr") - 1);
                        return 1;
                    })));
            d.register(Commands.literal("delhome")
                    .then(Commands.argument("nr", IntegerArgument.integer(1, Homes.COUNT)).executes(c -> {
                        Homes.delete(c.getSource().getPlayerOrException(), IntegerArgument.getInteger(c, "nr") - 1);
                        return 1;
                    })));
            d.register(Commands.literal("skills").executes(c -> {
                Skills.open(c.getSource().getPlayerOrException());
                return 1;
            }));
            d.register(Commands.literal("kaefig").executes(c -> {
                var p = c.getSource().getPlayerOrException();
                var cage = Cage.empty();
                if (!p.getInventory().add(cage)) {
                    net.minecraft.world.level.block.Block.popResource(p.level(), p.blockPosition(), cage);
                }
                p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Du hast einen Käfig bekommen. Rechtsklick auf ein Tier oder einen Dorfbewohner fängt es ein, Rechtsklick auf einen Block lässt es wieder frei."));
                return 1;
            }));
            d.register(Commands.literal("tpa")
                    .then(Commands.argument("name", net.minecraft.commands.arguments.EntityArgument.player())
                            .executes(c -> Tpa.request(c.getSource().getPlayerOrException(),
                                    net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "name")) ? 1 : 0)));
            d.register(Commands.literal("tpaccept").executes(c -> Tpa.accept(c.getSource().getPlayerOrException()) ? 1 : 0));
            d.register(Commands.literal("tpdeny").executes(c -> Tpa.deny(c.getSource().getPlayerOrException()) ? 1 : 0));
            d.register(Commands.literal("rang").executes(c -> {
                Rank.show(c.getSource().getPlayerOrException());
                return 1;
            }));
            d.register(Commands.literal("totem").executes(c -> {
                var p = c.getSource().getPlayerOrException();
                var totem = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
                if (!p.getInventory().add(totem)) {
                    net.minecraft.world.level.block.Block.popResource(p.level(), p.blockPosition(), totem);
                }
                p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Du hast einen Totem der Unsterblichkeit bekommen."));
                return 1;
            }));
            d.register(Commands.literal("raus").executes(c -> Aircraft.exitCommand(c.getSource().getPlayerOrException()) ? 1 : 0));
            d.register(Commands.literal("trash").executes(c -> {
                Trash.open(c.getSource().getPlayerOrException());
                return 1;
            }));
            d.register(Commands.literal("magnet").executes(c -> {
                Magnet.toggle(c.getSource().getPlayerOrException());
                return 1;
            }));
            d.register(Commands.literal("stats").executes(c -> {
                PlayerStats.open(c.getSource().getPlayerOrException());
                return 1;
            }));
            d.register(Commands.literal("xpbank")
                    .executes(c -> {
                        XpBank.open(c.getSource().getPlayerOrException());
                        return 1;
                    })
                    .then(Commands.literal("einzahlen")
                            .then(Commands.literal("alle").executes(c -> XpBank.deposit(c.getSource().getPlayerOrException(), -1) > 0 ? 1 : 0))
                            .then(Commands.argument("level", IntegerArgument.integer(1)).executes(c ->
                                    XpBank.deposit(c.getSource().getPlayerOrException(), IntegerArgument.getInteger(c, "level")) > 0 ? 1 : 0)))
                    .then(Commands.literal("abheben")
                            .then(Commands.literal("alle").executes(c -> XpBank.withdraw(c.getSource().getPlayerOrException(), -1) > 0 ? 1 : 0))
                            .then(Commands.argument("level", IntegerArgument.integer(1)).executes(c ->
                                    XpBank.withdraw(c.getSource().getPlayerOrException(), IntegerArgument.getInteger(c, "level")) > 0 ? 1 : 0))));
            d.register(Commands.literal("rtp")
                    .executes(c -> rtp(c.getSource(), Level.OVERWORLD))
                    .then(Commands.literal("overworld").executes(c -> rtp(c.getSource(), Level.OVERWORLD)))
                    .then(Commands.literal("nether").executes(c -> rtp(c.getSource(), Level.NETHER)))
                    .then(Commands.literal("end").executes(c -> rtp(c.getSource(), Level.END))));
        });
    }

    /** Erster freier Platz, sonst der letzte (wird dann ueberschrieben). */
    static int firstFree(ServerPlayer p) {
        for (int i = 0; i < Homes.COUNT; i++) {
            if (!Homes.get(p, i).isSet()) {
                return i;
            }
        }
        return Homes.COUNT - 1;
    }

    private static int rtp(CommandSourceStack src, net.minecraft.resources.ResourceKey<Level> dim) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        var w = src.getServer().getLevel(dim);
        if (w == null) {
            return 0;
        }
        return Rtp.teleport(p, w) ? 1 : 0;
    }
}
