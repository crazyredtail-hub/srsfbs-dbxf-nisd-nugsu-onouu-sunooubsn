package com.example.longquiet.client;

import com.example.longquiet.ClientDreadState;
import com.example.longquiet.LongQuiet;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Phantom sounds, client-side only: nothing real exists, so there is nothing to find.
 *  - snow footsteps that approach from behind and STOP DEAD the moment you turn toward them
 *  - the occasional door closing far behind you
 * Rare on purpose: a few minutes apart at low dread, roughly a minute at maximum.
 */
@EventBusSubscriber(modid = LongQuiet.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private static final RandomSource RNG = RandomSource.create();

    private static int cooldown = 600; // quiet for the first 30 seconds
    private static int stepsLeft;
    private static int stepTimer;
    private static Vec3 stepPos = Vec3.ZERO;

    private ClientGameEvents() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            ClientDreadState.reset();
            stepsLeft = 0;
            return;
        }
        if (mc.isPaused()) return;

        ClientDreadState.tick();
        float dread = ClientDreadState.display();

        if (stepsLeft > 0) {
            tickFootsteps(mc);
            return;
        }
        if (dread < 0.3F) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (RNG.nextFloat() < (dread - 0.25F) * 0.004F) {
            startPhantom(mc);
            cooldown = 20 * 20 + RNG.nextInt(20 * 30);
        }
    }

    private static void startPhantom(Minecraft mc) {
        Player player = mc.player;
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();

        if (RNG.nextFloat() < 0.25F) {
            Vec3 pos = player.position().add(flat.scale(-(18 + RNG.nextInt(14))));
            mc.level.playLocalSound(pos.x, pos.y, pos.z, SoundEvents.WOODEN_DOOR_CLOSE,
                    SoundSource.AMBIENT, 0.5F, 0.8F, false);
            return;
        }

        Vec3 side = new Vec3(-flat.z, 0.0D, flat.x).scale((RNG.nextFloat() - 0.5D) * 3.0D);
        stepPos = player.position().add(flat.scale(-9.0D)).add(side);
        stepsLeft = 5 + RNG.nextInt(5);
        stepTimer = 0;
    }

    private static void tickFootsteps(Minecraft mc) {
        Player player = mc.player;

        // Silence is scarier than a stinger: cut off the instant the player turns toward it.
        Vec3 toStep = stepPos.subtract(player.getEyePosition()).normalize();
        if (player.getLookAngle().dot(toStep) > 0.8D) {
            stepsLeft = 0;
            return;
        }
        if (--stepTimer > 0) return;
        stepTimer = 8 + RNG.nextInt(3);

        mc.level.playLocalSound(stepPos.x, stepPos.y, stepPos.z, SoundEvents.SNOW_STEP,
                SoundSource.AMBIENT, 0.45F, 0.85F + RNG.nextFloat() * 0.15F, false);

        Vec3 toPlayer = player.position().subtract(stepPos);
        toPlayer = new Vec3(toPlayer.x, 0.0D, toPlayer.z);
        if (toPlayer.length() > 3.5D) stepPos = stepPos.add(toPlayer.normalize().scale(0.9D));
        stepsLeft--;
    }
}
