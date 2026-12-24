package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.ItemDisplay;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.LanguageEntries;
import com.tridevmc.davincisvessels.common.network.message.AnchorPointMessage;
import com.tridevmc.davincisvessels.common.tileentity.BlockLocation;
import com.tridevmc.davincisvessels.common.tileentity.TileAnchorPoint;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class GuiAnchorPoint extends ComposedUIContainer<ContainerAnchorPoint> {
    public final TileAnchorPoint anchorPoint;
    private final Button btnLink = new Button(false);
    private final Button btnNextRelation = new Button(false);
    private final Button btnPrevRelation = new Button(false);
    private int selectedRelation;

    public GuiAnchorPoint(ContainerAnchorPoint container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.anchorPoint = container.anchorPoint;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        btnLink.setEnabled(getMenu().getSlot(0).hasItem());
        btnNextRelation.setEnabled(getRelations().size() > 1);
        btnPrevRelation.setEnabled(getRelations().size() > 1);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        VesselPanel.open(scope, frame -> frame.column(0, stack -> {
            stack.panel(ui -> {
                ui.row(8, row -> {
                    row.body().e(new ItemDisplay(new ItemStack(DavincisVesselsMod.CONTENT.blockAnchorPoint)),
                            icon -> icon.layout().fixedSize(40, 40));
                    row.column(4, details -> {
                        details.label(() -> Component.translatable(LanguageEntries.GUI_ANCHOR_POS, anchorPoint.getBlockPos().toShortString()));
                        details.label(() -> Component.translatable(LanguageEntries.GUI_ANCHOR_TYPE, anchorPoint.getInstance().getType().getDisplayName()));
                        arrow(details, btnNextRelation, "up", 1);
                        details.label(this::getRelationText);
                        arrow(details, btnPrevRelation, "down", -1);
                    });
                });
                ui.row(5, actions -> {
                    actions.slots(getMenu(), 0, 1, 1);
                    actions.button(90, btnLink, () -> Component.translatable(LanguageEntries.GUI_ANCHOR_LINK),
                            () -> new AnchorPointMessage(anchorPoint, TileAnchorPoint.AnchorPointAction.LINK).sendToServer());
                    actions.button(90, LanguageEntries.GUI_ANCHOR_SWITCH,
                            () -> new AnchorPointMessage(anchorPoint, TileAnchorPoint.AnchorPointAction.SWITCH).sendToServer());
                });
            });
            stack.panel(inventory -> inventory.inventorySlots(getMenu(), 1));
        }));
    }

    private List<BlockLocation> getRelations() {
        return List.copyOf(anchorPoint.getInstance().getRelatedAnchors().values());
    }

    private Component getRelationText() {
        List<BlockLocation> relations = getRelations();
        if (relations.isEmpty()) {
            return Component.translatable(LanguageEntries.GUI_ANCHOR_NORELATIONS);
        }
        BlockLocation relation = relations.get(Math.floorMod(selectedRelation, relations.size()));
        return Component.translatable(LanguageEntries.GUI_ANCHOR_RELATED, relation.getPos().toShortString());
    }

    private void arrow(VesselPanel ui, Button button, String sprite, int direction) {
        button.setSprites(VesselPanel.sprite(sprite), VesselPanel.sprite(sprite + "_hover"),
                VesselPanel.sprite(sprite + "_disabled"));
        button.addPressListener((mX, mY) -> selectedRelation += direction);
        ui.body().e(button, arrow -> arrow.layout().fixedSize(175, 12));
    }
}
