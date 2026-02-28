package net.pozzums.reawakened.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RevivalScrollItem extends Item {

    public static final int MAX_USES = 3;
    public static final String USES_KEY = "revival_uses_remaining";

    public RevivalScrollItem(Settings settings) {
        super(settings);
    }

    /**
     * Returns a new stack with uses_remaining set to MAX_USES.
     * Called when the item is crafted at the fletching table.
     */
    public static ItemStack createFresh() {
        ItemStack stack = new ItemStack(ModItems.REVIVAL_SCROLL);
        stack.getOrCreateNbt().putInt(USES_KEY, MAX_USES);
        return stack;
    }

    /**
     * Gets how many uses are left on this scroll, defaulting to MAX_USES
     * if the tag is missing (e.g. creative-spawned items).
     */
    public static int getUsesRemaining(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains(USES_KEY)) return MAX_USES;
        return nbt.getInt(USES_KEY);
    }

    /**
     * Decrements the uses counter. Callers should check getUsesRemaining > 0 first.
     * Returns the new remaining count.
     */
    public static int consumeUse(ItemStack stack) {
        int remaining = getUsesRemaining(stack) - 1;
        stack.getOrCreateNbt().putInt(USES_KEY, Math.max(0, remaining));
        return remaining;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        int remaining = getUsesRemaining(stack);
        tooltip.add(Text.literal("Uses remaining: " + remaining + "/" + MAX_USES)
                .formatted(remaining > 0 ? Formatting.AQUA : Formatting.DARK_RED));
        tooltip.add(Text.literal("Bound to the soul of the fallen.")
                .formatted(Formatting.DARK_PURPLE, Formatting.ITALIC));
        super.appendTooltip(stack, world, tooltip, context);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }
}
