package net.pozzums.reawakened.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.pozzums.reawakened.Reawakened;

public class ModEntities {

    public static final EntityType<PetrifiedPlayerEntity> PETRIFIED_PLAYER = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(Reawakened.MOD_ID, "petrified_player"),
            FabricEntityTypeBuilder.<PetrifiedPlayerEntity>create(SpawnGroup.MISC, PetrifiedPlayerEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.95f))
                    .build()
    );

    public static final EntityType<SoulCloneEntity> SOUL_CLONE = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(Reawakened.MOD_ID, "soul_clone"),
            FabricEntityTypeBuilder.<SoulCloneEntity>create(SpawnGroup.MONSTER, SoulCloneEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.95f))
                    .build()
    );

    public static void register() {
        Reawakened.LOGGER.info("Registering entities for " + Reawakened.MOD_ID);
    }
}
