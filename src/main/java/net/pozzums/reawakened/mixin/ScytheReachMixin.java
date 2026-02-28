package net.pozzums.reawakened.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stub mixin on PlayerEntity — kept for future use.
 * Actual reach extension is handled by ServerPlayNetworkHandlerMixin.
 */
@Mixin(PlayerEntity.class)
public abstract class ScytheReachMixin {

    @Inject(method = "attack", at = @At("HEAD"))
    private void reawakened$scytheReachHook(Entity target, CallbackInfo ci) {
        // Intentionally empty — reach is handled by ServerPlayNetworkHandlerMixin.
    }
}
