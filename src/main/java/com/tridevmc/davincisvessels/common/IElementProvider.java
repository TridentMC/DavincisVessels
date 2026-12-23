package com.tridevmc.davincisvessels.common;

import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;

public interface IElementProvider<T extends AbstractContainerMenu> extends MenuProvider {

    @Override
    default Component getDisplayName() {
        return Component.literal("");
    }
}
