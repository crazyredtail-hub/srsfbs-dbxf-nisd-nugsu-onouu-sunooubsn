package com.example.longquiet;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;

/**
 * The Long Quiet - atmospheric winter horror built around Frostiful's cold.
 *
 * Two hidden stats per player (see DreadManager):
 *   DREAD     - how wrong the world feels. Driven by the PLACE (snow biome, night, storm, being alone)
 *               and scaled by body coldness, but warm gear only lowers it to Config.BODY_FLOOR, never to zero.
 *   ATTENTION - how long something has been watching you. Driven by exposure only (gear can't hide you).
 *               Decides when Watchers show up and how many.
 */
@Mod(LongQuiet.MODID)
public class LongQuiet {
    public static final String MODID = "longquiet";
    public static final Logger LOGGER = LogUtils.getLogger();

    public LongQuiet(IEventBus modBus, ModContainer container) {
        ModAttachments.ATTACHMENTS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        modBus.addListener(this::registerPayloads);
        modBus.addListener(this::registerAttributes);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(
                DreadSyncPayload.TYPE,
                DreadSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientDreadState.setTarget(payload.dread()));
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.WATCHER.get(), WatcherEntity.createAttributes().build());
    }
}
