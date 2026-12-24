package com.tridevmc.movingworld.common.config;

import com.google.common.collect.Lists;
import com.tridevmc.compound.config.ConfigType;
import com.tridevmc.compound.config.ConfigValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.config.ModConfig;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@ConfigType(ModConfig.Type.SYNCED)
public class MovingWorldConfig {

    @ConfigValue(comment = "Use iterative algorithm. [Recommended]")
    public boolean iterativeAlgorithm = true;

    @ConfigValue(comment = "Assemble Diagonal Blocks. NOTE: Can be overridden by mods!")
    public boolean diagonalAssembly = false;

    @ConfigValue(comment = "Aggressive disassembly. Forces blocks out of the world when removing them normally fails. WARNING: This can bypass world protection mods!")
    public boolean aggressiveDisassembly = false;

    @ConfigValue(comment = "Switch this property to select the block restriction list to use. 'true' for the 'blockWhitelist' whitelist, 'false' for the 'blockBlacklist' blacklist.")
    public boolean useWhitelist = false;

    @ConfigValue(comment = "Switch this property to select the tile entity restriction list to use. 'true' for the 'tileWhitelist' whitelist, 'false' for the 'tileBlacklist' blacklist.")
    public boolean useTileWhitelist = false;

    @ConfigValue(comment = "A list of blocks that will not be added to a Moving World.")
    public List<Block> blockBlacklist = Lists.newArrayList(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.SHORT_GRASS, Blocks.SAND, Blocks.GRAVEL,
            Blocks.CLAY, Blocks.ICE, Blocks.WATER, Blocks.LAVA, Blocks.SNOW,
            Blocks.LILY_PAD, Blocks.NETHERRACK, Blocks.SOUL_SAND, Blocks.TALL_GRASS);

