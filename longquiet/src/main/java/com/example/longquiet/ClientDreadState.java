package com.example.longquiet;

/** Plain static holder (no client-only imports, so it is safe to reference from common code). */
public final class ClientDreadState {
    private static float target;
    private static float display;

    private ClientDreadState() {}

    public static void setTarget(float value) { target = value; }

    /** Call once per client tick: eases the displayed value so effects fade in instead of popping. */
    public static void tick() { display += (target - display) * 0.03F; }

    public static float display() { return display; }

    public static void reset() { target = 0F; display = 0F; }
}
