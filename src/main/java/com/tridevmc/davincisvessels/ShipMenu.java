package com.tridevmc.davincisvessels;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.DataSlot;

public final class ShipMenu extends PlayerInventoryMenu {
    private final DataSlot disassembly = DataSlot.standalone();
    private final Player pilot;
    private final int vesselId;

    ShipMenu(int id, Inventory inventory) {
        super(DavincisVessels.SHIP_MENU.get(), id, inventory);
        addDataSlot(disassembly);
        pilot = inventory.player;
        refresh();
        vesselId = pilot.getVehicle() instanceof Vessel vessel ? vessel.getId() : -1;
    }

    public boolean canDisassemble() {
        return disassembly.get() != 0;
    }

    private void refresh() {
        if (pilot instanceof ServerPlayer player && pilot.getVehicle() instanceof Vessel vessel) {
            disassembly.set(vessel.canDisassemble(player.level()) ? 1 : 0);
        }
    }

    @Override
    public void broadcastChanges() {
        if (pilot.tickCount % 5 == 0) refresh();
        super.broadcastChanges();
    }

    static void open(ServerPlayer player, Vessel ship) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new ShipMenu(id, inventory),
                Component.translatable("ship.davincisvessels.inventory", ship.getName())));
    }

    @Override
    public boolean stillValid(Player player) {
        return player == pilot && player.getVehicle() instanceof Vessel ship
                && ship.getId() == vesselId && ship.getFirstPassenger() == player;
    }

}
