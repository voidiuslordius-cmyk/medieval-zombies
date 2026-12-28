package com.hollowcompanions;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

public class CompanionRenderer extends HumanoidMobRenderer<Companion, PlayerModel<Companion>> {
    public static final ModelLayerLocation HEADWEAR =
            new ModelLayerLocation(new ResourceLocation(HollowCompanions.ID, "headwear"), "main");

    public CompanionRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM_OUTER_ARMOR)),
                context.getModelManager()));
        addLayer(new Headwear(this, context.bakeLayer(HEADWEAR)));
    }

    @Override
    public void render(Companion entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        entity.hideModdedGear = true;
        try {
            super.render(entity, yaw, partialTick, pose, buffers, light);
        } finally {
            entity.hideModdedGear = false;
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Companion entity) {
        return new ResourceLocation(HollowCompanions.ID,
                "textures/entity/outfit_" + entity.outfit() + "_" + entity.color() + ".png");
    }

    /** Hair and ear shapes. All use one small grey texture which is tinted. */
    public static LayerDefinition headwear() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        add(root, "cap", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -8.6F, -4.5F, 9, 2, 9)
                .addBox(-4.5F, -6.6F, -1.5F, 1, 5, 6)
                .addBox(3.5F, -6.6F, -1.5F, 1, 5, 6)
                .addBox(-3.5F, -6.6F, 3.6F, 7, 6, 1));
        add(root, "bob", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.7F, -2.0F, -1.0F, 1, 2, 5)
                .addBox(3.7F, -2.0F, -1.0F, 1, 2, 5));
        add(root, "ponytail", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.5F, -6.0F, 4.6F, 3, 3, 2)
                .addBox(-1.0F, -4.0F, 5.6F, 2, 8, 2));
        add(root, "braid", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.5F, -1.0F, 3.6F, 3, 3, 2)
                .addBox(-1.0F, 2.0F, 3.4F, 2, 3, 2)
                .addBox(-1.5F, 5.0F, 3.2F, 3, 3, 2));
        add(root, "antennae", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.5F, -11.5F, -3.0F, 1, 3, 1)
                .addBox(1.5F, -11.5F, -3.0F, 1, 3, 1)
                .addBox(-3.0F, -13.0F, -3.5F, 2, 2, 2)
                .addBox(1.0F, -13.0F, -3.5F, 2, 2, 2));
        add(root, "pointed", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5.4F, -5.0F, -1.0F, 1, 2, 2)
                .addBox(-6.0F, -6.5F, 0.0F, 1, 2, 1)
                .addBox(4.4F, -5.0F, -1.0F, 1, 2, 2)
                .addBox(5.0F, -6.5F, 0.0F, 1, 2, 1));
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static void add(PartDefinition root, String name, CubeListBuilder cubes) {
        root.addOrReplaceChild(name, cubes, PartPose.ZERO);
    }

    private static class Headwear extends RenderLayer<Companion, PlayerModel<Companion>> {
        private static final ResourceLocation TEXTURE =
                new ResourceLocation(HollowCompanions.ID, "textures/entity/headwear.png");
        private static final float[][] HAIR_RGB = {
                {0.48F, 0.29F, 0.16F}, {0.93F, 0.72F, 0.30F}, {0.14F, 0.12F, 0.13F}, {0.82F, 0.84F, 0.88F}};
        private final ModelPart root;

        Headwear(RenderLayerParent<Companion, PlayerModel<Companion>> parent, ModelPart root) {
            super(parent);
            this.root = root;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Companion entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            if (entity.isInvisible()) return;
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            float[] c = HAIR_RGB[entity.hairColor()];
            boolean helmet = !entity.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            if (!helmet) draw("cap", pose, buffer, light, c[0], c[1], c[2]);
            String style = entity.hair() == 0 ? "bob" : entity.hair() == 1 ? "ponytail" : "braid";
            draw(style, pose, buffer, light, c[0], c[1], c[2]);
            if (!helmet && entity.ears() == 0) draw("antennae", pose, buffer, light, 0.2F, 0.15F, 0.08F);
            if (!helmet && entity.ears() == 1) draw("pointed", pose, buffer, light, 0.96F, 0.76F, 0.62F);
            pose.popPose();
        }

        private void draw(String part, PoseStack pose, VertexConsumer buffer, int light, float r, float g, float b) {
            root.getChild(part).render(pose, buffer, light, OverlayTexture.NO_OVERLAY, r, g, b, 1.0F);
        }
    }
}
