package net.pozzums.reawakened.entity;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.structure.Structure;
import net.pozzums.reawakened.item.ModItems;

public class VindicatorScytheSpawn {

    private static final RegistryKey<Structure> WOODLAND_MANSION =
            RegistryKey.of(RegistryKeys.STRUCTURE, new Identifier("minecraft", "woodland_mansion"));

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity,world) -> {
            if (!(entity instanceof VindicatorEntity vindicator)) return;

            // Skip if this vindicator already has our scythe (handles world reloads)
            if (vindicator.getMainHandStack().isOf(ModItems.REAPING_SCYTHE)) return;

            // Must be inside a woodland mansion structure
            StructureStart start = world.getStructureAccessor()
                    .getStructureContaining(vindicator.getBlockPos(), WOODLAND_MANSION);
            if (start == null || !start.hasChildren()) return;

            // Equip scythe — drop chance > 1.0 guarantees drop regardless of Looting
            vindicator.equipStack(EquipmentSlot.MAINHAND, new ItemStack(ModItems.REAPING_SCYTHE));
            vindicator.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0f);
        });
    }
}
