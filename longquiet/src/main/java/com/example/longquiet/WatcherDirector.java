package com.example.longquiet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The "director": rare, spaced-out beats. Most attempts deliberately do nothing.
 * Gated by ATTENTION (exposure-driven, gear-independent), never by body temperature.
 */
@EventBusSubscriber(modid = LongQuiet.MODID)
public final class WatcherDirector {
    private static final Map<UUID, Long> NEXT_ATTEMPT = new HashMap<>();

    private WatcherDirector() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!Config.WATCHERS_ENABLED.get()) return;
        MinecraftServer server = event.getServer();
        long now = server.getTickCount();
        if (now % 20 != 5) return;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            if (now < NEXT_ATTEMPT.getOrDefault(player.getUUID(), 0L)) continue;

            int base = Config.ATTEMPT_SECONDS.get() * 20;
            NEXT_ATTEMPT.put(player.getUUID(), now + base + player.getRandom().nextInt(Math.max(1, base / 2)));
            attempt(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NEXT_ATTEMPT.remove(event.getEntity().getUUID());
    }

    private static void attempt(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD) return;

        double attention = player.getData(ModAttachments.ATTENTION);
        double start = Config.SPAWN_ATTENTION.get();
        if (attention < start) return;
        if (player.getRandom().nextDouble() > Config.SPAWN_CHANCE.get()) return;

        // One group at a time per player.
        if (!level.getEntitiesOfClass(WatcherEntity.class, player.getBoundingBox().inflate(160.0D)).isEmpty()) return;

        if (Config.REQUIRE_ISOLATION.get()) {
            double r = Config.ISOLATION_RADIUS.get();
            boolean crowded = !level.getPlayers(o -> o != player && !o.isSpectator()
                    && o.distanceToSqr(player) < r * r).isEmpty();
            if (crowded) return;
        }

        int size = 1;
        if (attention >= start + (1.0D - start) * 0.5D) size = 2;
        if (attention >= start + (1.0D - start) * 0.9D) size = 3;
        size = Math.min(size, Config.MAX_GROUP_SIZE.get());

        spawnGroup(player, size, true);
    }

    /** Also used by /longquiet spawn (with requireSnow = false for testing anywhere). */
    public static int spawnGroup(ServerPlayer target, int size, boolean requireSnow) {
        ServerLevel level = target.serverLevel();
        RandomSource rng = target.getRandom();

        BlockPos origin = findSpawnOrigin(level, target, requireSnow, rng);
        if (origin == null) return 0;

        UUID group = UUID.randomUUID();
        List<UUID> owners = pickSkinOwners(target, rng);
        int spawned = 0;

        for (int i = 0; i < size; i++) {
            BlockPos pos = i == 0 ? origin
                    : surface(level, origin.getX() + rng.nextInt(9) - 4, origin.getZ() + rng.nextInt(9) - 4);

            WatcherEntity watcher = ModEntities.WATCHER.get().create(level);
            if (watcher == null) continue;
            watcher.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, rng.nextFloat() * 360.0F, 0.0F);
            watcher.setGroupId(group);
            watcher.setTargetPlayer(target.getUUID());
            if (!owners.isEmpty()) watcher.setSkinOwner(owners.get(i % owners.size()));
            if (level.addFreshEntity(watcher)) spawned++;
        }
        return spawned;
    }

    private static BlockPos surface(ServerLevel level, int x, int z) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    private static BlockPos findSpawnOrigin(ServerLevel level, ServerPlayer target, boolean requireSnow, RandomSource rng) {
        int min = Config.SPAWN_MIN_DISTANCE.get();
        int max = Math.max(min + 1, Config.SPAWN_MAX_DISTANCE.get());

        Vec3 look = target.getViewVector(1.0F);
        Vec3 flatLook = new Vec3(look.x, 0.0D, look.z);
        flatLook = flatLook.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flatLook.normalize();

        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = rng.nextDouble() * Math.PI * 2.0D;
            double dist = min + rng.nextDouble() * (max - min);
            int x = Mth.floor(target.getX() + Math.cos(angle) * dist);
            int z = Mth.floor(target.getZ() + Math.sin(angle) * dist);

            if (!level.hasChunkAt(new BlockPos(x, 64, z))) continue;
            BlockPos pos = surface(level, x, z);

            if (requireSnow && !level.getBiome(pos).value().coldEnoughToSnow(pos)) continue;
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) continue;
            if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) continue;

            // Never pop in front of the player.
            Vec3 to = new Vec3(x + 0.5D - target.getX(), 0.0D, z + 0.5D - target.getZ()).normalize();
            if (flatLook.dot(to) > 0.5D) continue;

            return pos;
        }
        return null;
    }

    private static List<UUID> pickSkinOwners(ServerPlayer target, RandomSource rng) {
        MinecraftServer server = target.getServer();
        if (server == null) return List.of();

        List<ServerPlayer> pool = new ArrayList<>(server.getPlayerList().getPlayers());
        if (Config.SKIN_MODE.get() == Config.SkinMode.ONLINE_ELSEWHERE) {
            List<ServerPlayer> elsewhere = new ArrayList<>();
            for (ServerPlayer p : pool) {
                if (p != target && (p.level() != target.level() || p.distanceToSqr(target) > 128.0D * 128.0D)) {
                    elsewhere.add(p);
                }
            }
            if (!elsewhere.isEmpty()) pool = elsewhere;
        }

        Collections.shuffle(pool, new Random(rng.nextLong()));
        List<UUID> ids = new ArrayList<>();
        for (ServerPlayer p : pool) ids.add(p.getUUID());
        return ids;
    }
}
