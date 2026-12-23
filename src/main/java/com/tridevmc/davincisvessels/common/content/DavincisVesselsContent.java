package com.tridevmc.davincisvessels.common.content;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.DavincisUIHooks;
import com.tridevmc.davincisvessels.common.LanguageEntries;
import com.tridevmc.davincisvessels.common.content.block.BlockAnchorPoint;
import com.tridevmc.davincisvessels.common.content.block.BlockBalloon;
import com.tridevmc.davincisvessels.common.content.block.BlockCrate;
import com.tridevmc.davincisvessels.common.content.block.BlockEngine;
import com.tridevmc.davincisvessels.common.content.block.BlockGauge;
import com.tridevmc.davincisvessels.common.content.block.BlockHelm;
import com.tridevmc.davincisvessels.common.content.block.BlockSeat;
import com.tridevmc.davincisvessels.common.content.block.BlockSecuredBed;
import com.tridevmc.davincisvessels.common.content.item.ItemBlockAnchorPoint;
import com.tridevmc.davincisvessels.common.content.item.ItemSecuredBed;
import com.tridevmc.davincisvessels.common.entity.EntityParachute;
import com.tridevmc.davincisvessels.common.entity.EntitySeat;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.tileentity.TileAnchorPoint;
import com.tridevmc.davincisvessels.common.tileentity.TileCrate;
import com.tridevmc.davincisvessels.common.tileentity.TileEngine;
import com.tridevmc.davincisvessels.common.tileentity.TileEntitySecuredBed;
import com.tridevmc.davincisvessels.common.tileentity.TileGauge;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

public class DavincisVesselsContent {

    public BlockHelm blockHelm;
    public Block blockFloater;
    public BlockGauge blockGauge;
    public BlockGauge blockGaugeExtended;
    public BlockSeat blockSeat;
    public Block blockStickyBuffer;
    public Block blockBuffer;
    public Block blockEngine;
    public Block blockCrate;
    public Block blockAnchorPoint;
    public Block blockSecuredBed;
    public List<Block> balloonBlocks;

    public Item itemSecuredBed;

    public MenuType<AbstractContainerMenu> universalContainerType;

    public BlockEntityType<TileHelm> tileHelm;
    public BlockEntityType<TileGauge> tileGauge;
    public BlockEntityType<TileCrate> tileCrate;
    public BlockEntityType<TileEngine> tileEngine;
    public BlockEntityType<TileAnchorPoint> tileAnchorPoint;
    public BlockEntityType<TileEntitySecuredBed> tileSecuredBed;

    public EntityType<EntityVessel> entityVessel;
    public EntityType<EntitySeat> entitySeat;
    public EntityType<EntityParachute> entityParachute;

    public Map<String, Block> registeredBlocks;
    public Map<String, Item> registeredItems;
    private Map<String, BiFunction<Block, Item.Properties, Item>> itemBlocksToRegister;

    private void setFireInfo(Block block, int encouragement, int flammability) {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        fire.setFlammable(block, encouragement, flammability);
    }

    @SubscribeEvent
    public void onRegister(RegisterEvent e) {
        e.register(Registries.BLOCK, this::onBlockRegister);
        e.register(Registries.ITEM, this::onItemRegister);
        e.register(Registries.BLOCK_ENTITY_TYPE, this::onTileRegister);
        e.register(Registries.ENTITY_TYPE, this::onEntityRegister);
        e.register(Registries.MENU, registry -> this.universalContainerType = DavincisUIHooks.register(registry));
        e.register(Registries.CREATIVE_MODE_TAB, registry -> registry.register(id("davincis_tab"), CreativeModeTab.builder()
                .title(Component.translatable(LanguageEntries.ITEMGROUP_NAME))
                .icon(() -> new ItemStack(this.blockHelm))
                .displayItems((parameters, output) -> this.registeredItems.values().forEach(output::accept))
                .build()));
    }

    private void onTileRegister(RegisterEvent.RegisterHelper<BlockEntityType<?>> registry) {
        this.tileHelm = this.registerTileEntity(registry, "helm", TileHelm::new, this.blockHelm);
        this.tileGauge = this.registerTileEntity(registry, "gauge", TileGauge::new, this.blockGauge, this.blockGaugeExtended);
        this.tileCrate = this.registerTileEntity(registry, "crate", TileCrate::new, this.blockCrate);
        this.tileEngine = this.registerTileEntity(registry, "engine", TileEngine::new, this.blockEngine);
        this.tileAnchorPoint = this.registerTileEntity(registry, "anchor_point", TileAnchorPoint::new, this.blockAnchorPoint);
        this.tileSecuredBed = this.registerTileEntity(registry, "secured_bed", TileEntitySecuredBed::new, this.blockSecuredBed);
    }

