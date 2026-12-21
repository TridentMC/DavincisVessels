package com.tridevmc.davincisvessels;

import com.tridevmc.compound.network.core.CompoundNetwork;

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
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@Mod(DavincisVessels.ID)
public final class DavincisVessels {
    public static final String ID = "davincisvessels";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(ID);
    public static final Supplier<EntityType<Vessel>> VESSEL = ENTITIES.registerEntityType("vessel",
            Vessel::new, MobCategory.MISC, b -> b.sized(1, 1).clientTrackingRange(12).updateInterval(2).noSummon().fireImmune());
    static final Supplier<Block> SEAT = BLOCKS.registerBlock("seat", SeatBlock::new, p -> p.strength(1).noOcclusion());
    static final Supplier<Block> FLOATER = BLOCKS.registerSimpleBlock("floater", p -> p.strength(1));
    static final Supplier<Block> BUFFER = BLOCKS.registerSimpleBlock("buffer", p -> p.strength(1));

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    public static final Supplier<MenuType<HelmMenu>> HELM_MENU = MENUS.register("helm",
            () -> new MenuType<>(HelmMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ShipMenu>> SHIP_MENU = MENUS.register("ship",
            () -> new MenuType<>(ShipMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<AnchorMenu>> ANCHOR_MENU = MENUS.register("anchor",
            () -> new MenuType<>(AnchorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<EngineMenu>> ENGINE_MENU = MENUS.register("engine",
            () -> new MenuType<>(EngineMenu::new, FeatureFlags.VANILLA_SET));
    static final Supplier<EngineBlock> ENGINE = BLOCKS.registerBlock("engine", EngineBlock::new, p -> p.strength(3));
    static final Supplier<BedBlock> BED = BLOCKS.registerBlock("secured_bed", p -> new BedBlock(DyeColor.RED, p.noOcclusion().strength(1)));
    public static final Supplier<Block> ANCHOR = BLOCKS.registerBlock("anchor_point", AnchorBlock::new, p -> p.strength(3));
    static final Supplier<Block> CRATE = BLOCKS.registerSimpleBlock("crate_wood", p -> p.strength(1).noOcclusion());
    static final Supplier<Block> STICKY = BLOCKS.registerSimpleBlock("sticky_buffer", p -> p.strength(1));
    static final Supplier<Block> GAUGE = BLOCKS.registerSimpleBlock("gauge", p -> p.strength(1));
    static final Supplier<Block> EXTENDED = BLOCKS.registerSimpleBlock("gauge_ext", p -> p.strength(1));
    static final Supplier<Helm> HELM = BLOCKS.registerBlock("helm", Helm::new);

    private static final DeferredRegister<BlockEntityType<?>> TILES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    static final Supplier<BlockEntityType<EngineData>> ENGINE_DATA = TILES.register("engine",
            () -> new BlockEntityType<>(EngineData::new, ENGINE.get()));
    static final Supplier<BlockEntityType<AnchorData>> ANCHOR_DATA = TILES.register("anchor_point",
            () -> new BlockEntityType<>(AnchorData::new, ANCHOR.get()));
    static final Supplier<BlockEntityType<HelmData>> HELM_DATA = TILES.register("helm",
            () -> new BlockEntityType<>(HelmData::new, HELM.get()));

    public DavincisVessels(IEventBus bus, ModContainer container) {
        CompoundNetwork.createNetwork(container, ID);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(HullMessage::track);
        ITEMS.registerSimpleBlockItem("helm", HELM);
        ITEMS.registerSimpleBlockItem("secured_bed", BED);
        ITEMS.registerSimpleBlockItem("engine", ENGINE);
        ITEMS.registerSimpleBlockItem("anchor_point", ANCHOR);
        ITEMS.registerSimpleBlockItem("crate_wood", CRATE);
        ITEMS.registerSimpleBlockItem("sticky_buffer", STICKY);
        ITEMS.registerSimpleBlockItem("gauge", GAUGE);
        ITEMS.registerSimpleBlockItem("gauge_ext", EXTENDED);
        ITEMS.registerSimpleBlockItem("floater", FLOATER);
        ITEMS.registerSimpleBlockItem("seat", SEAT);
        ITEMS.registerSimpleBlockItem("buffer", BUFFER);
        for (DyeColor color : DyeColor.values())
            ITEMS.registerSimpleBlockItem(BLOCKS.registerBlock(color.getName() + "_balloon", Balloon::new));
        var tests = DeferredRegister.create(net.minecraft.core.registries.Registries.TEST_FUNCTION, ID);
        tests.register("move", () -> VesselTests::move);
        tests.register("pilot", () -> VesselTests::pilot);
        tests.register("engine", () -> VesselTests::engine);
        tests.register("anchor", () -> VesselTests::anchor);
        tests.register("controls", () -> VesselTests::controls);
        tests.register("sailing", () -> VesselTests::sailing);
        tests.register("tracking", () -> VesselTests::tracking);
        tests.register(bus);
        BLOCKS.register(bus);
        TILES.register(bus);
        MENUS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }

    static class Balloon extends Block {
        Balloon(Properties properties) {
            super(properties.strength(0.5f));
        }
    }
}
