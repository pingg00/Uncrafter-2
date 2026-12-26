package org.pingg.uncrafter_2.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;
import org.pingg.uncrafter_2.ModContent;
import org.pingg.uncrafter_2.client.UnCrafterScreen;

/** Client-only setup on Fabric. */
public class UncrafterFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModContent.UNCRAFTER_MENU.get(), UnCrafterScreen::new);
        MenuScreens.register(ModContent.UNCRAFTER_UPGRADED_MENU.get(), UnCrafterScreen::new);
    }
}
