package com.tridevmc.davincisvessels.common.content.item;

import com.tridevmc.davincisvessels.common.LanguageEntries;
import com.tridevmc.davincisvessels.common.tileentity.AnchorInstance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

public class ItemBlockAnchorPoint extends BlockItem {
    public ItemBlockAnchorPoint(Block block, Properties properties) {
        super(block, properties.stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag advanced) {
        if (!AnchorInstance.isOnItem(stack))
            return;

        if (advanced.hasShiftDown()) {
            AnchorInstance instance = AnchorInstance.fromItem(stack);
            instance.getRelatedAnchors().values().stream().findFirst().ifPresent(related ->
                    tooltip.accept(Component.translatable(LanguageEntries.GUI_ANCHOR_POS, related.getPos().toShortString()).withStyle(ChatFormatting.YELLOW)));
            tooltip.accept(instance.getType().getDisplayName().withStyle(ChatFormatting.YELLOW));
        } else {
            tooltip.accept(Component.translatable(LanguageEntries.GUI_ITEM_TOOLTIP_SHIFT)
                    .withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD, ChatFormatting.UNDERLINE));
        }
    }

}
