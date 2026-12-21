package com.tridevmc.davincisvessels.common.content;

import com.tridevmc.davincisvessels.client.gui.ContainerAnchorPoint;
import com.tridevmc.davincisvessels.client.gui.ContainerEngine;
import com.tridevmc.davincisvessels.client.gui.ContainerHelm;
import com.tridevmc.davincisvessels.client.gui.ContainerVessel;
import com.tridevmc.davincisvessels.common.content.block.BlockAnchorPoint;
import com.tridevmc.davincisvessels.common.content.block.BlockBalloon;
import com.tridevmc.davincisvessels.common.content.block.BlockEngine;
import com.tridevmc.davincisvessels.common.content.block.BlockHelm;
import com.tridevmc.davincisvessels.common.content.block.BlockSeat;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.tileentity.TileAnchorPoint;
import com.tridevmc.davincisvessels.common.tileentity.TileEngine;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static com.tridevmc.davincisvessels.DavincisVesselsMod.MOD_ID;

public final class DavincisVesselsContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(MOD_ID);
    public final Supplier<EntityType<EntityVessel>> entityVessel = ENTITIES.registerEntityType("vessel",
            EntityVessel::new, MobCategory.MISC, b -> b.sized(1, 1).clientTrackingRange(12).updateInterval(2).noSummon().fireImmune());
    public final Supplier<Block> blockSeat = BLOCKS.registerBlock("seat", BlockSeat::new, p -> p.strength(1).noOcclusion());
    public final Supplier<Block> blockFloater = BLOCKS.registerSimpleBlock("floater", p -> p.strength(1));
    public final Supplier<Block> blockBuffer = BLOCKS.registerSimpleBlock("buffer", p -> p.strength(1));

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);
    public final Supplier<MenuType<ContainerHelm>> containerHelm = MENUS.register("helm",
            () -> new MenuType<>(ContainerHelm::new, FeatureFlags.VANILLA_SET));
    public final Supplier<MenuType<ContainerVessel>> containerVessel = MENUS.register("ship",
            () -> new MenuType<>(ContainerVessel::new, FeatureFlags.VANILLA_SET));
    public final Supplier<MenuType<ContainerAnchorPoint>> containerAnchorPoint = MENUS.register("anchor",
            () -> new MenuType<>(ContainerAnchorPoint::new, FeatureFlags.VANILLA_SET));
    public final Supplier<MenuType<ContainerEngine>> containerEngine = MENUS.register("engine",
            () -> new MenuType<>(ContainerEngine::new, FeatureFlags.VANILLA_SET));
    public final Supplier<BlockEngine> blockEngine = BLOCKS.registerBlock("engine", BlockEngine::new, p -> p.strength(3));
    public final Supplier<BedBlock> blockSecuredBed = BLOCKS.registerBlock("secured_bed", p -> new BedBlock(DyeColor.RED, p.noOcclusion().strength(1)));
    public final Supplier<Block> blockAnchorPoint = BLOCKS.registerBlock("anchor_point", BlockAnchorPoint::new, p -> p.strength(3));
    public final Supplier<Block> blockCrate = BLOCKS.registerSimpleBlock("crate_wood", p -> p.strength(1).noOcclusion());
    public final Supplier<Block> blockStickyBuffer = BLOCKS.registerSimpleBlock("sticky_buffer", p -> p.strength(1));
    public final Supplier<Block> blockGauge = BLOCKS.registerSimpleBlock("gauge", p -> p.strength(1));
    public final Supplier<Block> blockGaugeExtended = BLOCKS.registerSimpleBlock("gauge_ext", p -> p.strength(1));
    public final Supplier<BlockHelm> blockHelm = BLOCKS.registerBlock("helm", BlockHelm::new);

    private static final DeferredRegister<BlockEntityType<?>> TILES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public final Supplier<BlockEntityType<TileEngine>> tileEngine = TILES.register("engine",
            () -> new BlockEntityType<>(TileEngine::new, blockEngine.get()));
    public final Supplier<BlockEntityType<TileAnchorPoint>> tileAnchorPoint = TILES.register("anchor_point",
            () -> new BlockEntityType<>(TileAnchorPoint::new, blockAnchorPoint.get()));
    public final Supplier<BlockEntityType<TileHelm>> tileHelm = TILES.register("helm",
            () -> new BlockEntityType<>(TileHelm::new, blockHelm.get()));

    public void register(IEventBus bus) {
        ITEMS.registerSimpleBlockItem("helm", blockHelm);
        ITEMS.registerSimpleBlockItem("secured_bed", blockSecuredBed);
        ITEMS.registerSimpleBlockItem("engine", blockEngine);
        ITEMS.registerSimpleBlockItem("anchor_point", blockAnchorPoint);
        ITEMS.registerSimpleBlockItem("crate_wood", blockCrate);
        ITEMS.registerSimpleBlockItem("sticky_buffer", blockStickyBuffer);
        ITEMS.registerSimpleBlockItem("gauge", blockGauge);
        ITEMS.registerSimpleBlockItem("gauge_ext", blockGaugeExtended);
        ITEMS.registerSimpleBlockItem("floater", blockFloater);
        ITEMS.registerSimpleBlockItem("seat", blockSeat);
        ITEMS.registerSimpleBlockItem("buffer", blockBuffer);
        for (DyeColor color : DyeColor.values())
            ITEMS.registerSimpleBlockItem(BLOCKS.registerBlock(color.getName() + "_balloon", BlockBalloon::new));
        BLOCKS.register(bus);
        TILES.register(bus);
        MENUS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }
}
