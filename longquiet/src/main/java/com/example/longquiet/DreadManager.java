package com.example.longquiet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Once a second, per player:
 *   exposure  = how exposed the PLACE is (0..1)  - snow biome, open sky, night, storm, being alone; fire cuts it.
 *   target    = exposure * (bodyFloor + (1 - bodyFloor) * bodyCold)   -> dread eases toward this
 *   attention = rises with raw exposure (gear-independent), falls when sheltered
 *
 * Underground, indoors and outside cold biomes exposure is 0, so normal mining/exploring stays normal.
 */
@EventBusSubscriber(modid = LongQuiet.MODID)
public final class DreadManager {
    private DreadManager() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            update(player);
        }
    }

    private static void update(ServerPlayer player) {
        double exposure = exposure(player);

        double floor = Config.BODY_FLOOR.get();
        double target = exposure * (floor + (1.0D - floor) * BodyCold.get(player));
        double dread = player.getData(ModAttachments.DREAD);
        if (target > dread) {
            dread = Math.min(target, dread + 1.0D / Config.DREAD_RISE_SECONDS.get());
        } else {
            dread = Math.max(target, dread - 1.0D / Config.DREAD_DECAY_SECONDS.get());
        }
        player.setData(ModAttachments.DREAD, dread);

        double attention = player.getData(ModAttachments.ATTENTION);
        if (exposure >= 0.3D) {
            attention = Math.min(1.0D, attention + exposure / Config.ATTENTION_RISE_SECONDS.get());
        } else {
            attention = Math.max(0.0D, attention - 1.0D / Config.ATTENTION_DECAY_SECONDS.get());
        }
        player.setData(ModAttachments.ATTENTION, attention);

        sync(player, dread);
    }

    public static void sync(ServerPlayer player, double dread) {
        PacketDistributor.sendToPlayer(player, new DreadSyncPayload((float) dread));
    }

    static double exposure(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD) return 0.0D;

        BlockPos pos = player.blockPosition();
        if (!level.getBiome(pos).value().coldEnoughToSnow(pos)) return 0.0D;
        if (level.getBrightness(LightLayer.SKY, pos) < 8) return 0.0D; // sheltered or underground

        double e = 0.35D;
        if (level.isNight()) e += 0.25D;
        if (level.isRaining()) e += 0.25D;

        boolean alone = level.getPlayers(o -> o != player && !o.isSpectator()
                && o.distanceToSqr(player) < 48.0D * 48.0D).isEmpty();
        if (alone) e += 0.15D;

        if (nearLitCampfire(level, pos)) e *= 0.2D;
        return Math.min(1.0D, e);
    }

    private static boolean nearLitCampfire(ServerLevel level, BlockPos center) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-5, -2, -5), center.offset(5, 2, 5))) {
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) return true;
        }
        return false;
    }
}
