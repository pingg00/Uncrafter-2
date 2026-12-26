package org.pingg.uncrafter_2.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.CreativeModeTabs;
import org.pingg.uncrafter_2.ModContent;
import org.pingg.uncrafter_2.platform.PropertiesConfig;

/** Fabric entry point. */
public class UncrafterFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        PropertiesConfig config = new PropertiesConfig(
                FabricLoader.getInstance().getConfigDir().resolve(ModContent.MOD_ID + ".properties"));
        ModContent.init(new FabricRegistrar(), config);

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> {
            entries.accept(ModContent.UNCRAFTER_ITEM.get());
            entries.accept(ModContent.UNCRAFTER_UPGRADED_ITEM.get());
        });
    }
}
