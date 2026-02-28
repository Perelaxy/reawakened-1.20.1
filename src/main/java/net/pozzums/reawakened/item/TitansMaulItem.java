package net.pozzums.reawakened.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/**
 * Titan's Maul — a slow, devastating two-handed hammer.
 *
 * Stats:
 *   Damage      : 18 (one-shots most unarmoured mobs)
 *   Attack speed: 0.5 swings/sec (vanilla base 4.0, modifier -3.5)
 *   Knockback   : applies heavy knockback + 2s slowness on hit
 *   Durability  : netherite-tier (2031 uses)
 */
public class TitansMaulItem extends SwordItem {

    // Base damage: 1 (base) + 4 (netherite material) + 13 (extra) = 18
    private static final double EXTRA_DAMAGE    = 13.0;
    // Speed: 4.0 (base) - 3.5 = 0.5 swings/sec
    private static final double ATTACK_SPEED    = -3.5;

    public TitansMaulItem(Settings settings) {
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
            // Heavy knockback built into the weapon
            builder.put(EntityAttributes.GENERIC_ATTACK_KNOCKBACK,
                    new EntityAttributeModifier(java.util.UUID.fromString("a5b6c7d8-e9f0-1234-5678-9abcdef01234"),
                            "Weapon modifier", 2.5, EntityAttributeModifier.Operation.ADDITION));
            return builder.build();
        }
        return super.getAttributeModifiers(slot);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        // Apply slowness so the target can't immediately run away after being launched
        target.addStatusEffect(new StatusEffectInstance(
                StatusEffects.SLOWNESS,
                40,  // 2 seconds
                1    // Slowness II
        ));

        // Play a satisfying heavy impact sound
        target.getWorld().playSound(
                null,
                target.getBlockPos(),
                SoundEvents.ENTITY_IRON_GOLEM_ATTACK,
                SoundCategory.PLAYERS,
                1.0f, 0.6f // low pitch = heavy feel
        );

        return super.postHit(stack, target, attacker);
    }

    @Override
    public void appendTooltip(ItemStack stack, net.minecraft.world.World world,
                               List<Text> tooltip, net.minecraft.client.item.TooltipContext context) {
        tooltip.add(Text.literal("Slow. Heavy. Final.").formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
        tooltip.add(Text.literal("Stuns on hit").formatted(Formatting.BLUE));
    }
}
