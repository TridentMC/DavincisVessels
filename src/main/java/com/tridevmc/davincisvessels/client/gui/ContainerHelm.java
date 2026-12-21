package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.davincisvessels.common.content.block.BlockBalloon;
import com.tridevmc.davincisvessels.common.entity.VesselAssemblyInteractor;
import com.tridevmc.davincisvessels.common.network.HelmClientAction;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.SimpleMenuProvider;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ContainerHelm extends ContainerPlayerInventory {
    public enum Status { NONE, READY, INVALID, CHANGED, BLOCKED }

    private final SimpleContainerData data = new SimpleContainerData(6);
    private final Optional<TileHelm> helm;
    private Optional<MobileChunk> current = Optional.empty();
    private Optional<MobileChunk> previous = Optional.empty();

    public ContainerHelm(int id, Inventory inventory) {
        this(id, inventory, Optional.empty());
    }

    private ContainerHelm(int id, Inventory inventory, Optional<TileHelm> helm) {
        super(DavincisVesselsMod.CONTENT.containerHelm.get(), id, inventory);
        this.helm = helm;
        addDataSlots(data);
    }

    public static void open(ServerPlayer player, TileHelm helm) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                new ContainerHelm(id, inventory, Optional.of(helm)), Component.literal(helm.name())));
    }

    @Override
    public boolean stillValid(Player player) {
        return helm.map(tile -> !tile.isRemoved() && !player.isPassenger() && player.mayBuild()
                && Objects.equals(player.level().getBlockEntity(tile.getBlockPos()), tile)
                && player.isWithinBlockInteractionRange(tile.getBlockPos(), 1)).orElse(player.level().isClientSide());
    }

    public void rename(ServerPlayer pilot, String name) {
        if (stillValid(pilot)) helm.orElseThrow().rename(name);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer pilot) || !stillValid(player)) return false;
        var tile = helm.orElseThrow();
        if (button == HelmClientAction.UNDOCOMPILE.ordinal() && previous.isPresent()) {
            current = previous;
            previous = Optional.empty();
            report(Status.READY);
            return true;
        }
        if (button == HelmClientAction.ASSEMBLE.ordinal()) {
            if (current.isPresent()) previous = current;
            current = VesselAssemblyInteractor.scan(pilot, tile);
            report(current.isPresent() ? Status.READY : Status.INVALID);
            return true;
        }
        if (button != HelmClientAction.MOUNT.ordinal() || current.isEmpty()) return false;
        var fresh = VesselAssemblyInteractor.scan(pilot, tile);
        if (fresh.isEmpty() || !Objects.equals(VesselAssemblyInteractor.layout(current.get()), VesselAssemblyInteractor.layout(fresh.get()))) {
            current = Optional.empty();
            report(Status.CHANGED);
            return true;
        }
        if (VesselAssemblyInteractor.mount(pilot, tile, fresh.get())) pilot.closeContainer();
        else report(Status.BLOCKED);
        return true;
    }

    private void report(Status status) {
        data.set(0, status.ordinal());
        data.set(1, previous.isPresent() ? 1 : 0);
        int blocks = 0, balloons = 0, tiles = 0, mass = 0;
        for (var part : current.map(MobileChunk::parts).orElse(List.of())) {
            blocks++;
            if (part.data().isPresent()) tiles++;
            if (part.state().getBlock() instanceof BlockBalloon) {
                balloons++;
                mass += 2;
            } else if (part.state().is(DavincisVesselsMod.CONTENT.blockFloater.get())) mass += 4;
            else mass += part.state().is(BlockTags.WOOL) ? 10 : 34;
        }
        data.set(2, blocks);
        data.set(3, balloons);
        data.set(4, tiles);
        data.set(5, Math.round(mass / 10F));
    }

    public Status status() { return Status.values()[data.get(0)]; }
    public boolean canUndo() { return data.get(1) != 0; }
    public int blocks() { return data.get(2); }
    public int balloons() { return data.get(3); }
    public int tiles() { return data.get(4); }
    public double mass() { return data.get(5) / 10.0; }

}
