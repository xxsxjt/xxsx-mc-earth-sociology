package com.xxsx.earth.sociology.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xxsx.earth.sociology.SociologyBlockEntities;
import com.xxsx.earth.sociology.SociologyBlockEntities.SociologyStationBlockEntity;
import com.xxsx.earth.sociology.SociologyItems;
import com.xxsx.earth.sociology.SociologyRecipeCatalog.StationKind;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Live 3D BlockEntityRenderer for Earth: Sociology stations:
 * - Town Charter Board: rotating gilded floating Charter Seal / Metropolis Crown
 * - Guild Counter: resting Civic Ledger / active contract
 * - Market Stall: displayed trade wares & emerald treasury emblem
 */
public final class SociologyBlockEntityRenderer
        implements BlockEntityRenderer<SociologyStationBlockEntity, SociologyBlockEntityRenderer.SocRenderState> {

    private static final int FULLBRIGHT = 0x00F000F0;
    private final ItemModelResolver itemModelResolver;

    public SociologyBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public SocRenderState createRenderState() { return new SocRenderState(); }

    @Override
    public AABB getRenderBoundingBox(SociologyStationBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(0.5D);
    }

    @Override
    public void extractRenderState(SociologyStationBlockEntity be, SocRenderState state, float partialTick, Vec3 cameraPos, @Nullable ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPos, crumblingOverlay);
        state.kind = be.kind();
        state.prosperity = be.prosperity();
        ItemStack display = switch (be.kind()) {
            case TOWN_CHARTER_BOARD -> new ItemStack(be.prosperity() >= 50 ? SociologyItems.DIPLOMATIC_TOKEN.get() : SociologyItems.CHARTER_SEAL.get());
            case GUILD_COUNTER -> !be.getItem(SociologyBlockEntities.SLOT_PRIMARY).isEmpty()
                    ? be.getItem(SociologyBlockEntities.SLOT_PRIMARY)
                    : new ItemStack(SociologyItems.CIVIC_LEDGER.get());
            case MARKET_STALL -> !be.getItem(SociologyBlockEntities.SLOT_OUT_0).isEmpty()
                    ? be.getItem(SociologyBlockEntities.SLOT_OUT_0)
                    : (!be.getItem(SociologyBlockEntities.SLOT_PRIMARY).isEmpty()
                        ? be.getItem(SociologyBlockEntities.SLOT_PRIMARY)
                        : new ItemStack(Items.EMERALD));
        };
        if (!display.isEmpty()) {
            itemModelResolver.updateForTopItem(state.displayItem, display, ItemDisplayContext.FIXED, be.getLevel(), null, (int) be.getBlockPos().asLong());
        } else {
            state.displayItem.clear();
        }
        long gt = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        state.animTime = (gt % 24000L) + partialTick;
    }

    @Override
    public void submit(SocRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraRenderState) {
        if (state.displayItem.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        float bob = Mth.sin(state.animTime * 0.10F) * 0.04F;
        if (state.kind == StationKind.TOWN_CHARTER_BOARD) {
            poseStack.translate(0.0F, 1.32F + bob, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(state.animTime * 2.4F));
            float sc = state.prosperity() >= 50 ? 0.58F : 0.46F;
            poseStack.scale(sc, sc, sc);
        } else if (state.kind == StationKind.MARKET_STALL) {
            poseStack.translate(0.0F, 0.94F + bob * 0.35F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(state.animTime * 1.5F));
            poseStack.scale(0.44F, 0.44F, 0.44F);
        } else {
            poseStack.translate(0.0F, 0.98F, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(72.0F));
            poseStack.scale(0.46F, 0.46F, 0.46F);
        }
        state.displayItem.submit(poseStack, collector, state.prosperity >= 50 ? FULLBRIGHT : state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    public static final class SocRenderState extends BlockEntityRenderState {
        public final ItemStackRenderState displayItem = new ItemStackRenderState();
        public StationKind kind = StationKind.TOWN_CHARTER_BOARD;
        public int prosperity = 0;
        public float animTime = 0.0F;
        public int prosperity() { return prosperity; }
    }
}
