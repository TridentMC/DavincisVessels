package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;

import java.util.Objects;

public final class ContainerVessel extends ContainerPlayerInventory {
    private final DataSlot disassembly = DataSlot.standalone();
    private final Player pilot;
    private final int vesselId;

    public ContainerVessel(int id, Inventory inventory) {
        super(DavincisVesselsMod.CONTENT.containerVessel.get(), id);
        addStandardInventorySlots(inventory, 0, 0);
        addDataSlot(disassembly);
        pilot = inventory.player;
        refresh();
        vesselId = pilot.getVehicle() instanceof EntityVessel vessel ? vessel.getId() : -1;
    }

    public boolean canDisassemble() {
        return disassembly.get() != 0;
    }

    private void refresh() {
        if (pilot instanceof ServerPlayer player && pilot.getVehicle() instanceof EntityVessel vessel) {
            disassembly.set(vessel.canDisassemble(player.level()) ? 1 : 0);
        }
    }

    @Override
    public void broadcastChanges() {
        if (pilot.tickCount % 5 == 0) refresh();
        super.broadcastChanges();
    }

    public static void open(ServerPlayer player, EntityVessel ship) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new ContainerVessel(id, inventory),
                Component.translatable("gui.davincisvessels.vesselinv.title", ship.getName())));
    }

    @Override
    public boolean stillValid(Player player) {
        return Objects.equals(player, pilot) && player.getVehicle() instanceof EntityVessel ship
                && ship.getId() == vesselId && Objects.equals(ship.getFirstPassenger(), player);
    }
}
