package net.pozzums.reawakened.mixin;

import net.minecraft.server.network.ServerPlayerEntity;
import net.pozzums.reawakened.PetrifiedGhostManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every tick, pins a petrified player to their death Y coordinate so they
 * cannot fall through the floor while in spectator mode.
 */
@Mixin(ServerPlayerEntity.class)
public class PlayerTickMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void reawakened$tickPetrified(CallbackInfo ci) {
        ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
        PetrifiedGhostManager.tickPlayer(self);
    }
}
