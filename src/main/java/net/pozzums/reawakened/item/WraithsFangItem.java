package net.pozzums.reawakened.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.pozzums.reawakened.block.ModBlocks;

import java.util.List;

/**
 * Wraith's Fang — a cursed ritual knife.
 *
 * Stats:
 *   Damage      : 14 (base 1 + netherite 4 + extra 9)
 *   Attack speed: 0.8 swings/sec (base 4.0, modifier -3.2)
 *   On hit      : applies Poison II for 3 seconds
 *
 * Special:
 *   Right-click aimed at water → places a one-time-use portal on the water surface.
 *   The item is consumed (stack shrinks by 1) on use.
 */
public class WraithsFangItem extends SwordItem {

    private static final double EXTRA_DAMAGE = 9.0;
    private static final double ATTACK_SPEED = -3.2;

    public WraithsFangItem(Settings settings) {
        super(ToolMaterials.NETHERITE, (int) EXTRA_DAMAGE, (float) ATTACK_SPEED, settings);
    }

    @Override
    public Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) {
            ImmutableMultimap.Builder<EntityAttribute, EntityAttributeModifier> builder = ImmutableMultimap.builder();
            builder.put(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                    new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID,
                            "Weapon modifier", EXTRA_DAMAGE, EntityAttributeModifier.Operation.ADDITION));
            builder.put(EntityAttributes.GENERIC_ATTACK_SPEED,
                    new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID,
                            "Weapon modifier", ATTACK_SPEED, EntityAttributeModifier.Operation.ADDITION));
            return builder.build();
        }
        return super.getAttributeModifiers(slot);
    }

    // ── Right-click (fires when clicking air OR fluid surfaces) ─────────────
    // useOnBlock() does NOT fire when clicking water because water is a fluid,
    // not a solid block. We must override use() and raycast ourselves.

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);

        // Raycast including fluids so we can hit the water surface
        BlockHitResult hit = raycastIncludingFluids(world, player);

        if (hit.getType() == HitResult.Type.MISS) {
            return TypedActionResult.pass(stack);
        }

        BlockPos hitPos = hit.getBlockPos();

        // The hit position must be water
        boolean isWater = world.getFluidState(hitPos).getFluid() == Fluids.WATER
                       || world.getFluidState(hitPos).getFluid() == Fluids.FLOWING_WATER;

        if (!isWater) return TypedActionResult.pass(stack);

        if (world.isClient) return TypedActionResult.success(stack);

        // Place the portal ONE BLOCK ABOVE the water — that's where the player walks
        BlockPos portalPos = hitPos.up();

        // If that spot is already occupied, don't place
        if (!world.getBlockState(portalPos).isAir()) {
            player.sendMessage(Text.literal("§cNo room above the water surface."), true);
            return TypedActionResult.fail(stack);
        }

        world.setBlockState(portalPos, ModBlocks.WATER_PORTAL.getDefaultState());

        world.playSound(null, portalPos,
            SoundEvents.BLOCK_LILY_PAD_PLACE,
            SoundCategory.BLOCKS, 1.0f, 1.0f);
        world.playSound(null, portalPos,
            SoundEvents.BLOCK_END_PORTAL_SPAWN,
            SoundCategory.BLOCKS, 0.3f, 1.8f);

        player.sendMessage(Text.literal("§5A portal ripples open on the water..."), true);

        if (!player.isCreative()) {
            stack.decrement(1);
        }

        return TypedActionResult.success(stack);
    }

    /**
     * Raycast that hits fluid surfaces (like lily pad placement does).
     * Uses OUTLINE shape context and includes fluids.
     */
    private static BlockHitResult raycastIncludingFluids(World world, PlayerEntity player) {
        float pitch = player.getPitch();
        float yaw   = player.getYaw();
        double reach = 5.0;

        net.minecraft.util.math.Vec3d eyePos = player.getCameraPosVec(1.0f);
        net.minecraft.util.math.Vec3d lookVec = player.getRotationVec(1.0f);
        net.minecraft.util.math.Vec3d endPos = eyePos.add(lookVec.multiply(reach));

        return world.raycast(new RaycastContext(
            eyePos, endPos,
            RaycastContext.ShapeType.OUTLINE,
            RaycastContext.FluidHandling.SOURCE_ONLY, // hit still-water surfaces
            player
        ));
    }

    // ── Combat ───────────────────────────────────────────────────────────────

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 1));
        target.getWorld().playSound(null, target.getBlockPos(),
            SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.PLAYERS, 0.6f, 1.8f);
        return super.postHit(stack, target, attacker);
    }

    // ── Tooltip ──────────────────────────────────────────────────────────────

    @Override
    public void appendTooltip(ItemStack stack, World world,
                               List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("One careful strike is all it takes.").formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
        tooltip.add(Text.literal("Poisons on hit").formatted(Formatting.DARK_GREEN));
        tooltip.add(Text.literal("Right-click water to open a portal").formatted(Formatting.DARK_AQUA));
    }
}
