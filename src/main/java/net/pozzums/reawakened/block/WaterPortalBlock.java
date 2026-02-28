package net.pozzums.reawakened.block;

import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.pozzums.reawakened.dimension.BloodPlaneTeleporter;

/**
 * A one-time-use portal that sits on the water surface like a lily pad.
 *
 * - Placed one block ABOVE the water surface (where the player actually walks)
 * - Has a tiny 1px collision box so onEntityCollision fires when walked into
 * - When a player walks into it: teleports them to the Blood Plane, removes itself
 * - Auto-removes after LIFETIME_TICKS (~15s) if unused
 */
public class WaterPortalBlock extends Block {

    private static final int LIFETIME_TICKS = 20 * 15;

    // Tiny 1px collision box — just enough to trigger onEntityCollision
    // without actually blocking the player's movement noticeably
    private static final VoxelShape SHAPE =
        Block.createCuboidShape(0, 0, 0, 16, 1, 16);

    public WaterPortalBlock(Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        // Small but non-empty so onEntityCollision fires when a player steps into it
        return SHAPE;
    }

    // ── Particles ────────────────────────────────────────────────────────────

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos,
                                   net.minecraft.util.math.random.Random random) {
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.05;
        double cz = pos.getZ() + 0.5;
        for (int i = 0; i < 4; i++) {
            double ox = (random.nextDouble() - 0.5) * 0.8;
            double oz = (random.nextDouble() - 0.5) * 0.8;
            world.addParticle(ParticleTypes.PORTAL,         cx + ox, cy, cz + oz, 0, 0.05, 0);
            world.addParticle(ParticleTypes.DRIPPING_WATER, cx + ox, cy + 0.05, cz + oz, 0, 0, 0);
        }
    }

    // ── Lifetime scheduled tick ──────────────────────────────────────────────

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos,
                              BlockState oldState, boolean notify) {
        if (!world.isClient) {
            world.scheduleBlockTick(pos, this, LIFETIME_TICKS);
        }
    }

    @Override
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos,
                               net.minecraft.util.math.random.Random random) {
        world.removeBlock(pos, false);
        spawnDissipateParticles(world, pos);
    }

    // ── Teleport on collision ────────────────────────────────────────────────
    // onEntityCollision fires whenever an entity's bounding box overlaps
    // the block's collision shape — reliable even for thin shapes.

    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (world.isClient) return;
        if (!(entity instanceof ServerPlayerEntity player)) return;
        if (!(world instanceof ServerWorld serverWorld)) return;

        // Remove portal first — one use only
        world.removeBlock(pos, false);
        spawnDissipateParticles(serverWorld, pos);

        serverWorld.playSound(null, pos,
            SoundEvents.BLOCK_END_PORTAL_FRAME_FILL,
            SoundCategory.BLOCKS, 1.0f, 1.4f);

        player.sendMessage(Text.literal("§4The blood calls you in..."), true);

        BloodPlaneTeleporter.sendToBloodPlane(player);
    }

    private static void spawnDissipateParticles(ServerWorld world, BlockPos pos) {
        world.spawnParticles(ParticleTypes.SPLASH,
            pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5,
            20, 0.4, 0.1, 0.4, 0.2);
    }
}