    @ConfigValue(comment = "A list of blocks that are allowed on a Moving World.")
    public List<Block> blockWhitelist = Lists.newArrayList(
            Blocks.ACTIVATOR_RAIL, Blocks.ANVIL, Blocks.BOOKSHELF, Blocks.BREWING_STAND,
            Blocks.BRICKS, Blocks.CACTUS, Blocks.CAKE, Blocks.COAL_BLOCK,
            Blocks.COBBLESTONE, Blocks.COBBLESTONE_WALL, Blocks.COMMAND_BLOCK, Blocks.CRAFTING_TABLE,
            Blocks.DETECTOR_RAIL, Blocks.DIAMOND_BLOCK, Blocks.DISPENSER, Blocks.DROPPER,
            Blocks.DAYLIGHT_DETECTOR, Blocks.OAK_SLAB, Blocks.SPRUCE_SLAB, Blocks.BIRCH_SLAB,
            Blocks.JUNGLE_SLAB, Blocks.ACACIA_SLAB, Blocks.DARK_OAK_SLAB, Blocks.STONE_SLAB,
            Blocks.SANDSTONE_SLAB, Blocks.PETRIFIED_OAK_SLAB, Blocks.COBBLESTONE_SLAB, Blocks.BRICK_SLAB,
            Blocks.STONE_BRICK_SLAB, Blocks.NETHER_BRICK_SLAB, Blocks.QUARTZ_SLAB, Blocks.RED_SANDSTONE_SLAB,
            Blocks.PURPUR_SLAB, Blocks.PRISMARINE_SLAB, Blocks.PRISMARINE_BRICK_SLAB, Blocks.DARK_PRISMARINE_SLAB,
            Blocks.EMERALD_BLOCK, Blocks.ENCHANTING_TABLE, Blocks.END_STONE, Blocks.ENDER_CHEST,
            Blocks.ACACIA_FENCE, Blocks.BIRCH_FENCE, Blocks.DARK_OAK_FENCE, Blocks.JUNGLE_FENCE,
            Blocks.NETHER_BRICK_FENCE, Blocks.OAK_FENCE, Blocks.SPRUCE_FENCE, Blocks.ACACIA_FENCE_GATE,
            Blocks.BIRCH_FENCE_GATE, Blocks.DARK_OAK_FENCE_GATE, Blocks.JUNGLE_FENCE_GATE, Blocks.OAK_FENCE_GATE,
            Blocks.SPRUCE_FENCE_GATE, Blocks.FLOWER_POT, Blocks.FURNACE, Blocks.FIRE,
            Blocks.GLASS, Blocks.GLASS_PANE, Blocks.GLOWSTONE, Blocks.GOLD_BLOCK,
            Blocks.POWERED_RAIL, Blocks.HAY_BLOCK, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE, Blocks.HOPPER,
            Blocks.IRON_BARS, Blocks.IRON_BLOCK, Blocks.IRON_DOOR, Blocks.JUKEBOX,
            Blocks.LADDER, Blocks.LAPIS_BLOCK, Blocks.LEVER, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE,
            Blocks.PUMPKIN, Blocks.CARVED_PUMPKIN, Blocks.REDSTONE_LAMP, Blocks.OAK_LOG,
            Blocks.SPRUCE_LOG, Blocks.BIRCH_LOG, Blocks.JUNGLE_LOG, Blocks.ACACIA_LOG,
            Blocks.DARK_OAK_LOG, Blocks.STRIPPED_OAK_LOG, Blocks.STRIPPED_SPRUCE_LOG, Blocks.STRIPPED_BIRCH_LOG,
            Blocks.STRIPPED_JUNGLE_LOG, Blocks.STRIPPED_ACACIA_LOG, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.MELON,
            Blocks.SPAWNER, Blocks.INFESTED_STONE, Blocks.INFESTED_COBBLESTONE, Blocks.INFESTED_STONE_BRICKS,
            Blocks.INFESTED_MOSSY_STONE_BRICKS, Blocks.INFESTED_CRACKED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.NETHER_BRICKS,
            Blocks.RED_NETHER_BRICKS, Blocks.NOTE_BLOCK, Blocks.OBSIDIAN, Blocks.OAK_PLANKS,
            Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.JUNGLE_PLANKS, Blocks.ACACIA_PLANKS,
            Blocks.DARK_OAK_PLANKS, Blocks.STICKY_PISTON, Blocks.PISTON, Blocks.MOVING_PISTON,
            Blocks.PISTON_HEAD, Blocks.COMPARATOR, Blocks.REPEATER, Blocks.QUARTZ_BLOCK,
            Blocks.RAIL, Blocks.REDSTONE_BLOCK, Blocks.REDSTONE_TORCH, Blocks.REDSTONE_WIRE,
            Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.SKELETON_SKULL, Blocks.SKELETON_WALL_SKULL,
            Blocks.WITHER_SKELETON_SKULL, Blocks.WITHER_SKELETON_WALL_SKULL, Blocks.SPONGE, Blocks.OAK_SIGN,
            Blocks.ACACIA_SIGN, Blocks.BIRCH_SIGN, Blocks.DARK_OAK_SIGN, Blocks.JUNGLE_SIGN,
            Blocks.SPRUCE_SIGN, Blocks.OAK_WALL_SIGN, Blocks.ACACIA_WALL_SIGN, Blocks.BIRCH_WALL_SIGN,
            Blocks.DARK_OAK_WALL_SIGN, Blocks.JUNGLE_WALL_SIGN, Blocks.SPRUCE_WALL_SIGN, Blocks.STONE_BUTTON,
            Blocks.STONE_PRESSURE_PLATE, Blocks.STONE_BRICKS, Blocks.TNT, Blocks.TORCH,
            Blocks.WALL_TORCH, Blocks.OAK_TRAPDOOR, Blocks.SPRUCE_TRAPDOOR, Blocks.BIRCH_TRAPDOOR,
            Blocks.JUNGLE_TRAPDOOR, Blocks.ACACIA_TRAPDOOR, Blocks.DARK_OAK_TRAPDOOR, Blocks.TRAPPED_CHEST,
            Blocks.TRIPWIRE, Blocks.TRIPWIRE_HOOK, Blocks.REDSTONE_WALL_TORCH, Blocks.COBWEB,
            Blocks.OAK_BUTTON, Blocks.SPRUCE_BUTTON, Blocks.BIRCH_BUTTON, Blocks.JUNGLE_BUTTON,
            Blocks.ACACIA_BUTTON, Blocks.DARK_OAK_BUTTON, Blocks.ACACIA_DOOR, Blocks.BIRCH_DOOR,
            Blocks.DARK_OAK_DOOR, Blocks.JUNGLE_DOOR, Blocks.OAK_DOOR, Blocks.SPRUCE_DOOR,
            Blocks.OAK_PRESSURE_PLATE, Blocks.SPRUCE_PRESSURE_PLATE, Blocks.BIRCH_PRESSURE_PLATE, Blocks.JUNGLE_PRESSURE_PLATE,
            Blocks.ACACIA_PRESSURE_PLATE, Blocks.DARK_OAK_PRESSURE_PLATE, Blocks.OAK_STAIRS, Blocks.COBBLESTONE_STAIRS,
            Blocks.BRICK_STAIRS, Blocks.STONE_BRICK_STAIRS, Blocks.NETHER_BRICK_STAIRS, Blocks.SANDSTONE_STAIRS,
            Blocks.SPRUCE_STAIRS, Blocks.BIRCH_STAIRS, Blocks.JUNGLE_STAIRS, Blocks.QUARTZ_STAIRS,
            Blocks.ACACIA_STAIRS, Blocks.DARK_OAK_STAIRS, Blocks.PRISMARINE_STAIRS, Blocks.PRISMARINE_BRICK_STAIRS,
            Blocks.DARK_PRISMARINE_STAIRS, Blocks.RED_SANDSTONE_STAIRS, Blocks.PURPUR_STAIRS);

