package com.tridevmc.davincisvessels.common;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.RegisterEvent;

public class DavincisUIHooks {

    public static MenuType<AbstractContainerMenu> register(RegisterEvent.RegisterHelper<MenuType<?>> registry) {
        MenuType<AbstractContainerMenu> containerType = IMenuTypeExtension.create(DavincisUIHooks::createContainer);
        registry.register(Identifier.fromNamespaceAndPath("davincisvessels", "containers"), containerType);
        return containerType;
    }

    private static AbstractContainerMenu createContainer(int windowId, Inventory inv, RegistryFriendlyByteBuf data) {
        UIType type = UIType.byId(data.readByte());
        Level world = inv.player.level();

        Object provider = switch (type) {
            case TILE -> world.getBlockEntity(data.readBlockPos());
            case ENTITY -> world.getEntity(data.readVarInt());
        };
        return provider instanceof IElementProvider<?> elementProvider ? elementProvider.createMenu(windowId, inv, inv.player) : null;
    }

    public static void openGui(Player player, IElementProvider<?> provider) {
        if (player instanceof ServerPlayer) {
            if (provider instanceof BlockEntity) {
                openGui((ServerPlayer) player, provider, ((BlockEntity) provider).getBlockPos());
            } else if (provider instanceof Entity) {
                openGui((ServerPlayer) player, provider, ((Entity) provider).getId());
            }
        } else {
            throw new ClassCastException(String.format("Unable to cast type %s to ServerPlayerEntity", player.getClass().getName()));
        }
    }

    public static void openGui(ServerPlayer player, IElementProvider<?> provider, BlockPos pos) {
        player.openMenu(provider, packetBuffer -> {
            packetBuffer.writeByte(UIType.TILE.id);
            packetBuffer.writeBlockPos(pos);
        });
    }

    public static void openGui(ServerPlayer player, IElementProvider<?> provider, int entity) {
        player.openMenu(provider, packetBuffer -> {
            packetBuffer.writeByte(UIType.ENTITY.id);
            packetBuffer.writeVarInt(entity);
        });
    }

    private enum UIType {
        TILE(0),
        ENTITY(1);

        private static final UIType[] TYPES = {TILE, ENTITY};

        private final int id;

        UIType(int id) {
            this.id = id;
        }

        public static UIType byId(int id) {
            return TYPES[id];
        }
    }

}
