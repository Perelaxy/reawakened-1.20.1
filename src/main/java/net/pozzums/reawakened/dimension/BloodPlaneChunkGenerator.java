package net.pozzums.reawakened.dimension;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.pozzums.reawakened.fluid.ModFluids;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Generates the Blood Plane dimension — a vast, deep ocean of blood.
 *
 *   Y=0          → bedrock floor
 *   Y=1 to Y=29  → blood fluid (deep ocean)
 *   Y=30         → blood surface (sea level)
 *   Y=31+        → air / void sky
 */
public class BloodPlaneChunkGenerator extends ChunkGenerator {

    public static final Codec<BloodPlaneChunkGenerator> CODEC =
        RecordCodecBuilder.create(instance -> instance
            .group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource))
            .apply(instance, BloodPlaneChunkGenerator::new));

    public static final int BEDROCK_Y  = 0;
    public static final int SEA_LEVEL  = 30;   // surface of the blood ocean

    private static final BlockState BEDROCK  = Blocks.BEDROCK.getDefaultState();
    private static final BlockState BLOOD;
    private static final BlockState AIR      = Blocks.AIR.getDefaultState();

    static {
        BLOOD = ModFluids.BLOOD_BLOCK.getDefaultState();
    }

    public BloodPlaneChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected Codec<? extends ChunkGenerator> getCodec() { return CODEC; }

    @Override
    public void buildSurface(ChunkRegion region, StructureAccessor structures,
                              NoiseConfig noiseConfig, Chunk chunk) {}

    @Override
    public CompletableFuture<Chunk> populateNoise(Executor executor, Blender blender,
                                                   NoiseConfig noiseConfig,
                                                   StructureAccessor structureAccessor,
                                                   Chunk chunk) {
        return CompletableFuture.supplyAsync(() -> {
            net.minecraft.util.math.BlockPos.Mutable mutable = new net.minecraft.util.math.BlockPos.Mutable();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    // Bedrock floor
                    chunk.setBlockState(mutable.set(x, BEDROCK_Y, z), BEDROCK, false);
                    // Blood ocean from Y=1 up to and including sea level
                    for (int y = 1; y <= SEA_LEVEL; y++) {
                        chunk.setBlockState(mutable.set(x, y, z), BLOOD, false);
                    }
                }
            }
            return chunk;
        }, executor);
    }

    @Override
    public int getSeaLevel() { return SEA_LEVEL; }

    @Override
    public int getMinimumY() { return 0; }

    @Override
    public int getHeight(int x, int z, Heightmap.Type heightmap, HeightLimitView world, NoiseConfig noiseConfig) {
        return SEA_LEVEL + 1;
    }

    @Override
    public VerticalBlockSample getColumnSample(int x, int z, HeightLimitView world, NoiseConfig noiseConfig) {
        BlockState[] states = new BlockState[world.getHeight()];
        for (int i = 0; i < states.length; i++) {
            int y = i + world.getBottomY();
            if (y == BEDROCK_Y)        states[i] = BEDROCK;
            else if (y <= SEA_LEVEL)   states[i] = BLOOD;
            else                       states[i] = AIR;
        }
        return new VerticalBlockSample(world.getBottomY(), states);
    }

    @Override
    public void getDebugHudText(List<String> text, NoiseConfig noiseConfig,
                                 net.minecraft.util.math.BlockPos pos) {}

    @Override
    public void carve(ChunkRegion chunkRegion, long seed, NoiseConfig noiseConfig,
                       BiomeAccess biomeAccess, StructureAccessor structureAccessor,
                       Chunk chunk, GenerationStep.Carver carverStep) {}

    @Override
    public void populateEntities(ChunkRegion region) {}

    @Override
    public int getWorldHeight() { return 256; }
}
