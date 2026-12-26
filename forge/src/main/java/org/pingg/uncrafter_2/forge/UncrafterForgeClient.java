package org.pingg.uncrafter_2.forge;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.pingg.uncrafter_2.ModContent;
import org.pingg.uncrafter_2.client.UnCrafterScreen;

/** Client-only setup on Forge. */
final class UncrafterForgeClient {
    private UncrafterForgeClient() {}

    static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModContent.UNCRAFTER_MENU.get(), UnCrafterScreen::new);
            MenuScreens.register(ModContent.UNCRAFTER_UPGRADED_MENU.get(), UnCrafterScreen::new);
        });
    }
}
