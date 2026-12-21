package com.tridevmc.davincisvessels;

import com.tridevmc.movingworld.api.MobileStructure;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.SimpleMenuProvider;

import java.util.List;
import java.util.Optional;

public final class HelmMenu extends PlayerInventoryMenu {
    public enum Action { ASSEMBLE, UNDO, MOUNT }
    public enum Status { NONE, READY, INVALID, CHANGED, BLOCKED }

    private final SimpleContainerData data = new SimpleContainerData(6);
    private final Optional<HelmData> helm;
    private Optional<MobileStructure> current = Optional.empty();
    private Optional<MobileStructure> previous = Optional.empty();

    HelmMenu(int id, Inventory inventory) {
        this(id, inventory, Optional.empty());
    }

    private HelmMenu(int id, Inventory inventory, Optional<HelmData> helm) {
        super(DavincisVessels.HELM_MENU.get(), id, inventory);
        this.helm = helm;
        addDataSlots(data);
    }

    static void open(ServerPlayer player, HelmData helm) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                new HelmMenu(id, inventory, Optional.of(helm)), Component.literal(helm.name())));
    }

    @Override
    public boolean stillValid(Player player) {
        return helm.map(tile -> !tile.isRemoved() && !player.isPassenger() && player.mayBuild()
                && player.level().getBlockEntity(tile.getBlockPos()) == tile
                && player.isWithinBlockInteractionRange(tile.getBlockPos(), 1)).orElse(player.level().isClientSide());
    }

    void rename(ServerPlayer pilot, String name) {
        if (stillValid(pilot)) helm.orElseThrow().rename(name);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer pilot) || !stillValid(player)) return false;
        var tile = helm.orElseThrow();
        if (button == Action.UNDO.ordinal() && previous.isPresent()) {
            current = previous;
            previous = Optional.empty();
            report(Status.READY);
            return true;
        }
        if (button == Action.ASSEMBLE.ordinal()) {
            if (current.isPresent()) previous = current;
            current = scan(pilot, tile);
            report(current.isPresent() ? Status.READY : Status.INVALID);
            return true;
        }
        if (button != Action.MOUNT.ordinal() || current.isEmpty()) return false;
        var fresh = scan(pilot, tile);
        if (fresh.isEmpty() || !layout(current.get()).equals(layout(fresh.get()))) {
            current = Optional.empty();
            report(Status.CHANGED);
            return true;
        }
        if (mount(pilot, tile, fresh.get())) pilot.closeContainer();
        else report(Status.BLOCKED);
        return true;
    }

    private static Optional<MobileStructure> scan(ServerPlayer player, HelmData helm) {
        return MobileStructure.scan(player.level(), helm.getBlockPos(), Helm::boundary)
                .filter(hull -> hull.parts().stream().filter(p -> p.state().getBlock() instanceof Helm).count() == 1);
    }

    private static List<MobileStructure.Part> layout(MobileStructure hull) {
        return hull.parts().stream().map(p -> new MobileStructure.Part(p.offset(), p.state())).toList();
    }

    private static boolean mount(ServerPlayer pilot, HelmData helm, MobileStructure hull) {
        var server = pilot.level();
        var pos = helm.getBlockPos();
        var aft = pos.relative(helm.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));
        var seat = server.getBlockState(aft);
        if ((!seat.is(DavincisVessels.SEAT.get()) && !seat.getCollisionShape(server, aft).isEmpty())
                || !server.getBlockState(aft.above()).getCollisionShape(server, aft.above()).isEmpty()) return false;
        var vessel = new Vessel(DavincisVessels.VESSEL.get(), server);
        vessel.setHull(hull);
        if (!helm.name().isBlank()) vessel.setCustomName(Component.literal(helm.name()));
        vessel.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        if (!server.addFreshEntity(vessel)) return false;
        if (!hull.assemble(server, pos)) {
            vessel.discard();
            return false;
        }
        pilot.startRiding(vessel);
        vessel.loadCrates(server);
        return true;
    }

    private void report(Status status) {
        data.set(0, status.ordinal());
        data.set(1, previous.isPresent() ? 1 : 0);
        int blocks = 0, balloons = 0, tiles = 0, mass = 0;
        for (var part : current.map(MobileStructure::parts).orElse(List.of())) {
            blocks++;
            if (part.data().isPresent()) tiles++;
            if (part.state().getBlock() instanceof DavincisVessels.Balloon) {
                balloons++;
                mass += 2;
            } else if (part.state().is(DavincisVessels.FLOATER.get())) mass += 4;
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
