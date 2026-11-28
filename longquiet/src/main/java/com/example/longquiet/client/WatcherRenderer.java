package com.example.longquiet.client;

import com.example.longquiet.LongQuiet;
import com.example.longquiet.WatcherEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders the vanilla player model with a flat near-black texture: exact player proportions, no face,
 * no nametag, no shadow. The real player's skin is only used to pick slim vs. wide arms, so a
 * silhouette in multiplayer has the same build as the friend it is imitating.
 */
public class WatcherRenderer extends LivingEntityRenderer<WatcherEntity, PlayerModel<WatcherEntity>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(LongQuiet.MODID, "textures/entity/watcher.png");

    private final PlayerModel<WatcherEntity> wide;
    private final PlayerModel<WatcherEntity> slim;

    public WatcherRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.0F);
        this.wide = this.model;
        this.slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public void render(WatcherEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        this.model = isSlim(entity) ? slim : wide;
        this.model.crouching = entity.isCrouching();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static boolean isSlim(WatcherEntity entity) {
        return entity.getSkinOwner().map(id -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection == null) return false;
            PlayerInfo info = connection.getPlayerInfo(id);
            return info != null && info.getSkin().model() == PlayerSkin.Model.SLIM;
        }).orElse(false);
    }

    @Override
    public ResourceLocation getTextureLocation(WatcherEntity entity) {
        return TEXTURE;
    }

    @Override
    protected boolean shouldShowName(WatcherEntity entity) {
        return false;
    }
}
