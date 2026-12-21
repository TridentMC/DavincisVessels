package com.tridevmc.davincisvessels;

import com.tridevmc.compound.ui.container.CompoundContainerMenu;

import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;

import java.util.Optional;

public final class AnchorMenu extends CompoundContainerMenu {
    public enum Action { LINK, SWITCH, PREVIOUS, NEXT }

    private final SimpleContainer spare = new SimpleContainer(1);
    private final SimpleContainerData role = new SimpleContainerData(7);
    private int selected;
    private final Optional<AnchorData> anchor;

    AnchorMenu(int id, Inventory inventory) {
        this(id, inventory, Optional.empty());
    }

    private AnchorMenu(int id, Inventory inventory, Optional<AnchorData> anchor) {
        super(DavincisVessels.ANCHOR_MENU.get(), id);
        this.anchor = anchor;
        addDataSlots(role);
        anchor.ifPresent(this::refresh);
        addSlot(new Slot(spare, 0, 0, 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(DavincisVessels.ANCHOR.get().asItem());
            }

            @Override
            public int getMaxStackSize() { return 1; }
        });
        for (int i = 9; i < 45; i++) addSlot(new Slot(inventory, i % 36, 0, 0));
    }

    static void open(ServerPlayer player, AnchorData anchor) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                new AnchorMenu(id, inventory, Optional.of(anchor)),
                Component.literal(anchor.getBlockPos().toShortString())));
    }

    private void refresh(AnchorData tile) {
        var positions = tile.positions();
        role.set(0, tile.ship() ? 1 : 0);
        role.set(1, positions.size());
        if (positions.isEmpty()) return;
        selected = Math.floorMod(selected, positions.size());
        var pos = positions.get(selected);
        role.set(2, pos.getX() >> 16);
        role.set(3, pos.getX() & 65535);
        role.set(4, pos.getY());
        role.set(5, pos.getZ() >> 16);
        role.set(6, pos.getZ() & 65535);
    }

    public int count() { return role.get(1); }

    public BlockPos relation() {
        return new BlockPos(role.get(2) << 16 | role.get(3) & 65535, role.get(4),
                role.get(5) << 16 | role.get(6) & 65535);
    }

    public boolean ship() { return role.get(0) != 0; }

    @Override
    public boolean stillValid(Player player) {
        return anchor.map(tile -> !tile.isRemoved() && player.mayBuild()
                && player.level().getBlockEntity(tile.getBlockPos()) == tile
                && player.isWithinBlockInteractionRange(tile.getBlockPos(), 1)).orElse(player.level().isClientSide());
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (anchor.isEmpty() || !stillValid(player)) return false;
        var tile = anchor.get();
        if (button == Action.SWITCH.ordinal()) {
            tile.switchType();
        } else if (button == Action.PREVIOUS.ordinal()) {
            selected--;
        } else if (button == Action.NEXT.ordinal()) {
            selected++;
        } else if (button == Action.LINK.ordinal() && !spare.isEmpty()) {
            tile.pair(spare.getItem(0));
            spare.setChanged();
        } else return false;
        refresh(tile);
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) clearContainer(player, spare);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var slot = getSlot(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var original = stack.copy();
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, slots.size(), true)
                : moveItemStackTo(stack, 0, 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
