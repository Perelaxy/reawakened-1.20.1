package net.pozzums.reawakened.block;

import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.pozzums.reawakened.Reawakened;

public class ModBlocks {

    public static final WaterPortalBlock WATER_PORTAL = register(
            "water_portal",
            new WaterPortalBlock(
                FabricBlockSettings.create()
                    .mapColor(MapColor.CYAN)
                    .noCollision()
                    .nonOpaque()
                    .luminance(8)           // faint glow
                    .sounds(BlockSoundGroup.GLASS)
                    .dropsNothing()
                    .strength(-1.0f)        // unbreakable by normal means
            )
    );

    private static <T extends Block> T register(String name, T block) {
        Registry.register(Registries.BLOCK, new Identifier(Reawakened.MOD_ID, name), block);
        // Also register a BlockItem so it can be given via /give if needed
        Registry.register(Registries.ITEM, new Identifier(Reawakened.MOD_ID, name),
                new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static void register() {
        Reawakened.LOGGER.info("Registering blocks for " + Reawakened.MOD_ID);
    }
}
