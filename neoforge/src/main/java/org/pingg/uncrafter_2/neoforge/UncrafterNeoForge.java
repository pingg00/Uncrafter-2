package org.pingg.uncrafter_2.neoforge;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.pingg.uncrafter_2.ModContent;

/** NeoForge entry point. */
@Mod(ModContent.MOD_ID)
public class UncrafterNeoForge {
    public UncrafterNeoForge(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, NeoForgeConfig.SPEC);
        ModContent.init(new NeoForgeRegistrar(modBus), new NeoForgeConfig());
        modBus.addListener(this::addToCreativeTab);
    }

    private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModContent.UNCRAFTER_ITEM.get());
            event.accept(ModContent.UNCRAFTER_UPGRADED_ITEM.get());
        }
    }
}
