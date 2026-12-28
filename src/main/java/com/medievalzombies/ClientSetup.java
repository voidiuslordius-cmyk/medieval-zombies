package com.medievalzombies;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = MedievalZombies.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        for (RegistryObject<EntityType<MedievalZombie>> type : MedievalZombies.zombies()) {
            MedievalZombie.Variant variant = MedievalZombie.Variant.byId(type.getId().getPath());
            event.registerEntityRenderer(type.get(), context -> new Renderer(context, variant));
        }
        event.registerEntityRenderer(MedievalZombies.KNIFE_ENTITY.get(), ThrownItemRenderer::new);
    }

    private static class Renderer extends ZombieRenderer {
        private final ResourceLocation texture;
        private final float size;

        Renderer(EntityRendererProvider.Context context, MedievalZombie.Variant variant) {
            super(context);
            this.texture = new ResourceLocation(MedievalZombies.ID, "textures/entity/" + variant.id + ".png");
            this.size = variant.scale;
        }

        @Override
        public ResourceLocation getTextureLocation(Zombie zombie) {
            return texture;
        }

        @Override
        protected void scale(Zombie zombie, PoseStack pose, float partialTick) {
            pose.scale(size, size, size);
        }
    }
}