    @ConfigValue(comment = "A list of blocks that may be overwritten when disassembling a Moving World.")
    public List<Block> overwritableBlocks = Lists.newArrayList(Blocks.TALL_GRASS, Blocks.LILY_PAD, Blocks.SNOW);

    @ConfigValue(comment = "A list of tile entities that will not be added to a Moving World.")
    public BlockEntityType<?>[] tileBlacklist = new BlockEntityType<?>[0];

    @ConfigValue(comment = "A list of tiles that are allowed on a Moving World.")
    public BlockEntityType<?>[] tileWhitelist = new BlockEntityType<?>[0];

    @ConfigValue(comment = "A list of tiles that are allowed to tick while they're part of a MobileChunk.")
    public BlockEntityType<?>[] updatableTiles = {BlockEntityTypes.FURNACE, BlockEntityTypes.HOPPER, BlockEntityTypes.BANNER, BlockEntityTypes.ENCHANTING_TABLE, BlockEntityTypes.DAYLIGHT_DETECTOR};

    @ConfigValue(comment = "A list of pairs of a block with a density value. Entries in this list override the 'materialDensities' list.")
    public List<BlockDensityData> blockDensities = Lists.newArrayList();

    @ConfigValue(comment = "A list of pairs of a material with a density value. The first value is the name of a block. All objects with the same sound type will get this density value, unless overridden.")
    public List<BlockDensityData> materialDensities = Lists.newArrayList(new BlockDensityData(Blocks.WOOL.white(), 0.1F));

    public MovingWorldConfig() {
        blockWhitelist.addAll(Blocks.BED.asList());
        blockWhitelist.addAll(Blocks.CARPET.asList());
        blockWhitelist.addAll(Blocks.GLAZED_TERRACOTTA.asList());
        blockWhitelist.addAll(Blocks.STAINED_GLASS.asList());
        blockWhitelist.addAll(Blocks.STAINED_GLASS_PANE.asList());
        blockWhitelist.addAll(Blocks.WOOL.asList());
    }

    public void addBlacklistedBlock(Block block) {
        this.blockBlacklist.add(block);
    }

    public void addWhitelistedBlock(Block block) {
        this.blockWhitelist.add(block);
    }

    public boolean canOverwriteState(BlockState state) {
        return this.overwritableBlocks.contains(state.getBlock());
    }

    public boolean isStateAllowed(BlockState state) {
        if (this.useWhitelist) {
            return this.blockWhitelist.contains(state.getBlock());
        } else {
            return !this.blockBlacklist.contains(state.getBlock());
        }
    }

    public boolean isTileAllowed(BlockEntity tile) {
        if (Objects.isNull(tile))
            return true;
        if (this.useTileWhitelist) {
            return Arrays.asList(this.tileWhitelist).contains(tile.getType());
        } else {
            return !Arrays.asList(this.tileBlacklist).contains(tile.getType());
        }
    }

    public boolean isTileUpdatable(BlockEntity tile) {
        return Arrays.asList(this.updatableTiles).contains(tile.getType());
    }
}
