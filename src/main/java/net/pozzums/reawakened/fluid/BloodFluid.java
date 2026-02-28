package net.pozzums.reawakened.fluid;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

/**
 * Base class for both source and flowing Blood fluid.
 * Blood behaves identically to water but renders deep red client-side
 * via the ColorProviderRegistry fluid color override in ReawakenedClient.
 */
public abstract class BloodFluid extends net.minecraft.fluid.WaterFluid {

    @Override
    public Fluid getFlowing() {
        return ModFluids.FLOWING_BLOOD;
    }

    @Override
    public Fluid getStill() {
        return ModFluids.STILL_BLOOD;
    }

    @Override
    public Item getBucketItem() {
        return ModFluids.BLOOD_BUCKET;
    }

    @Override
    protected boolean isInfinite(World world) {
        return true; // behaves like water
    }

    @Override
    public ParticleEffect getParticle() {
        return ParticleTypes.DRIPPING_WATER; // reuse water drip visually
    }

    @Override
    public BlockState toBlockState(FluidState state) {
        return ModFluids.BLOOD_BLOCK.getDefaultState()
            .with(FluidBlock.LEVEL, getBlockStateLevel(state));
    }

    @Override
    public boolean matchesType(Fluid fluid) {
        return fluid == ModFluids.STILL_BLOOD || fluid == ModFluids.FLOWING_BLOOD;
    }

    // ── Source ───────────────────────────────────────────────────────────────

    public static class Source extends BloodFluid {
        @Override
        public int getLevel(FluidState state) { return 8; }

        @Override
        public boolean isStill(FluidState state) { return true; }
    }

    // ── Flowing ──────────────────────────────────────────────────────────────

    public static class Flowing extends BloodFluid {
        @Override
        protected void appendProperties(StateManager.Builder<Fluid, FluidState> builder) {
            super.appendProperties(builder);
            builder.add(Properties.LEVEL_1_8);
        }

        @Override
        public int getLevel(FluidState state) {
            return state.get(Properties.LEVEL_1_8);
        }

        @Override
        public boolean isStill(FluidState state) { return false; }
    }
}
