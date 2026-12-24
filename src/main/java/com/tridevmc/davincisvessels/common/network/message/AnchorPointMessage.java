package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.client.gui.ContainerAnchorPoint;
import com.tridevmc.davincisvessels.common.tileentity.AnchorInstance;
import com.tridevmc.davincisvessels.common.tileentity.BlockLocation;
import com.tridevmc.davincisvessels.common.tileentity.TileAnchorPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.fml.LogicalSide;

import java.util.Map;
import java.util.UUID;

@RegisteredMessage(channel = "davincisvessels", destination = LogicalSide.SERVER)
public class AnchorPointMessage extends Message {

    public BlockPos pos;
    public TileAnchorPoint.AnchorPointAction action;

    public AnchorPointMessage(TileAnchorPoint anchorPoint, TileAnchorPoint.AnchorPointAction action) {
        super();
        this.pos = anchorPoint.getBlockPos();
        this.action = action;
    }

    public AnchorPointMessage() {
        super();
    }

    @Override
    public void handle(Player sender) {
        if (!(sender.containerMenu instanceof ContainerAnchorPoint container)
                || !container.anchorPoint.getBlockPos().equals(pos) || !container.stillValid(sender))
            return;

        TileAnchorPoint anchorPoint = container.anchorPoint;

        AnchorInstance instance = anchorPoint.getInstance();
        if (action == TileAnchorPoint.AnchorPointAction.SWITCH) {
            /*
              Clear the entries as well as notify the entries to clear us from them.
              Then switch mode.
             */
            for (Map.Entry<UUID, BlockLocation> e : instance.getRelatedAnchors().entrySet()) {
                Level world = sender.level().getServer().getLevel(e.getValue().getDim());
                if (world != null && world.isLoaded(e.getValue().getPos())
                        && world.getBlockEntity(e.getValue().getPos()) instanceof TileAnchorPoint entryAnchorPoint) {
                    entryAnchorPoint.getInstance().removeRelation(instance.getIdentifier());
                }
            }

            instance.clearRelations();
            instance.setType(instance.getType().opposite());
            instance.setIdentifier(UUID.randomUUID());
        } else if (!anchorPoint.content.isEmpty()) {
            /*
              As a note, we don't set the relation of our own anchor because the anchor we
              would relate it to has yet to be placed, we set this info when the anchor is placed.
             */
            AnchorInstance itemAnchorInstance = new AnchorInstance();
            itemAnchorInstance.setType(instance.getType().opposite());
            itemAnchorInstance.addRelation(instance.getIdentifier(),
                    new BlockLocation(anchorPoint.getBlockPos(), sender.level().dimension()));
            itemAnchorInstance.writeToItem(anchorPoint.content);
        }
        anchorPoint.setChanged();
    }
}
