package com.example.longquiet;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Per-player hidden stats. Not copied on death: dying resets the dread. */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, LongQuiet.MODID);

    public static final Supplier<AttachmentType<Double>> DREAD = ATTACHMENTS.register("dread",
            () -> AttachmentType.builder(() -> 0.0D).serialize(Codec.DOUBLE).build());

    public static final Supplier<AttachmentType<Double>> ATTENTION = ATTACHMENTS.register("attention",
            () -> AttachmentType.builder(() -> 0.0D).serialize(Codec.DOUBLE).build());

    private ModAttachments() {}
}
