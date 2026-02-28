package net.pozzums.reawakened.mixin;

import net.minecraft.block.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.World;
import net.pozzums.reawakened.PetrifiedGhostManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows petrified ghost players (who are in SPECTATOR mode) to open and
 * close doors and trapdoors.
 *
 * ServerPlayerInteractionManager.interactBlock() returns ActionResult.PASS
 * immediately for spectators before the block ever gets a chance to handle
 * the interaction.  We intercept at HEAD: if the player is petrified and the
 * targeted block is a door/trapdoor, we run the block interaction ourselves
 * and cancel the rest of the method.
 */
@Mixin(ServerPlayerInteractionManager.class)
public class PetrifiedInteractMixin {

    @Shadow @Final protected ServerPlayerEntity player;

    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void reawakened$allowDoors(
            ServerPlayerEntity player,
            World world,
            net.minecraft.item.ItemStack stack,
            Hand hand,
            BlockHitResult hitResult,
            CallbackInfoReturnable<ActionResult> cir) {

        if (!PetrifiedGhostManager.isPetrified(player)) return;

        BlockState state = world.getBlockState(hitResult.getBlockPos());
        Block block = state.getBlock();

        // Whitelist: wooden doors and trapdoors only
        if (block instanceof DoorBlock || block instanceof TrapdoorBlock) {
            // Let the block handle the interaction normally
            ActionResult result = state.onUse(world, player, hand, hitResult);
            cir.setReturnValue(result);
        }
        // All other blocks: fall through — spectator mode will block them as normal
    }
}
