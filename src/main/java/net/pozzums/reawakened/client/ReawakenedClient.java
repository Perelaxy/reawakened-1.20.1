package net.pozzums.reawakened.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.util.Identifier;
import net.pozzums.reawakened.client.particle.ScytheHitParticle;
import net.pozzums.reawakened.client.sky.BloodPlaneSkyRenderer;
import net.pozzums.reawakened.entity.ModEntities;
import net.pozzums.reawakened.fluid.ModFluids;
import net.pozzums.reawakened.particle.ModParticles;

public class ReawakenedClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ParticleFactoryRegistry.getInstance().register(
                ModParticles.SCYTHE_HIT,
                ScytheHitParticle.Factory::new
        );

        // Custom renderer: player-model geometry + victim's skin texture
        EntityRendererRegistry.register(ModEntities.SOUL_CLONE, SoulCloneRenderer::new);

        // Frozen stone-tinted player statue
        EntityRendererRegistry.register(ModEntities.PETRIFIED_PLAYER, PetrifiedPlayerRenderer::new);

        // Pitch-black sky for the Blood Plane
        BloodPlaneSkyRenderer.register();

        // Blood fluid — register sprites and deep red tint
        final int BLOOD_COLOR = 0x8B0000;
        FluidRenderHandlerRegistry.INSTANCE.register(
            ModFluids.STILL_BLOOD, ModFluids.FLOWING_BLOOD,
            new SimpleFluidRenderHandler(
                new Identifier("minecraft", "block/water_still"),
                new Identifier("minecraft", "block/water_flow"),
                BLOOD_COLOR
            )
        );
    }
}
