/*
 * MIT License
 *
 * Copyright (c) 2021 TerraForged
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.terraforged.mod.worldgen.biome.decorator;

import com.terraforged.mod.worldgen.Generator;
import com.terraforged.mod.worldgen.biome.surface.Surface;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.BlockColumn;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensitySamplerSet;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.material.rule.BlockRule;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.SequenceRule;

import java.util.Set;

public class SurfaceDecorator {
    /**
     * Runs vanilla's surface rules (26.3+: material rules) over the chunk.
     *
     * <p>26.4 has no "dress a filled chunk" call any more: vanilla evaluates the rules per column while it
     * fills the chunk from noise ({@code ChunkTerrainBuilder#fillColumn}). TerraForged fills the chunk itself,
     * so {@link #buildSurface} is 26.3's {@code MaterialSystem#buildSurface} walk -- top down over the blocks
     * already in the chunk -- on 26.4's public {@link MaterialRuleContext}. Biomes come from the chunk, as in
     * vanilla 26.4, which stores them per block (the fuzzy zoom 26.3 applied through {@code BiomeManager} is
     * now done once, in the biomes stage).
     *
     * @param state the level's random state; see {@code Generator#buildSurface} for why that, and not one
     *              carrying TerraForged's heights, is what reproduces 26.2's surfaces
     */
    public void decorate(ChunkAccess chunk, Generator generator, RandomState state) {
        var rule = generator.getVanillaGen().getSettings().value().materialRule().value();

        // 26.4 removed noise settings' default_block and appended it to the material rule instead, as a final
        // "stone" block rule, because vanilla now writes every solid block through the rules. TerraForged's
        // blocks are already in the chunk (stone, strata rock, structure terrain), and up to 26.3 a block no
        // rule matched was left as it was. Run with the fallback, this pass would turn all of them to stone,
        // so the fallback is dropped -- and its block is the default block, as default_block was.
        BlockState defaultBlock = Blocks.STONE.defaultBlockState();
        var top = unwrap(rule);
        if (top instanceof SequenceRule(var sequence) && sequence.size() > 1
                && unwrap(sequence.getLast()) instanceof BlockRule(var fallback)) {
            rule = new SequenceRule(sequence.subList(0, sequence.size() - 1));
            defaultBlock = fallback;
        }

        // What 26.3's surface noise chunk supplied: the level state's samplers, on a pooled buffer arena.
        var pool = state.acquireDensityBufferPool();
        var samplerContext = SamplerContext.builder().useBufferArena(pool).enableCaches().build();
        try {
            // Every biome the source can place, as before 26.3, rather than only those near this chunk.
            buildSurface(state, chunk, state.samplersWithContext(samplerContext), rule,
                    generator.getBiomeSource().possibleBiomes(), defaultBlock);
        } finally {
            samplerContext.clearCaches();
            state.releaseDensityBufferPool(pool);
        }
    }

    /** A rule as written in its own file rather than as a reference to it. */
    private static MaterialRule unwrap(MaterialRule rule) {
        while (rule instanceof MaterialRule.HolderHolder(var holder)) {
            rule = holder.value();
        }
        return rule;
    }

    private static void buildSurface(RandomState randomState, ChunkAccess chunk, DensitySamplerSet samplers,
                                     MaterialRule ruleSource, Set<Holder<Biome>> possibleBiomes,
                                     BlockState defaultBlock) {
        var system = randomState.materialSystem();
        var extensions = system.surfaceExtensions();
        var columnPos = new BlockPos.MutableBlockPos();
        var chunkPos = chunk.getPos();
        int minBlockX = chunkPos.getMinBlockX();
        int minBlockZ = chunkPos.getMinBlockZ();
        var heightAccessor = chunk.getHeightAccessorForGeneration();
        int minY = heightAccessor.getMinY();
        int maxY = heightAccessor.getMaxY();

        BlockColumn column = new BlockColumn() {
            @Override
            public BlockState getBlock(int blockY) {
                return chunk.getBlockState(columnPos.setY(blockY));
            }

            @Override
            public void setBlock(int blockY, BlockState state) {
                if (blockY >= minY && blockY <= maxY) {
                    chunk.setBlockState(columnPos.setY(blockY), state);
                    if (!state.getFluidState().isEmpty()) {
                        chunk.markPosForPostProcessing(columnPos);
                    }
                }
            }
        };

        // 26.3 narrowed the volume to the chunk's filled sections the same way.
        int maxBlockY = chunk.getSectionYFromSectionIndex(chunk.getHighestFilledSectionIndex()) * 16 + 15;
        var volume = new DensityVolume(16, Math.max(maxBlockY - minY + 1, 1), 16, minBlockX, minY, minBlockZ);
        var context = new MaterialRuleContext(system, randomState, volume, samplers, chunk, possibleBiomes);
        var rule = ruleSource.compile(context);

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int blockX = minBlockX + x;
                int blockZ = minBlockZ + z;
                int startingHeight = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) + 1;
                columnPos.setX(blockX).setZ(blockZ);
                Holder<Biome> surfaceBiome = chunk.getBiome(blockX, startingHeight, blockZ);
                if (surfaceBiome.is(Biomes.ERODED_BADLANDS)) {
                    erodedBadlands(extensions, column, chunk, blockX, blockZ, minY, maxY, defaultBlock);
                }

                int height = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) + 1;
                context.updateXZ(blockX, blockZ, gradientX(chunk, x, z), gradientZ(chunk, x, z));
                int stoneAboveDepth = 0;
                int waterHeight = Integer.MIN_VALUE;
                int nextCeilingStoneY = Integer.MAX_VALUE;
                int endY = chunk.getMinY();

                for (int y = height; y >= endY; y--) {
                    BlockState old = column.getBlock(y);
                    if (old.isAir()) {
                        stoneAboveDepth = 0;
                        waterHeight = Integer.MIN_VALUE;
                    } else if (!old.getFluidState().isEmpty()) {
                        if (waterHeight == Integer.MIN_VALUE) {
                            waterHeight = y + 1;
                        }
                    } else {
                        if (nextCeilingStoneY >= y) {
                            nextCeilingStoneY = DimensionType.WAY_BELOW_MIN_Y;

                            for (int lookaheadY = y - 1; lookaheadY >= endY - 1; lookaheadY--) {
                                if (!isStone(column.getBlock(lookaheadY))) {
                                    nextCeilingStoneY = lookaheadY + 1;
                                    break;
                                }
                            }
                        }

                        stoneAboveDepth++;
                        int stoneBelowDepth = y - nextCeilingStoneY + 1;
                        context.updateY(stoneAboveDepth, stoneBelowDepth, waterHeight, y);
                        if (y >= minY && y <= maxY) {
                            BlockState state = rule.tryApply(blockX, y, blockZ);
                            if (state != null) {
                                column.setBlock(y, state);
                            }
                        }
                    }
                }

                if (surfaceBiome.is(Biomes.FROZEN_OCEAN) || surfaceBiome.is(Biomes.DEEP_FROZEN_OCEAN)) {
                    extensions.extendFrozenOcean(context.getMinSurfaceLevel(), surfaceBiome.value(), column, blockX,
                            blockZ, startingHeight);
                }
            }
        }
    }

    /**
     * Vanilla's eroded-badlands pillars. 26.4's extension works on a {@link NoiseColumn} (vanilla runs it
     * before the column is written), so the chunk column is copied into one, extended, and any block the
     * extension turned solid is written back as the default block -- which is what 26.3 wrote directly.
     */
    private static void erodedBadlands(net.minecraft.world.level.levelgen.SurfaceExtensions extensions,
                                       BlockColumn column, ChunkAccess chunk, int blockX, int blockZ,
                                       int minY, int maxY, BlockState defaultBlock) {
        var noise = new NoiseColumn(minY, maxY - minY + 1);
        for (int y = minY; y <= maxY; y++) {
            BlockState state = column.getBlock(y);
            if (state.isAir()) continue;
            if (state.getFluidState().isEmpty()) {
                noise.setSolid(y);
            } else {
                noise.setFluid(y, state);
            }
        }

        extensions.extendErodedBadlands(noise, blockX, blockZ);

        for (int y = noise.topBlockY(); y >= minY; y--) {
            if (noise.isSolid(y) && column.getBlock(y).isAir()) {
                column.setBlock(y, defaultBlock);
            }
        }
    }

    private static boolean isStone(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty();
    }

    private static int gradientX(ChunkAccess chunk, int x, int z) {
        return chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, Math.min(x + 1, 15), z)
                - chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, Math.max(x - 1, 0), z);
    }

    private static int gradientZ(ChunkAccess chunk, int x, int z) {
        return chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, Math.min(z + 1, 15))
                - chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, Math.max(z - 1, 0));
    }

    public void decoratePost(ChunkAccess chunk, Generator generator) {
        var chunkData = generator.getChunkData(generator.getSeed(), chunk.getPos());
        // Miscellaneous > Erosion Decorator. On by default, as it always ran before it was a setting.
        if (generator.getSettings().miscellaneous.erosionDecorator) {
            Surface.apply(chunkData, chunk, generator, generator.getSettings().miscellaneous.plainStoneErosion);
        }
    }
}
