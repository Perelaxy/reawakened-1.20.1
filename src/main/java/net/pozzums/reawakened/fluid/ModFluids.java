package net.pozzums.reawakened.fluid;

import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.FluidBlock;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.pozzums.reawakened.Reawakened;

public class ModFluids {

    public static final FlowableFluid STILL_BLOOD   = register("blood",         new BloodFluid.Source());
    public static final FlowableFluid FLOWING_BLOOD = register("flowing_blood",  new BloodFluid.Flowing());

    public static final FluidBlock BLOOD_BLOCK = Registry.register(
        Registries.BLOCK,
        new Identifier(Reawakened.MOD_ID, "blood"),
        new FluidBlock(STILL_BLOOD,
            FabricBlockSettings.copy(net.minecraft.block.Blocks.WATER).dropsNothing()) {}
    );

    public static final Item BLOOD_BUCKET = Registry.register(
        Registries.ITEM,
        new Identifier(Reawakened.MOD_ID, "blood_bucket"),
        new BucketItem(STILL_BLOOD, new FabricItemSettings().maxCount(1).recipeRemainder(Items.BUCKET))
    );

    private static <T extends FlowableFluid> T register(String name, T fluid) {
        return Registry.register(Registries.FLUID, new Identifier(Reawakened.MOD_ID, name), fluid);
    }

    public static void register() {
        Reawakened.LOGGER.info("Registering fluids for " + Reawakened.MOD_ID);
    }
}
