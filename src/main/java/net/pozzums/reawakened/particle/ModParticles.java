package net.pozzums.reawakened.particle;

import net.minecraft.particle.DefaultParticleType;
import net.minecraft.particle.ParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.pozzums.reawakened.Reawakened;

public class ModParticles {

    // FabricParticleTypes.simple() is the correct way to make a DefaultParticleType
    public static final DefaultParticleType SCYTHE_HIT =
            register("scythe_hit", net.fabricmc.fabric.api.particle.v1.FabricParticleTypes.simple());

    private static DefaultParticleType register(String name, DefaultParticleType type) {
        return Registry.register(Registries.PARTICLE_TYPE, new Identifier(Reawakened.MOD_ID, name), type);
    }

    public static void registerParticles() {
        Reawakened.LOGGER.info("Registering particles for " + Reawakened.MOD_ID);
    }
}
