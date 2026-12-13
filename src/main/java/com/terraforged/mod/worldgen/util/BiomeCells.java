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

package com.terraforged.mod.worldgen.util;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.PalettedContainer;

import java.util.Arrays;

/**
 * Writes biomes into a chunk one 4x4x4 cell at a time.
 *
 * <p>Up to 26.3 a chunk stored one biome per 4x4x4 cell, and TerraForged's caves and ancient-city caverns
 * wrote their biome into the cells they touched. 26.4 stores one biome per block (upscaled from the cells
 * in the biomes stage, which has already run when caves are carved), so a cell is written here as its 64
 * blocks. Reads at a cell's edge no longer get the old fuzzy zoom, but every cell that was a cave biome
 * before still is.
 */
public final class BiomeCells {
    private final Holder<Biome>[] cells;
    private ChunkAccess chunk;
    private int minCellY;
    private int cellsY;
    private boolean dirty;

    @SuppressWarnings("unchecked")
    private BiomeCells(int capacity) {
        this.cells = new Holder[capacity];
    }

    /** A batch for one chunk: {@link #set} records cells, last write wins, and {@link #flush} writes them. */
    public static BiomeCells batch(ChunkAccess chunk) {
        int cellsY = chunk.getSectionsCount() * 4;
        var cells = new BiomeCells(16 * cellsY);
        cells.chunk = chunk;
        cells.minCellY = chunk.getMinY() >> 2;
        cells.cellsY = cellsY;
        return cells;
    }

    /** Records the cell holding (localX, blockY, localZ), localX/localZ being 0-15 within the chunk. */
    public void set(int localX, int blockY, int localZ, Holder<Biome> biome) {
        int cellY = (blockY >> 2) - minCellY;
        if (cellY < 0 || cellY >= cellsY) return;
        cells[((localZ >> 2) * 4 + (localX >> 2)) * cellsY + cellY] = biome;
        dirty = true;
    }

    public void flush() {
        if (!dirty) return;
        for (int i = 0; i < cells.length; i++) {
            var biome = cells[i];
            if (biome == null) continue;
            int column = i / cellsY;
            int cellY = i % cellsY;
            fill(chunk, (column & 3) * 4, (minCellY + cellY) * 4, (column >> 2) * 4, biome);
        }
        Arrays.fill(cells, null);
        dirty = false;
    }

    /** Writes one cell now: the cell holding (localX, blockY, localZ). */
    public static void fill(ChunkAccess chunk, int localX, int blockY, int localZ, Holder<Biome> biome) {
        if (blockY < chunk.getMinY() || blockY > chunk.getMaxY()) return;
        var section = chunk.getSection(chunk.getSectionIndex(blockY));
        @SuppressWarnings("unchecked")
        var container = (PalettedContainer<Holder<Biome>>) section.getBiomes();
        int x0 = localX & ~3;
        int y0 = blockY & 15 & ~3;
        int z0 = localZ & ~3;
        container.acquire();
        try {
            container.fillUnchecked(x0, y0, z0, x0 + 3, y0 + 3, z0 + 3, biome);
        } finally {
            container.release();
        }
    }
}
