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

package com.terraforged.mod.worldgen.cave;

import com.terraforged.mod.worldgen.Generator;
import com.terraforged.mod.worldgen.asset.NoiseCave;
import com.terraforged.mod.worldgen.terrain.TerrainData;
import com.terraforged.noise.Module;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

public class CarverChunk {
    private Holder<Biome> cached;
    private int cachedX, cachedZ;

    public Module mask;
    public Module modifier;
    public TerrainData terrainData;

    /** Structure pieces that must not be undermined; see {@code StructureSpace#protectionBoxes}. */
    public java.util.List<net.minecraft.world.level.levelgen.structure.BoundingBox> protection = java.util.List.of();

    /** The cave biome cells this chunk's caves wrote, applied once all cave layers have run. */
    public com.terraforged.mod.worldgen.util.BiomeCells biomeCells;

    public CarverChunk reset() {
        cached = null;
        return this;
    }

    public Holder<Biome> getBiome(int x, int z, NoiseCave config, Generator generator) {
        int biomeX = x >> 2;
        int biomeZ = z >> 2;
        if (cached == null || biomeX != cachedX || biomeZ != cachedZ) {
            cached = generator.getBiomeSource().getUnderGroundBiome(config.getSeed(), x, z, config.getType());
            cachedX = biomeX;
            cachedZ = biomeZ;
        }
        return cached;
    }

    public float getCarvingMask(int seed, int x, int z) {
        float noise = mask.getValue(seed, x, z);
        float river = terrainData.getRiver().get(x, z);
        return 1f - noise * river;
    }
}
