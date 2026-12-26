package org.pingg.uncrafter_2.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.pingg.uncrafter_2.ModContent;
import org.pingg.uncrafter_2.UnCrafterMenu;
import org.pingg.uncrafter_2.UncraftLogic;
import org.pingg.uncrafter_2.client.UnCrafterScreen;

import java.util.List;

@JeiPlugin
public class UncrafterJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ModContent.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new UncraftingCategory(registration.getJeiHelpers()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Level level = Minecraft.getInstance().level;
        if (level != null) registration.addRecipes(UncraftingCategory.TYPE, UncraftLogic.entries(level));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModContent.UNCRAFTER_ITEM.get()), UncraftingCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModContent.UNCRAFTER_UPGRADED_ITEM.get()), UncraftingCategory.TYPE);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(UnCrafterScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(UnCrafterScreen screen) {
                return List.of(new Rect2i(screen.panelLeft(), screen.panelTop(), UnCrafterMenu.PANEL_W, UnCrafterMenu.PANEL_H));
            }
        });
    }
}
