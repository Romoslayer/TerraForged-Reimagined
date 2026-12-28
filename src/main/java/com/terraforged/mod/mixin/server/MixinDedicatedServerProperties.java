/*
 * MIT License
 *
 * Copyright (c) 2026 Romoslayer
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

package com.terraforged.mod.mixin.server;

import com.terraforged.mod.hooks.ServerDatapackHook;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives a new dedicated-server world TerraForged's dimensions where vanilla's default level-type stands
 * for them, and applies the preset named in {@code config/terraforged/default_preset.txt}, the way the
 * create-world screen applies it in single-player. See {@link ServerDatapackHook#createDimensions}.
 *
 * <p>{@code createDimensions} turns {@code level-type} into the world's dimensions, and the server calls
 * it only when it creates a world, so existing worlds are never touched.
 */
@Mixin(DedicatedServerProperties.class)
public class MixinDedicatedServerProperties {
    @Inject(method = "createDimensions", at = @At("RETURN"), cancellable = true)
    private void terraforged$createDimensions(HolderLookup.Provider registries, CallbackInfoReturnable<WorldDimensions> cir) {
        cir.setReturnValue(ServerDatapackHook.createDimensions(registries, cir.getReturnValue()));
    }
}
