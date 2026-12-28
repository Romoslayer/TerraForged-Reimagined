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

package com.terraforged.mod.hooks;

import com.terraforged.mod.TerraForged;
import com.terraforged.mod.worldgen.datapack.DataPackExporter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * The dedicated server's own settings, in {@code config/terraforged/dedicated_server.properties}.
 *
 * <p>There is one: whether a new world whose {@code level-type} is vanilla's default is created as a
 * TerraForged world. It exists because {@code server.properties} cannot express the choice. Vanilla
 * writes {@code level-type=minecraft:normal} into that file itself, so the value reads the same whether
 * the owner chose vanilla terrain or never opened the file.
 */
final class ServerConfig {
    static final Path FILE = DataPackExporter.CONFIG_DIR.resolve("dedicated_server.properties");
    static final String TERRAFORGED_BY_DEFAULT = "terraforged-by-default";

    private ServerConfig() {
    }

    /** Writes the file with an explanation and the default value, if it does not exist yet. */
    static void writeIfMissing() {
        if (Files.exists(FILE)) {
            return;
        }

        var lines = List.of(
                "# TerraForged: dedicated server settings.",
                "#",
                "# true:  a new world is created with TerraForged when level-type in server.properties is",
                "#        minecraft:normal, which is what Minecraft writes there by itself.",
                "# false: minecraft:normal means vanilla terrain. TerraForged is then used only for",
                "#        level-type=terraforged\\:normal.",
                "#",
                "# Any other level-type (flat, amplified, another mod's) is always left alone. This is read",
                "# only when a world is created: existing worlds never change.",
                TERRAFORGED_BY_DEFAULT + "=true");
        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, lines);
        } catch (IOException e) {
            TerraForged.LOG.warn("Could not write {}", FILE, e);
        }
    }

    /** Whether vanilla's default level-type creates a TerraForged world. True unless switched off. */
    static boolean terraForgedByDefault() {
        if (!Files.exists(FILE)) {
            return true;
        }

        var properties = new Properties();
        try (var reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            TerraForged.LOG.warn("Could not read {}; using {}=true", FILE, TERRAFORGED_BY_DEFAULT, e);
            return true;
        }

        var value = properties.getProperty(TERRAFORGED_BY_DEFAULT, "true").trim();
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> {
                TerraForged.LOG.warn("{} in {} must be true or false, not \"{}\"; using true",
                        TERRAFORGED_BY_DEFAULT, FILE, value);
                yield true;
            }
        };
    }
}
