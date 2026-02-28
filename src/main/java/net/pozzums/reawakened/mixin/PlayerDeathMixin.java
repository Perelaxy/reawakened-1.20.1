package net.pozzums.reawakened.mixin;

import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;
import net.pozzums.reawakened.PetrifiedGhostManager;
import net.pozzums.reawakened.item.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts the killing blow on a ServerPlayerEntity.
 *
 * When the killing weapon is Medusa's Wrath we:
 *   1. Immediately switch the player to SPECTATOR (skips vanilla death/respawn screen)
 *   2. Register them in PetrifiedGhostManager so their position is locked each tick
 *   3. Cancel vanilla onDeath() so no death message, no item drops, no respawn screen
 *
 * The cancel is safe here because the AFTER_DEATH Fabric event (which spawns the
 * statue) fires from ServerPlayerEntity.onDeath() which we are cancelling —
 * so we fire it ourselves before cancelling.
 */
@Mixin(ServerPlayerEntity.class)
public class PlayerDeathMixin {

    @Inject(method = "onDeath", at = @At("HEAD"), cancellable = true)
    private void reawakened$onDeath(DamageSource source, CallbackInfo ci) {
        ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;

        // Only intercept if killed by Medusa's Wrath
        if (!(source.getAttacker() instanceof net.minecraft.entity.player.PlayerEntity killer)) return;
        if (!killer.getMainHandStack().isOf(ModItems.MEDUSAS_WRATH)) return;

        // Register petrification — locks Y and blocks respawn
        PetrifiedGhostManager.petrify(self);

        // Switch to spectator immediately, before vanilla death logic runs.
        // This prevents the death screen packet from ever being sent.
        self.changeGameMode(GameMode.SPECTATOR);

        // Zero velocity so they don't drift
        self.setVelocity(net.minecraft.util.math.Vec3d.ZERO);

        // Restore full health so the player entity stays "alive" in spectator
        // (a dead entity in spectator would still trigger respawn logic)
        self.setHealth(self.getMaxHealth());

        // Cancel vanilla onDeath — no death message, no drops, no respawn screen
        ci.cancel();

        // We still need the statue to spawn. The statue logic lives in
        // Reawakened.registerMedusaKill() which hooks AFTER_DEATH — but since
        // we cancelled onDeath that event won't fire. Trigger the spawn directly.
        net.pozzums.reawakened.PetrifiedStatueSpawner.spawnStatue(self, killer);
    }
}
