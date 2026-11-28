package com.example.longquiet.client;

import com.example.longquiet.ClientDreadState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** Creeping dark vignette: tunnel vision that closes in as dread rises. */
public final class DreadHud {
    private DreadHud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        float dread = ClientDreadState.display();
        if (dread < 0.12F) return;

        float strength = Mth.clamp((dread - 0.12F) / 0.88F, 0.0F, 1.0F);
        int w = g.guiWidth();
        int h = g.guiHeight();
        int steps = 28;
        int thick = Math.max(2, (int) (Math.min(w, h) * 0.30F / steps));

        for (int i = 0; i < steps; i++) {
            float t = 1.0F - i / (float) steps;
            int alpha = (int) (strength * 0.75F * 255.0F * t * t);
            if (alpha <= 0) continue;
            int color = (alpha << 24) | 0x050810;
            int o = i * thick;
            g.fill(o, o, w - o, o + thick, color);                          // top
            g.fill(o, h - o - thick, w - o, h - o, color);                  // bottom
            g.fill(o, o + thick, o + thick, h - o - thick, color);          // left
            g.fill(w - o - thick, o + thick, w - o, h - o - thick, color);  // right
        }
    }
}