    private void onEntityRegister(RegisterEvent.RegisterHelper<EntityType<?>> registry) {
        this.entityVessel = this.registerEntity(registry, "vesselmod", EntityType.Builder.<EntityVessel>of((t, world) -> new EntityVessel(world), MobCategory.MISC)
                .sized(1, 1).clientTrackingRange(12).updateInterval(2).setShouldReceiveVelocityUpdates(true).fireImmune());
        // Seats are recreated by the vessel that owns them.
        this.entitySeat = this.registerEntity(registry, "attachment_seat", EntityType.Builder.<EntitySeat>of((t, world) -> new EntitySeat(world), MobCategory.MISC)
                .sized(1, 1).clientTrackingRange(12).updateInterval(20).setShouldReceiveVelocityUpdates(false).noSave());
        this.entityParachute = this.registerEntity(registry, "parachute", EntityType.Builder.<EntityParachute>of((t, world) -> new EntityParachute(world), MobCategory.MISC)
                .sized(1, 1).clientTrackingRange(12).updateInterval(2).setShouldReceiveVelocityUpdates(true));
    }

    private void onItemRegister(RegisterEvent.RegisterHelper<Item> registry) {
        this.registeredItems = new LinkedHashMap<>();
        this.itemBlocksToRegister.forEach((id, item) -> this.registerItem(registry, id, properties ->
                item.apply(this.registeredBlocks.get(id), properties.useBlockDescriptionPrefix())));
        this.itemSecuredBed = this.registerItem(registry, "secured_bed", properties -> new ItemSecuredBed(properties.useBlockDescriptionPrefix()));
    }

    private void onBlockRegister(RegisterEvent.RegisterHelper<Block> registry) {
        this.registeredBlocks = new LinkedHashMap<>();
        this.itemBlocksToRegister = new LinkedHashMap<>();

        this.blockHelm = this.registerBlock(registry, "helm", BlockHelm::new);
        this.blockFloater = this.registerBlock(registry, "floater", properties -> new Block(properties.sound(SoundType.WOOD).strength(1F, 1F)));
        this.blockGauge = this.registerBlock(registry, "gauge", BlockGauge::new);
        this.blockGaugeExtended = this.registerBlock(registry, "gauge_ext", BlockGauge::new);
        this.blockSeat = this.registerBlock(registry, "seat", BlockSeat::new);
        this.blockBuffer = this.registerBlock(registry, "buffer", properties -> new Block(properties.sound(SoundType.WOOD).strength(1F, 1F)));
        this.blockStickyBuffer = this.registerBlock(registry, "sticky_buffer", properties -> new Block(properties.sound(SoundType.WOOD).strength(1F, 1F)));
        this.blockEngine = this.registerBlock(registry, "engine", properties -> new BlockEngine(1F, properties));
        this.blockCrate = this.registerBlock(registry, "crate_wood", BlockCrate::new);
        this.blockAnchorPoint = this.registerBlock(registry, "anchor_point", BlockAnchorPoint::new, ItemBlockAnchorPoint::new);
        this.blockSecuredBed = this.registerBlock(registry, "secured_bed", BlockSecuredBed::new, null);

        this.balloonBlocks = new ArrayList<>();
        for (DyeColor colour : DyeColor.values()) {
            Block balloon = this.registerBlock(registry, colour.getName() + "_balloon", properties -> new BlockBalloon(colour, properties));
            this.balloonBlocks.add(balloon);
            this.setFireInfo(balloon, 30, 60);
        }

        this.setFireInfo(this.blockHelm, 5, 5);
        this.setFireInfo(this.blockSeat, 30, 30);
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(DavincisVesselsMod.MOD_ID, name);
    }

    private <T extends Block> T registerBlock(RegisterEvent.RegisterHelper<Block> registry, String id, Function<BlockBehaviour.Properties, T> factory) {
        return this.registerBlock(registry, id, factory, BlockItem::new);
    }

    private <T extends Block> T registerBlock(RegisterEvent.RegisterHelper<Block> registry, String id, Function<BlockBehaviour.Properties, T> factory,
                                              BiFunction<Block, Item.Properties, Item> itemBlock) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(id));
        T block = factory.apply(BlockBehaviour.Properties.of().setId(key));
        registry.register(key, block);
        this.registeredBlocks.put(id, block);
        if (itemBlock != null) {
            this.itemBlocksToRegister.put(id, itemBlock);
        }
        return block;
    }

    private Item registerItem(RegisterEvent.RegisterHelper<Item> registry, String id, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(id));
        Item item = factory.apply(new Item.Properties().setId(key));
        registry.register(key, item);
        this.registeredItems.put(id, item);
        return item;
    }

    private <T extends BlockEntity> BlockEntityType<T> registerTileEntity(RegisterEvent.RegisterHelper<BlockEntityType<?>> registry, String id,
                                                                          BlockEntityType.BlockEntitySupplier<T> tileSupplier, Block... blocks) {
        BlockEntityType<T> tileType = new BlockEntityType<>(tileSupplier, blocks);
        registry.register(id(id), tileType);
        return tileType;
    }

    private <T extends Entity> EntityType<T> registerEntity(RegisterEvent.RegisterHelper<EntityType<?>> registry, String id, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(id));
        EntityType<T> entityType = builder.noSummon().build(key);
        registry.register(key, entityType);
        return entityType;
    }
}
