package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.client.gui.ContainerAnchorPoint;
import com.tridevmc.davincisvessels.common.tileentity.AnchorInstance;
import com.tridevmc.davincisvessels.common.tileentity.BlockLocation;
import com.tridevmc.davincisvessels.common.tileentity.TileAnchorPoint;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.fml.LogicalSide;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RegisteredMessage(channel = "davincisvessels", destination = LogicalSide.SERVER)
public class AnchorPointMessage extends Message {

    public TileAnchorPoint anchorPoint;
    public TileAnchorPoint.AnchorPointAction action;

    public AnchorPointMessage(TileAnchorPoint anchorPoint, TileAnchorPoint.AnchorPointAction action) {
        super();
        this.anchorPoint = anchorPoint;
        this.action = action;
    }

    public AnchorPointMessage() {
        super();
    }

    @Override
    public void handle(Player sender) {
        if (anchorPoint == null || !(sender.containerMenu instanceof ContainerAnchorPoint container)
                || !Objects.equals(container.anchorPoint, anchorPoint) || !container.stillValid(sender))
            return;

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
