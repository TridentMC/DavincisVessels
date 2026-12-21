package com.tridevmc.davincisvessels;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.movingworld.api.MobileStructure;

import io.netty.buffer.Unpooled;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

final class VesselTests {
    private static <T extends Message> T transmit(T message) {
        var concept = message.getNetwork().getMsgConcept(message);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            concept.toBytes(message, buffer);
            return concept.fromBytes(buffer);
        } finally {
            buffer.release();
        }
    }

    static void engine(GameTestHelper test) {
        var level = test.getLevel();
        var relative = new BlockPos(1, 10, 1);
        var pos = test.absolutePos(relative);
        var player = test.makeMockServerPlayerInLevel();
        player.setPos(pos.getX(), pos.getY() + 1, pos.getZ());
        level.setBlockAndUpdate(pos, DavincisVessels.ENGINE.get().defaultBlockState());
        test.useBlock(relative, player);
        test.assertTrue(player.containerMenu instanceof EngineMenu, "Engine menu did not open");
        var menu = (EngineMenu) player.containerMenu;
        player.getInventory().setItem(9, new ItemStack(Items.APPLE));
        test.assertTrue(menu.quickMoveStack(player, EngineData.SLOTS).isEmpty(), "Engine accepted food");
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 2));
        menu.quickMoveStack(player, EngineData.SLOTS);
        test.assertTrue(menu.getSlot(0).getItem().getCount() == 2, "Fuel transfer failed");
        menu.getSlot(3).set(menu.getSlot(0).remove(2));
        player.closeContainer();
        var hull = MobileStructure.scan(level, pos, state -> false).orElseThrow();
        var part = hull.parts().getFirst();
        var burn = new ShipEngine(level, pos, part).burn(level, part).orElseThrow();
        test.assertTrue(burn.ticks() > 0, "Fuel did not burn");
        var vessel = new Vessel(DavincisVessels.VESSEL.get(), level);
        vessel.setHull(hull);
        var visible = transmit(new HullMessage(vessel)).decode().parts().getFirst();
        test.assertTrue(visible.data().isEmpty() && visible.state().is(DavincisVessels.ENGINE.get()),
                "Hull sync lost the engine or exposed inventory");
        test.assertTrue(hull.assemble(level, pos), "Engine assembly failed");
        vessel.setPos(pos.getX(), pos.getY(), pos.getZ());
        level.addFreshEntity(vessel);
        player.startRiding(vessel);
        player.setLastClientInput(new net.minecraft.world.entity.player.Input(true, false, false, false, false, false, false));
        for (int tick = 0; tick < 20; tick++) vessel.tick();
        player.stopRiding();
        test.assertTrue(vessel.hull().disassemble(level, pos), "Engine docking failed");
        var docked = (net.minecraft.world.Container) level.getBlockEntity(pos);
        test.assertTrue(docked.getItem(3).getCount() == 1, "Engine fuel was not consumed exactly once");
        vessel.discard();
        level.removeBlock(pos, false);
        test.succeed();
    }

    static void anchor(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 10, 1));
        var pilot = test.makeMockServerPlayerInLevel();
        pilot.setPos(pos.getX(), pos.getY() + 1, pos.getZ());
        var anchor = DavincisVessels.ANCHOR.get().defaultBlockState();
        test.assertTrue(!anchor.getValue(AnchorBlock.SHIP), "New anchor should be shore-side");
        level.setBlockAndUpdate(pos, anchor);
        var spare = new ItemStack(DavincisVessels.ANCHOR.get());
        test.useBlock(new BlockPos(1, 10, 1), pilot);
        var menu = (AnchorMenu) pilot.containerMenu;
        menu.getSlot(0).set(spare);
        test.assertTrue(menu.clickMenuButton(pilot, AnchorMenu.Action.LINK.ordinal()), "Link failed");
        menu.getSlot(0).set(ItemStack.EMPTY);
        pilot.closeContainer();
        level.setBlockAndUpdate(pos.east(), anchor);
        var aboard = pos.above(4);
        level.setBlockAndUpdate(aboard, anchor);
        anchor.getBlock().setPlacedBy(level, aboard, anchor, pilot, spare);
        test.assertTrue(level.getBlockState(aboard).getValue(AnchorBlock.SHIP), "Pairing failed");
        var ship = new Vessel(DavincisVessels.VESSEL.get(), level);
        var hull = MobileStructure.scan(level, aboard, state -> false).orElseThrow();
        ship.setHull(hull);
        test.assertTrue(hull.assemble(level, aboard), "Failed to assemble anchor");
        ship.setPos(pos.getX() + 1, pos.getY() + 1, pos.getZ());
        level.addFreshEntity(ship);
        pilot.startRiding(ship);
        transmit(new HelmMessage(ship.getId(), HelmMessage.Action.DOCK)).handle(pilot);
        test.assertTrue(level.getBlockState(pos.above()).is(DavincisVessels.ANCHOR.get()),
                "Dock selected an unrelated anchor");
        var land = (AnchorData) level.getBlockEntity(pos);
        test.assertTrue(land.positions().equals(java.util.List.of(pos.above())), "Link did not follow docking");
        land.switchType();
        test.assertTrue(((AnchorData) level.getBlockEntity(pos.above())).positions().isEmpty(), "Switch kept links");
        level.removeBlock(pos.above(), false);
        level.removeBlock(pos.east(), false);
        level.removeBlock(pos, false);
        test.succeed();
    }

    private static final net.minecraft.world.entity.player.Input IDLE =
            new net.minecraft.world.entity.player.Input(false, false, false, false, false, false, false);

    static void tracking(GameTestHelper test) {
        var level = test.getLevel();
        var ship = new Vessel(DavincisVessels.VESSEL.get(), level);
        var parts = new java.util.ArrayList<MobileStructure.Part>();
        for (int i = 0; i < MobileStructure.LIMIT; i++) {
            var offset = new BlockPos(i % 16 - 8, i / 256 - 4, i / 16 % 16 - 8);
            parts.add(new MobileStructure.Part(offset, (i % 2 == 0 ? Blocks.OAK_PLANKS : Blocks.STONE)
                    .defaultBlockState()));
        }
        ship.setHull(new MobileStructure(parts));
        var packet = new HullMessage(ship);
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var concept = packet.getNetwork().getMsgConcept(packet);
            concept.toBytes(packet, buffer);
            int bytes = buffer.readableBytes();
            test.assertTrue(bytes < 25000, "Hull message exceeded 25 kB");
            HullMessage received = concept.fromBytes(buffer);
            test.assertTrue(received.decode().equals(ship.hull()), "Geometry changed on late join");
            test.assertTrue(new HullMessage(ship).geometry == packet.geometry, "Rebuilt geometry per observer");
            org.slf4j.LoggerFactory.getLogger(VesselTests.class).info("Hull sync: {} parts, {} bytes",
                    parts.size(), bytes);
        } finally {
            buffer.release();
        }
        test.succeed();
    }

    static void sailing(GameTestHelper test) {
        var level = test.getLevel();
        var start = test.absolutePos(new BlockPos(1, 24, 1));
        var player = test.makeMockServerPlayerInLevel();
        player.setPos(start.getX(), start.getY() + 1, start.getZ());
        for (var facing : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            var helm = DavincisVessels.HELM.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, facing);
            var boat = new Vessel(DavincisVessels.VESSEL.get(), level);
            boat.setHull(new MobileStructure(java.util.List.of(new MobileStructure.Part(BlockPos.ZERO, helm))));
            boat.setPos(start.getX(), start.getY(), start.getZ());
            level.addFreshEntity(boat);
            player.startRiding(boat);
            var aft = net.minecraft.world.phys.Vec3.atLowerCornerOf(facing.getUnitVec3i());
            var seat = boat.getPassengerRidingPosition(player).subtract(boat.position());
            test.assertTrue(seat.dot(aft) > .9 && seat.y < .6, "Pilot on wrong side of " + facing);
            test.assertTrue(player.getDirection() == facing.getOpposite(), "Pilot facing away from bow");
            player.setLastClientInput(new net.minecraft.world.entity.player.Input(true, false, false, false, false, false, false));
            var before = boat.position();
            boat.tick();
            test.assertTrue(boat.position().subtract(before).dot(aft) < 0, "Moved toward pilot");
            player.stopRiding();
            boat.discard();
        }
        player.setLastClientInput(IDLE);
        var state = DavincisVessels.HELM.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,
                        net.minecraft.core.Direction.WEST);
        level.setBlockAndUpdate(start, state);
        test.useBlock(new BlockPos(1, 24, 1), player);
        player.containerMenu.clickMenuButton(player, HelmMenu.Action.ASSEMBLE.ordinal());
        player.containerMenu.clickMenuButton(player, HelmMenu.Action.MOUNT.ordinal());
        var ship = (Vessel) player.getVehicle();
        for (int x = 0; x < 3; x++) {
            level.setBlock(start.east(x), Blocks.WATER.defaultBlockState(), 2);
        }
        ship.setPos(ship.position().add(0, .99, 0));
        for (int tick = 0; tick < 40; tick++) ship.tick();
        test.assertTrue(ship.getY() == start.getY(), "Keel remained above the water");
        var wall = start.east(3);
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        player.setLastClientInput(new net.minecraft.world.entity.player.Input(true, false, false, false, false, false, false));
        for (int tick = 0; tick < 80; tick++) {
            ship.tick();
            test.assertTrue(ship.getY() == start.getY(), "Vessel drifted off waterline");
            test.assertTrue(ship.getX() < wall.getX(), "Hull crossed wall");
        }
        test.assertTrue(ship.blockPosition().equals(wall.west()), "Did not follow helm facing");
        player.setLastClientInput(IDLE);
        transmit(new HelmMessage(ship.getId(), HelmMessage.Action.DOCK)).handle(player);
        test.assertTrue(ship.isRemoved() && level.getBlockState(wall.west()) == state,
                "Failed to dock on water with original facing");
        for (int x = 0; x <= 3; x++) level.removeBlock(start.east(x), false);
        test.succeed();
    }

    static void controls(GameTestHelper test) {
        var level = test.getLevel();
        var start = test.absolutePos(new BlockPos(1, 36, 1));
        var player = test.makeMockServerPlayerInLevel();
        var ship = new Vessel(DavincisVessels.VESSEL.get(), level);
        var balloon = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(DavincisVessels.ID, "red_balloon"));
        ship.setHull(new MobileStructure(java.util.List.of(
                new MobileStructure.Part(BlockPos.ZERO, balloon.defaultBlockState()))));
        ship.setPos(start.getX() + .5, start.getY(), start.getZ() + .5);
        level.addFreshEntity(ship);
        player.startRiding(ship);
        var origin = ship.position();
        player.setLastClientInput(new net.minecraft.world.entity.player.Input(true, false, false, false, false, false, false));
        ship.tick();
        double first = origin.z - ship.getZ();
        test.assertTrue(Math.abs(first - .002485) < .00001, "Airship thrust changed");
        for (int i = 1; i < 20; i++) ship.tick();
        double distance = origin.z - ship.getZ();
        test.assertTrue(distance > .49 && distance < .52, "Airship acceleration changed");
        player.setLastClientInput(IDLE);
        double before = ship.getZ();
        ship.tick();
        double coast = before - ship.getZ();
        test.assertTrue(coast > .045 && coast < .048, "Lost coasting after key release");
        transmit(new PilotInputMessage(ship.getId(), 0, true)).handle(player);
        before = ship.getZ();
        for (int i = 0; i < 20; i++) ship.tick();
        double braking = before - ship.getZ();
        test.assertTrue(braking > .34 && braking < .37, "Brake distance changed");
        transmit(new PilotInputMessage(ship.getId(), 1, false)).handle(player);
        for (int i = 0; i < 20; i++) ship.tick();
        double rise = ship.getY() - origin.y;
        test.assertTrue(rise > .58 && rise < .61, "Lift response changed");
        transmit(new PilotInputMessage(ship.getId(), -1, false)).handle(player);
        for (int i = 0; i < 40; i++) ship.tick();
        test.assertTrue(ship.getY() < origin.y, "Descent failed");
        transmit(new PilotInputMessage(ship.getId(), 0, false)).handle(player);
        transmit(new HelmMessage(ship.getId(), HelmMessage.Action.ALIGN)).handle(player);
        player.setLastClientInput(new net.minecraft.world.entity.player.Input(false, true, false, false, false, false, false));
        before = ship.getZ();
        for (int i = 0; i < 20; i++) ship.tick();
        test.assertTrue(ship.getZ() - before > .49, "Reverse failed");
        player.setLastClientInput(IDLE);
        player.setLastClientInput(IDLE);
        player.stopRiding();
        var replacement = test.makeMockServerPlayerInLevel();
        replacement.startRiding(ship);
        var parked = ship.position();
        ship.tick();
        test.assertTrue(parked.equals(ship.position()), "New pilot inherited previous inputs");
        replacement.stopRiding();
        ship.discard();
        test.succeed();
    }

    static void pilot(GameTestHelper test) {
        var level = test.getLevel();
        var relative = new BlockPos(1, 10, 1);
        var start = test.absolutePos(relative);
        var player = test.makeMockServerPlayerInLevel();
        player.setPos(start.getX(), start.getY() + 1, start.getZ());
        level.setBlockAndUpdate(start, DavincisVessels.HELM.get().defaultBlockState());
        level.setBlockAndUpdate(start.east(), DavincisVessels.SEAT.get().defaultBlockState());
        test.useBlock(relative, player);
        test.assertTrue(!player.isPassenger() && player.containerMenu instanceof HelmMenu, "Expected helm menu");
        var menu = (HelmMenu) player.containerMenu;
        test.assertTrue(!menu.clickMenuButton(player, HelmMenu.Action.MOUNT.ordinal()), "Mounted before assembly");
        transmit(new RenameMessage(menu.containerId, "Endeavour")).handle(player);
        menu.clickMenuButton(player, HelmMenu.Action.ASSEMBLE.ordinal());
        test.assertTrue(menu.slots.size() == 36, "Helm inventory missing");
        test.assertTrue(menu.blocks() == 2 && menu.tiles() == 1 && menu.mass() == .7, "Bad assembly report");
        level.setBlockAndUpdate(start.west(), Blocks.OAK_PLANKS.defaultBlockState());
        menu.clickMenuButton(player, HelmMenu.Action.ASSEMBLE.ordinal());
        test.assertTrue(menu.canUndo() && menu.blocks() == 3, "No assembly history");
        menu.clickMenuButton(player, HelmMenu.Action.UNDO.ordinal());
        test.assertTrue(menu.blocks() == 2, "Undo lost previous result");
        menu.clickMenuButton(player, HelmMenu.Action.MOUNT.ordinal());
        test.assertTrue(menu.status() == HelmMenu.Status.CHANGED && !player.isPassenger(), "Mounted changed hull");
        level.removeBlock(start.west(), false);
        menu.clickMenuButton(player, HelmMenu.Action.ASSEMBLE.ordinal());
        menu.clickMenuButton(player, HelmMenu.Action.MOUNT.ordinal());
        test.assertTrue(player.getVehicle() instanceof Vessel, "Helm did not mount pilot");
        var ship = (Vessel)player.getVehicle();
        test.assertTrue(ship.getName().getString().equals("Endeavour"), "Rename failed");
        transmit(new RenameMessage(menu.containerId, "Stale")).handle(player);
        transmit(new HelmMessage(ship.getId() + 1, HelmMessage.Action.DOCK)).handle(player);
        test.assertTrue(!ship.isRemoved() && ship.getName().getString().equals("Endeavour"),
                "Delayed input affected a different vessel");
        transmit(new HelmMessage(ship.getId(), HelmMessage.Action.INVENTORY)).handle(player);
        test.assertTrue(player.containerMenu instanceof ShipMenu, "K did not open inventory");
        test.assertTrue(((ShipMenu) player.containerMenu).canDisassemble(), "Clear landing blocked");
        level.setBlockAndUpdate(start, Blocks.STONE.defaultBlockState());
        test.assertTrue(!ship.canDisassemble(level), "Obstructed landing allowed");
        level.removeBlock(start, false);
        transmit(new HelmMessage(ship.getId(), HelmMessage.Action.SUBMERGE)).handle(player);
        test.assertTrue(ship.diving(), "Submerge did not toggle");
        transmit(new HelmMessage(ship.getId(), HelmMessage.Action.SUBMERGE)).handle(player);
        player.closeContainer();
        var rider = test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        test.assertTrue(rider.startRiding(ship), "Seat unavailable");
        transmit(new HelmMessage(ship.getId(), HelmMessage.Action.DOCK)).handle(rider);
        test.assertTrue(!ship.isRemoved(), "Passenger docked the vessel");
        player.setLastClientInput(new net.minecraft.world.entity.player.Input(false, false, false, true, false, false, false));
        ship.tick();
        test.assertTrue(Math.abs(ship.getYRot() - .35) < .001, "Steering snapped on press");
        for (int tick = 1; tick < 60; tick++) ship.tick();
        test.assertTrue(ship.getYRot() > 67 && ship.getYRot() < 68, "Held rudder response changed");
        test.assertTrue(ship.pose(1).bank() > 4.99F && ship.pose(1).wheel() > 49.9F, "Missing right bank");
        var seat = ship.getPassengerRidingPosition(rider).subtract(ship.position());
        test.assertTrue(seat.z > .9 && seat.x > .3, "Seat did not follow hull");
        test.assertTrue(seat.y < .48, "Seat did not bank with the deck");
        player.setLastClientInput(new net.minecraft.world.entity.player.Input(false, false, true, false, false, false, false));
        for (int tick = 0; tick < 16; tick++) ship.tick();
        test.assertTrue(ship.pose(1).bank() < -3 && ship.pose(1).wheel() < -30, "Missing left bank");
        player.setLastClientInput(IDLE);
        transmit(new HelmMessage(ship.getId(), HelmMessage.Action.ALIGN)).handle(player);
        test.assertTrue(ship.getYRot() == 90 && !ship.isRemoved(), "Grid alignment failed");
        player.setLastClientInput(new net.minecraft.world.entity.player.Input(true, false, false, false, false, false, false));
        for (int tick = 0; tick < 20; tick++) ship.tick();
        test.assertTrue(Math.abs(ship.pose(1).bank()) < .3, "Bank did not settle");
        test.assertTrue(ship.getX() > start.getX() + 1, "Ship did not advance east");
        rider.stopRiding();
        player.stopRiding();
        player.setShiftKeyDown(true);
        var landing = ship.blockPosition();
        ship.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND, ship.position());
        test.assertTrue(ship.isRemoved() && level.getBlockState(landing).is(DavincisVessels.HELM.get()), "Dock failed");
        var helm = (HelmData) level.getBlockEntity(landing);
        test.assertTrue(helm.name().equals("Endeavour"), "Docking lost vessel name");
        level.removeBlock(landing, false);
        level.removeBlock(landing.south(), false);
        test.succeed();
    }

    static void move(GameTestHelper test) {
        var level = test.getLevel();
        var start = test.absolutePos(new BlockPos(1, 10, 1));
        var end = start.south(2);
        level.setBlockAndUpdate(start, Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(start.above(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(start.east(), DavincisVessels.SEAT.get().defaultBlockState());
        var barrel = (BarrelBlockEntity)level.getBlockEntity(start.above());
        barrel.setItem(0, new ItemStack(Items.APPLE, 3));
        var stale = MobileStructure.scan(level, start, state -> false).orElseThrow();
        barrel.setItem(0, new ItemStack(Items.APPLE, 4));
        test.assertTrue(!stale.assemble(level, start), "Stale inventory was removed");
        barrel.setItem(0, new ItemStack(Items.APPLE, 3));
        var hull = MobileStructure.scan(level, start, state -> false).orElseThrow();
        test.assertTrue(hull.parts().size() == 3, "Unexpected structure size");
        test.assertTrue(hull.assemble(level, start), "Assembly failed");
        test.assertTrue(level.isEmptyBlock(start.above()), "Barrel remained behind");
        var vessel = new Vessel(DavincisVessels.VESSEL.get(), level);
        vessel.setHull(hull.rotate(Rotation.CLOCKWISE_90));
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        vessel.addAdditionalSaveData(saved);
        var loaded = new Vessel(DavincisVessels.VESSEL.get(), level);
        loaded.readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING,
                level.registryAccess(), saved.buildResult()));
        hull = loaded.hull();
        level.setBlockAndUpdate(end.above(), Blocks.STONE.defaultBlockState());
        test.assertTrue(!hull.disassemble(level, end), "Obstruction overwritten");
        test.assertTrue(level.isEmptyBlock(end), "Partial placement");
        level.setBlockAndUpdate(end.above(), Blocks.AIR.defaultBlockState());
        test.assertTrue(hull.disassemble(level, end), "Disassembly failed");
        var moved = (BarrelBlockEntity)level.getBlockEntity(end.above());
        test.assertTrue(moved.getItem(0).getCount() == 3, "Cargo lost");
        test.assertTrue(level.getBlockState(end.south()).is(DavincisVessels.SEAT.get()), "Seat did not rotate");
        for (var part : hull.parts()) level.removeBlock(end.offset(part.offset()), false);
        test.succeed();
    }
}
