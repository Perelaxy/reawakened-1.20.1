package net.pozzums.reawakened.mixin;

import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.pozzums.reawakened.item.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ServerPlayNetworkHandler.class)
public class ServerPlayNetworkHandlerMixin {

    @Shadow
    public ServerPlayerEntity player;

    /**
     * Extends entity INTERACT reach by +0.5 blocks for the Reaping Scythe.
     * Vanilla threshold: 36.0 (6 blocks²) → 42.25 (6.5 blocks²)
     */
    @ModifyConstant(
            method = "onPlayerInteractEntity",
            constant = @Constant(doubleValue = 36.0D),
            require = 0
    )
    private double reawakened$extendScytheInteractReach(double original) {
        if (player != null && player.getMainHandStack().isOf(ModItems.REAPING_SCYTHE)) {
            return 42.25D; // 6.5²
        }
        return original;
    }

    /**
     * Extends entity ATTACK reach by +0.5 blocks for the Reaping Scythe.
     * onPlayerAttackEntity checks squaredDistanceTo < 36.0 (6 blocks²).
     * We raise it to 42.25 (6.5 blocks²).
     */
    @ModifyConstant(
            method = "onPlayerAttackEntity",
            constant = @Constant(doubleValue = 36.0D),
            require = 0
    )
    private double reawakened$extendScytheAttackReach(double original) {
        if (player != null && player.getMainHandStack().isOf(ModItems.REAPING_SCYTHE)) {
            return 42.25D; // 6.5²
        }
        return original;
    }
}
