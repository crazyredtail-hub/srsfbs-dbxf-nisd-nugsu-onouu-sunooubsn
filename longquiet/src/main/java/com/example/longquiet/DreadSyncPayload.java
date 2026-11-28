package com.example.longquiet;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server -> client: the player's current dread (0..1). Attention stays server-side. */
public record DreadSyncPayload(float dread) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DreadSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(LongQuiet.MODID, "dread_sync"));

    public static final StreamCodec<ByteBuf, DreadSyncPayload> STREAM_CODEC =
            ByteBufCodecs.FLOAT.map(DreadSyncPayload::new, DreadSyncPayload::dread);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
