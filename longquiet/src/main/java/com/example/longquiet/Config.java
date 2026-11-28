package com.example.longquiet;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/longquiet-common.toml - server owners edit this. */
public final class Config {
    public enum SkinMode {
        /** Watchers wear the silhouette of any online player (possibly the one they're stalking). */
        ONLINE_ANY,
        /** Prefer online players who are in another dimension or 128+ blocks away, so a careful player can verify. */
        ONLINE_ELSEWHERE
    }

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    // ---- Dread (client effects) ----
    public static final ModConfigSpec.DoubleValue BODY_FLOOR = B
            .comment("Dread multiplier when the body is fully warm (0 = warm gear fully cancels dread, 1 = gear does nothing).",
                    "Frostiful armor and fires help you survive, but the place still feels wrong - default 0.4.")
            .defineInRange("bodyFloor", 0.4D, 0.0D, 1.0D);
    public static final ModConfigSpec.DoubleValue DREAD_RISE_SECONDS = B
            .comment("Seconds for dread to climb from 0 to 1 under full exposure.")
            .defineInRange("dreadRiseSeconds", 240.0D, 10.0D, 3600.0D);
    public static final ModConfigSpec.DoubleValue DREAD_DECAY_SECONDS = B
            .comment("Seconds for dread to fall from 1 to 0 once safe.")
            .defineInRange("dreadDecaySeconds", 90.0D, 10.0D, 3600.0D);

    // ---- Attention (drives Watchers; ignores gear) ----
    public static final ModConfigSpec.DoubleValue ATTENTION_RISE_SECONDS = B
            .comment("Seconds of full exposure for attention to reach 1.")
            .defineInRange("attentionRiseSeconds", 600.0D, 30.0D, 7200.0D);
    public static final ModConfigSpec.DoubleValue ATTENTION_DECAY_SECONDS = B
            .comment("Seconds for attention to fall from 1 to 0 while sheltered or away from the cold.")
            .defineInRange("attentionDecaySeconds", 900.0D, 30.0D, 7200.0D);

    // ---- Watchers ----
    public static final ModConfigSpec.BooleanValue WATCHERS_ENABLED = B
            .define("watchersEnabled", true);
    public static final ModConfigSpec.DoubleValue SPAWN_ATTENTION = B
            .comment("Attention needed before a Watcher can appear. Pairs and trios appear at higher attention.")
            .defineInRange("spawnAttention", 0.5D, 0.05D, 1.0D);
    public static final ModConfigSpec.IntValue ATTEMPT_SECONDS = B
            .comment("Average seconds between spawn attempts per player. Rarity is the point.")
            .defineInRange("attemptSeconds", 90, 10, 3600);
    public static final ModConfigSpec.DoubleValue SPAWN_CHANCE = B
            .comment("Chance that an attempt succeeds.")
            .defineInRange("spawnChance", 0.35D, 0.0D, 1.0D);
    public static final ModConfigSpec.IntValue MAX_GROUP_SIZE = B
            .defineInRange("maxGroupSize", 3, 1, 3);
    public static final ModConfigSpec.BooleanValue REQUIRE_ISOLATION = B
            .comment("Only target players with no other player nearby (pushes groups to split up, then regret it).")
            .define("requireIsolation", true);
    public static final ModConfigSpec.IntValue ISOLATION_RADIUS = B
            .defineInRange("isolationRadius", 64, 8, 256);
    public static final ModConfigSpec.EnumValue<SkinMode> SKIN_MODE = B
            .defineEnum("skinMode", SkinMode.ONLINE_ANY);
    public static final ModConfigSpec.DoubleValue WATCH_CONE_DEGREES = B
            .comment("Half-angle of the 'being looked at' cone. Watchers freeze while any group member is inside it with line of sight.")
            .defineInRange("watchConeDegrees", 55.0D, 10.0D, 90.0D);
    public static final ModConfigSpec.IntValue LIFETIME_SECONDS = B
            .comment("A Watcher quietly disappears (when unobserved) after this long.")
            .defineInRange("lifetimeSeconds", 900, 60, 7200);
    public static final ModConfigSpec.IntValue SPAWN_MIN_DISTANCE = B
            .defineInRange("spawnMinDistance", 48, 24, 128);
    public static final ModConfigSpec.IntValue SPAWN_MAX_DISTANCE = B
            .defineInRange("spawnMaxDistance", 72, 32, 160);

    public static final ModConfigSpec SPEC = B.build();

    private Config() {}
}
