package com.example.longquiet;

import net.minecraft.server.level.ServerPlayer;

/**
 * How cold the player's BODY is, 0 (warm) .. 1 (freezing).
 *
 * v0.1 uses vanilla's frozen percentage as a stand-in so the mod runs with or without Frostiful.
 *
 * TODO(thermoo): read Frostiful's real temperature through Thermoo's API and map it onto 0..1.
 *   Thermoo ships a javadoc jar next to its NeoForge build - check the temperature accessor and its sign/range
 *   there before wiring it in, rather than guessing. This is the only place that needs to change.
 */
public final class BodyCold {
    private BodyCold() {}

    public static double get(ServerPlayer player) {
        return Math.max(0.0D, Math.min(1.0D, player.getPercentFrozen()));
    }
}
