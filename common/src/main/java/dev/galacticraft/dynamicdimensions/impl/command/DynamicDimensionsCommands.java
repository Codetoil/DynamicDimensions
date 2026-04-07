/*
 * Copyright (c) 2021-2025 Team Galacticraft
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

package dev.galacticraft.dynamicdimensions.impl.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.galacticraft.dynamicdimensions.api.DynamicDimensionRegistry;
import dev.galacticraft.dynamicdimensions.impl.Constants;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.CompoundTagArgument;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.biome.OverworldBiomes;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permission;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TimelineTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.attribute.*;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.timeline.Timeline;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.OptionalLong;

/**
 * Commands for creating, unloading, and deleting dynamic dimensions
 */
@ApiStatus.Internal
public final class DynamicDimensionsCommands {
    private static final SimpleCommandExceptionType CANNOT_CREATE = new SimpleCommandExceptionType(Component.translatable("command.dynamicdimensions.create.error"));
    private static final SimpleCommandExceptionType CANNOT_DELETE = new SimpleCommandExceptionType(Component.translatable("command.dynamicdimensions.delete.error"));

    /**
     * Registers debug commands
     * @param dispatcher the server command dispatcher
     * @param registryAccess registry lookup for dynamic registries
     * @param environment the command environment
     */
    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registryAccess, Commands.CommandSelection environment) {
        if (Constants.CONFIG.enableCommands()) {
            dispatcher.register(Commands.literal("dynamicdimension")
                    .requires(s -> s.permissions().hasPermission(new Permission.HasCommandLevel(Constants.CONFIG.commandPermissionLevel())))
                    .then(Commands.literal("create")
                            .then(Commands.argument("id", IdentifierArgument.id())
                                    .then(Commands.argument("chunk_generator", CompoundTagArgument.compoundTag())
                                            .then(Commands.argument("dimension_type", CompoundTagArgument.compoundTag())
                                                    .executes(ctx -> {
                                                        Identifier id = IdentifierArgument.getId(ctx, "id");
                                                        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, ctx.getSource().registryAccess());
                                                        ChunkGenerator generator = ChunkGenerator.CODEC.decode(ops, CompoundTagArgument.getCompoundTag(ctx, "chunk_generator")).getOrThrow().getFirst();
                                                        DimensionType type = DimensionType.DIRECT_CODEC.decode(ops, CompoundTagArgument.getCompoundTag(ctx, "dimension_type")).getOrThrow().getFirst();
                                                        DynamicDimensionRegistry from = DynamicDimensionRegistry.from(ctx.getSource().getServer());
                                                        if (from.anyDimensionExists(id)) {
                                                            throw CANNOT_CREATE.create();
                                                        }
                                                        if (from.createDynamicDimension(id, generator, type) == null) {
                                                            throw CANNOT_CREATE.create();
                                                        }
                                                        return 1;
                                                    })))
                                    .executes(ctx -> {
                                        Identifier id = IdentifierArgument.getId(ctx, "id");
                                        RegistryAccess access = ctx.getSource().registryAccess();
                                        ChunkGenerator generator = new FlatLevelSource(FlatLevelGeneratorSettings.getDefault(access.lookupOrThrow(Registries.BIOME), access.lookupOrThrow(Registries.STRUCTURE_SET), access.lookupOrThrow(Registries.PLACED_FEATURE)));
                                        HolderGetter<Timeline> timelines = access.lookupOrThrow(Registries.TIMELINE);
                                        HolderGetter<WorldClock> clocks = access.lookupOrThrow(Registries.WORLD_CLOCK);
                                        EnvironmentAttributeMap overworldAttributes = EnvironmentAttributeMap.builder()
                                                .set(EnvironmentAttributes.FOG_COLOR, -4138753)
                                                .set(EnvironmentAttributes.SKY_COLOR, OverworldBiomes.calculateSkyColor(0.8F))
                                                .set(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, -16119286)
                                                .set(EnvironmentAttributes.CLOUD_COLOR, ARGB.white(0.8F))
                                                .set(EnvironmentAttributes.CLOUD_HEIGHT, 192.33F)
                                                .set(EnvironmentAttributes.BACKGROUND_MUSIC, BackgroundMusic.OVERWORLD)
                                                .set(EnvironmentAttributes.BED_RULE, BedRule.CAN_SLEEP_WHEN_DARK)
                                                .set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, false)
                                                .set(EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, true)
                                                .set(EnvironmentAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS)
                                                .build();
                                        DimensionType type = new DimensionType(false, true, false, false, 1.0D, -64, 384, 384, BlockTags.INFINIBURN_OVERWORLD, 0.0F, new DimensionType.MonsterSettings(UniformInt.of(0, 7), 0), DimensionType.Skybox.OVERWORLD, CardinalLighting.Type.DEFAULT, overworldAttributes, timelines.getOrThrow(TimelineTags.IN_OVERWORLD), Optional.of(clocks.getOrThrow(WorldClocks.OVERWORLD)));
                                        DynamicDimensionRegistry registry = DynamicDimensionRegistry.from(ctx.getSource().getServer());
                                        if (registry.anyDimensionExists(id)) {
                                            throw CANNOT_CREATE.create();
                                        }
                                        if (registry.createDynamicDimension(id, generator, type) == null) {
                                            throw CANNOT_CREATE.create();
                                        }
                                        return 1;
                                    })))
                    .then(Commands.literal("load")
                            .then(Commands.argument("id", IdentifierArgument.id())
                                    .then(Commands.argument("chunk_generator", CompoundTagArgument.compoundTag())
                                            .then(Commands.argument("dimension_type", CompoundTagArgument.compoundTag())
                                                    .executes(ctx -> {
                                                        Identifier id = IdentifierArgument.getId(ctx, "id");
                                                        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, ctx.getSource().registryAccess());
                                                        ChunkGenerator generator = ChunkGenerator.CODEC.decode(ops, CompoundTagArgument.getCompoundTag(ctx, "chunk_generator")).getOrThrow().getFirst();
                                                        DimensionType type = DimensionType.DIRECT_CODEC.decode(ops, CompoundTagArgument.getCompoundTag(ctx, "dimension_type")).getOrThrow().getFirst();
                                                        DynamicDimensionRegistry from = DynamicDimensionRegistry.from(ctx.getSource().getServer());
                                                        if (from.anyDimensionExists(id)) {
                                                            throw CANNOT_CREATE.create();
                                                        }
                                                        if (from.loadDynamicDimension(id, generator, type) == null) {
                                                            throw CANNOT_CREATE.create();
                                                        }
                                                        return 1;
                                                    }))).executes(ctx -> {
                                        Identifier id = IdentifierArgument.getId(ctx, "id");
                                        RegistryAccess access = ctx.getSource().registryAccess();
                                        ChunkGenerator generator = new FlatLevelSource(FlatLevelGeneratorSettings.getDefault(access.lookupOrThrow(Registries.BIOME), access.lookupOrThrow(Registries.STRUCTURE_SET), access.lookupOrThrow(Registries.PLACED_FEATURE)));
                                        HolderGetter<Timeline> timelines = access.lookupOrThrow(Registries.TIMELINE);
                                        HolderGetter<WorldClock> clocks = access.lookupOrThrow(Registries.WORLD_CLOCK);
                                        EnvironmentAttributeMap overworldAttributes = EnvironmentAttributeMap.builder()
                                                .set(EnvironmentAttributes.FOG_COLOR, -4138753)
                                                .set(EnvironmentAttributes.SKY_COLOR, OverworldBiomes.calculateSkyColor(0.8F))
                                                .set(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, -16119286)
                                                .set(EnvironmentAttributes.CLOUD_COLOR, ARGB.white(0.8F))
                                                .set(EnvironmentAttributes.CLOUD_HEIGHT, 192.33F)
                                                .set(EnvironmentAttributes.BACKGROUND_MUSIC, BackgroundMusic.OVERWORLD)
                                                .set(EnvironmentAttributes.BED_RULE, BedRule.CAN_SLEEP_WHEN_DARK)
                                                .set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, false)
                                                .set(EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, true)
                                                .set(EnvironmentAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS)
                                                .build();
                                        DimensionType type = new DimensionType(false, true, false, false, 1.0D, -64, 384, 384, BlockTags.INFINIBURN_OVERWORLD, 0.0F, new DimensionType.MonsterSettings(UniformInt.of(0, 7), 0), DimensionType.Skybox.OVERWORLD, CardinalLighting.Type.DEFAULT, overworldAttributes, timelines.getOrThrow(TimelineTags.IN_OVERWORLD), Optional.of(clocks.getOrThrow(WorldClocks.OVERWORLD)));
                                        DynamicDimensionRegistry from = DynamicDimensionRegistry.from(ctx.getSource().getServer());
                                        if (from.anyDimensionExists(id)) {
                                            throw CANNOT_CREATE.create();
                                        }
                                        if (from.loadDynamicDimension(id, generator, type) == null) {
                                            throw CANNOT_CREATE.create();
                                        }
                                        return 1;
                                    })))
                    .then(Commands.literal("unload")
                            .then(Commands.argument("id", DimensionArgument.dimension())
                                    .executes(ctx -> {
                                        ServerLevel levelToDelete = DimensionArgument.getDimension(ctx, "id");
                                        ResourceKey<Level> key = levelToDelete.dimension();
                                        Identifier id = key.identifier();
                                        if (!DynamicDimensionRegistry.from(ctx.getSource().getServer()).canDeleteDimension(key)) {
                                            throw CANNOT_DELETE.create();
                                        }
                                        DynamicDimensionRegistry.from(ctx.getSource().getServer()).unloadDynamicDimension(id, null);
                                        return 1;
                                    })))
                    .then(Commands.literal("delete")
                            .then(Commands.argument("id", DimensionArgument.dimension())
                                    .executes(ctx -> {
                                        ServerLevel levelToDelete = DimensionArgument.getDimension(ctx, "id");
                                        ResourceKey<Level> key = levelToDelete.dimension();
                                        Identifier id = key.identifier();
                                        if (!DynamicDimensionRegistry.from(ctx.getSource().getServer()).canDeleteDimension(key)) {
                                            throw CANNOT_DELETE.create();
                                        }
                                        DynamicDimensionRegistry.from(ctx.getSource().getServer()).deleteDynamicDimension(id, null);
                                        return 1;
                                    }))));
            dispatcher.register(Commands.literal("dyndim").redirect(dispatcher.getRoot().getChild("dynamicdimension")));
        }
    }
}
