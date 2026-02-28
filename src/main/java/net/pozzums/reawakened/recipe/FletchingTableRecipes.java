package net.pozzums.reawakened.recipe;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.pozzums.reawakened.item.RevivalScrollItem;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.pozzums.reawakened.item.ModItems;

public class FletchingTableRecipes {

    public static void register() {
        UseBlockCallback.EVENT.register(FletchingTableRecipes::onUseBlock);
    }

    private static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();

        if (world.getBlockState(pos).getBlock() != Blocks.FLETCHING_TABLE) {
            return ActionResult.PASS;
        }

        // Only trigger on main hand to avoid double-firing
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }

        ItemStack mainHand = player.getMainHandStack();
        ItemStack offHand = player.getOffHandStack();

        // Recipe: soul essence (mainhand) + nether star (offhand) -> Revival Scroll (3 uses)
        if (mainHand.isOf(ModItems.SOUL_ESSENCE) && offHand.isOf(Items.NETHER_STAR)) {
            if (!world.isClient()) {
                mainHand.decrement(1);
                offHand.decrement(1);
                ItemStack result = RevivalScrollItem.createFresh();
                if (!player.getInventory().insertStack(result)) {
                    player.dropItem(result, false);
                }
                world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1f, 1.5f);
                player.sendMessage(Text.literal("§dThe soul essence binds to the star..."), true);
            }
            return ActionResult.SUCCESS;
        }

        // Recipe: paper (mainhand) + netherite scrap (offhand) -> Dark Resonance Scroll
        if (mainHand.isOf(Items.PAPER) && offHand.isOf(Items.NETHERITE_SCRAP)) {
            if (!world.isClient()) {
                mainHand.decrement(1);
                offHand.decrement(1);
                ItemStack result = new ItemStack(ModItems.MANSION_RESET_SCROLL);
                if (!player.getInventory().insertStack(result)) {
                    player.dropItem(result, false);
                }
                world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1f, 1f);
                player.sendMessage(Text.literal("§5The scroll absorbs the dark essence..."), true);
            }
            return ActionResult.SUCCESS;
        }

        // Recipe: wooden sword (mainhand) + stone (offhand) -> Medusa's Wrath
        if (mainHand.isOf(Items.WOODEN_SWORD) && offHand.isOf(Items.STONE)) {
            if (!world.isClient()) {
                mainHand.decrement(1);
                offHand.decrement(1);
                ItemStack result = new ItemStack(ModItems.MEDUSAS_WRATH);
                if (!player.getInventory().insertStack(result)) {
                    player.dropItem(result, false);
                }
                world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1f, 0.8f);
                player.sendMessage(Text.literal("§2The stone takes on a serpentine curse..."), true);
            }
            return ActionResult.SUCCESS;
        }

        return ActionResult.PASS;
    }
}
