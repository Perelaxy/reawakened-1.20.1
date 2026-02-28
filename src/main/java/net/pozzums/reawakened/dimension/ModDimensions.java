package net.pozzums.reawakened.dimension;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.pozzums.reawakened.Reawakened;

public class ModDimensions {
    public static final RegistryKey<World> BLOOD_PLANE =
        RegistryKey.of(RegistryKeys.WORLD,
            new Identifier(Reawakened.MOD_ID, "blood_plane"));
}
