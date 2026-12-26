package org.pingg.uncrafter_2.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.pingg.uncrafter_2.ModContent;
import org.pingg.uncrafter_2.client.UnCrafterScreen;

/** Client-only setup on NeoForge. */
@EventBusSubscriber(modid = ModContent.MOD_ID, value = Dist.CLIENT)
public class UncrafterNeoForgeClient {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModContent.UNCRAFTER_MENU.get(), UnCrafterScreen::new);
        event.register(ModContent.UNCRAFTER_UPGRADED_MENU.get(), UnCrafterScreen::new);
    }
}
