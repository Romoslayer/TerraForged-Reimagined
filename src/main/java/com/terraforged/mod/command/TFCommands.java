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

package com.terraforged.mod.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.terraforged.engine.util.pos.PosUtil;
import com.terraforged.engine.world.terrain.Terrain;
import com.terraforged.engine.world.terrain.TerrainType;
import com.terraforged.mod.worldgen.GeneratorPreset;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.levelgen.Heightmap;

public class TFCommands {
    /**
     * Upstream also registered {@code /tf export structures}, whose export was commented out while it still
     * reported success, and {@code /tf regen}, which deleted chunks by pulling holders out of
     * {@code ChunkMap}'s maps under a live server. Neither is registered.
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(getLocateTerrainCommand());
    }

    /** The search never goes past this many regions, so a larger radius cannot be searched (it used to hang). */
    private static final int MAX_RADIUS = 100;

    private static LiteralArgumentBuilder<CommandSourceStack> root(String name) {
        return Commands.literal(name).requires(s -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> getLocateTerrainCommand() {
        return root("locateterrain")
                .then(Arg.terrainType()
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, MAX_RADIUS))
                                .executes(c -> locate(c, true)))
                        .executes(c -> locate(c, false)));
    }

    private static int locate(CommandContext<CommandSourceStack> context, boolean withRadius) throws CommandSyntaxException {
        var generator = GeneratorPreset.getGenerator(context.getSource().getLevel());
        if (generator == null) return Command.SINGLE_SUCCESS;

        String name = StringArgumentType.getString(context, "terrain");
        var terrain = TerrainType.get(name);
        int radius = withRadius ? IntegerArgumentType.getInteger(context, "radius") : 1;

        var player = context.getSource().getPlayerOrException();
        var at = player.blockPosition();
        var state = player.level().getChunkSource().randomState();

        Component result;
        if (terrain == null) {
            result = text("Invalid terrain: " + name).withStyle(ChatFormatting.RED);
        } else {
            int seed = generator.getSeed();
            int maxRadius = Math.min(MAX_RADIUS, radius + 50);
            long pos = generator.getNoiseGenerator().find(seed, at.getX(), at.getZ(), radius, maxRadius, terrain);

            if (pos == 0L) {
                result = text("Unable to locate terrain: " + name).withStyle(ChatFormatting.RED);
            } else {
                int x = PosUtil.unpackLeft(pos);
                int z = PosUtil.unpackRight(pos);
                int y = generator.getFirstFreeHeight(x, z, Heightmap.Types.MOTION_BLOCKING, player.level(), state);

                result = createTerrainTeleportMessage(at, x, y, z, terrain);
            }
        }

        player.sendSystemMessage(result);

        return Command.SINGLE_SUCCESS;
    }

    private static Component createTerrainTeleportMessage(BlockPos pos, int x, int y, int z, Terrain terrain) {
        double distance = Math.sqrt(pos.distToCenterSqr(x, y, z));
        String commandText = String.format("/tp %s %s %s", x, y, z);
        String distanceText = String.format("%.1f", distance);
        String positionText = String.format("%s;%s;%s", x, y, z);
        return text("Found terrain: ").withStyle(ChatFormatting.GREEN)
                .append(text(terrain.getName()).withStyle(ChatFormatting.YELLOW))
                .append(text(" Distance: ").withStyle(ChatFormatting.GREEN))
                .append(text(distanceText).withStyle(ChatFormatting.YELLOW))
                .append(text(". ").withStyle(ChatFormatting.GREEN))
                .append(text("Teleport")
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.UNDERLINE)
                        .withStyle(style -> style
                                .withClickEvent(new ClickEvent.RunCommand(commandText))
                                .withHoverEvent(new HoverEvent.ShowText(
                                        text("Location: ").withStyle(ChatFormatting.GREEN)
                                                .append(text(positionText).withStyle(ChatFormatting.YELLOW))))));
    }

    private static MutableComponent text(String message) {
        return Component.literal(message);
    }
}
