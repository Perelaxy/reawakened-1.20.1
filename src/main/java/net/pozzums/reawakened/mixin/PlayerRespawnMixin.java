package net.pozzums.reawakened.mixin;

import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.pozzums.reawakened.PetrifiedGhostManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blocks the respawn packet for petrified players.
 * When the client clicks "Respawn", it sends ClientCommandC2SPacket with mode PERFORM_RESPAWN.
 * ServerPlayNetworkHandler.onClientCommand() handles this — we cancel it if the player
 * is currently petrified.
 * [v2 - targets ServerPlayNetworkHandler, not ServerPlayerEntity]
 */
@Mixin(ServerPlayNetworkHandler.class)
public class PlayerRespawnMixin {

    @Shadow public ServerPlayerEntity player;

    @Inject(method = "onClientCommand", at = @At("HEAD"), cancellable = true)
    private void reawakened$blockRespawn(ClientCommandC2SPacket packet, CallbackInfo ci) {
        if (packet.getMode().name().equals("PERFORM_RESPAWN")
                && PetrifiedGhostManager.isPetrified(player)) {
            ci.cancel();
        }
    }
}
