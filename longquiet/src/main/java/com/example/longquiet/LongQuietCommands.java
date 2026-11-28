package com.example.longquiet;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Debug commands (op only):
 *   /longquiet dread <0..1>       set your dread (it will drift back toward the real value)
 *   /longquiet attention <0..1>   set your attention
 *   /longquiet spawn [1-3]        spawn a Watcher group near you, anywhere (ignores biome)
 */
@EventBusSubscriber(modid = LongQuiet.MODID)
public final class LongQuietCommands {
    private LongQuietCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("longquiet")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("dread")
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.0D, 1.0D))
                                .executes(ctx -> setDread(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "value")))))
                .then(Commands.literal("attention")
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.0D, 1.0D))
                                .executes(ctx -> setAttention(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "value")))))
                .then(Commands.literal("spawn")
                        .executes(ctx -> spawn(ctx.getSource(), 1))
                        .then(Commands.argument("size", IntegerArgumentType.integer(1, 3))
                                .executes(ctx -> spawn(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "size"))))));
    }

    private static int setDread(CommandSourceStack src, double value) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        player.setData(ModAttachments.DREAD, value);
        DreadManager.sync(player, value);
        src.sendSuccess(() -> Component.literal("Dread set to " + value), false);
        return 1;
    }

    private static int setAttention(CommandSourceStack src, double value) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        player.setData(ModAttachments.ATTENTION, value);
        src.sendSuccess(() -> Component.literal("Attention set to " + value), false);
        return 1;
    }

    private static int spawn(CommandSourceStack src, int size) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        int spawned = WatcherDirector.spawnGroup(player, size, false);
        src.sendSuccess(() -> Component.literal(spawned > 0
                ? "Spawned " + spawned + " watcher(s)."
                : "Couldn't find a spot - try again."), false);
        return spawned;
    }
}
