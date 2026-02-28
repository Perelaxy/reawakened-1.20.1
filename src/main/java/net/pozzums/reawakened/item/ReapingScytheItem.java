package net.pozzums.reawakened.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.pozzums.reawakened.particle.ModParticles;

public class ReapingScytheItem extends SwordItem {

    // damage formula: 1 (base) + material.getAttackDamage() (4) + extraDamage (5.5) = 10.5
    // attackSpeed -3.0f matches netherite axe
    public ReapingScytheItem(Settings settings) {
        super(ToolMaterials.NETHERITE, 5, -3.0f, settings);
    }

    @Override
    public Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) {
            ImmutableMultimap.Builder<EntityAttribute, EntityAttributeModifier> builder = ImmutableMultimap.builder();
            builder.put(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                    new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID, "Weapon modifier", 9.5, EntityAttributeModifier.Operation.ADDITION));
            builder.put(EntityAttributes.GENERIC_ATTACK_SPEED,
                    new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID, "Weapon modifier", -3.0, EntityAttributeModifier.Operation.ADDITION));
            return builder.build();
        }
        return super.getAttributeModifiers(slot);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        World world = attacker.getWorld();

        // Disable the target's shield if they are a player blocking with one
        if (target instanceof PlayerEntity targetPlayer) {
            targetPlayer.disableShield(true);
        }

        if (!world.isClient && world instanceof ServerWorld serverWorld) {
            double cx = target.getX();
            double cy = target.getY() + target.getHeight() * 0.5;
            double cz = target.getZ();

            for (int i = 0; i < 12; i++) {
                double velX = (world.random.nextDouble() - 0.5) * 1.5;
                double velY = (world.random.nextDouble() - 0.5) * 1.5;
                double velZ = (world.random.nextDouble() - 0.5) * 1.5;
                serverWorld.spawnParticles(
                        ModParticles.SCYTHE_HIT,
                        cx, cy, cz,
                        1,
                        velX, velY, velZ,
                        0.1
                );
            }
        }

        return super.postHit(stack, target, attacker);
    }
}
