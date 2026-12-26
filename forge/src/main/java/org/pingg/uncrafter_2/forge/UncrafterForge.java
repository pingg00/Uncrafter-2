package org.pingg.uncrafter_2.forge;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.pingg.uncrafter_2.ModContent;
import org.pingg.uncrafter_2.platform.PropertiesConfig;

/** Forge entry point. */
@Mod(ModContent.MOD_ID)
public class UncrafterForge {
    public UncrafterForge(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        PropertiesConfig config = new PropertiesConfig(FMLPaths.CONFIGDIR.get().resolve(ModContent.MOD_ID + ".properties"));
        ModContent.init(new ForgeRegistrar(modBus), config);

        modBus.addListener(this::addToCreativeTab);
        if (FMLEnvironment.dist == Dist.CLIENT) modBus.addListener(UncrafterForgeClient::setup);
    }

    private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModContent.UNCRAFTER_ITEM.get());
            event.accept(ModContent.UNCRAFTER_UPGRADED_ITEM.get());
        }
    }
}
