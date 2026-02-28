package net.pozzums.reawakened.client.particle;

import net.minecraft.client.particle.*;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DefaultParticleType;

public class ScytheHitParticle extends SpriteBillboardParticle {

    private final SpriteProvider spriteProvider;

    protected ScytheHitParticle(ClientWorld world, double x, double y, double z,
                                double velX, double velY, double velZ,
                                SpriteProvider spriteProvider) {
        super(world, x, y, z, velX, velY, velZ);
        this.spriteProvider = spriteProvider;
        this.setSpriteForAge(spriteProvider);

        this.red   = 0.25f;
        this.green = 0.0f;
        this.blue  = 0.35f;
        this.alpha = 0.9f;

        this.velocityX = velX * 0.2;
        this.velocityY = velY * 0.2 + 0.05;
        this.velocityZ = velZ * 0.2;

        this.scale  = 0.6f + (float)(Math.random() * 0.4);
        this.maxAge = 8 + (int)(Math.random() * 6);
        this.collidesWithWorld = false;
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteForAge(spriteProvider);
        this.alpha = Math.max(0f, this.alpha - (0.9f / this.maxAge));
        this.scale += 0.02f;
    }

    @Override
    public ParticleTextureSheet getType() {
        return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Factory implements ParticleFactory<DefaultParticleType> {

        private final SpriteProvider spriteProvider;

        public Factory(SpriteProvider spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        // Correct method name is createParticle, not create
        @Override
        public Particle createParticle(DefaultParticleType parameters, ClientWorld world,
                                       double x, double y, double z,
                                       double velX, double velY, double velZ) {
            return new ScytheHitParticle(world, x, y, z, velX, velY, velZ, spriteProvider);
        }
    }
}
