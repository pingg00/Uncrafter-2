package org.pingg.uncrafter_2;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import org.pingg.uncrafter_2.platform.Registrar;
import org.pingg.uncrafter_2.platform.UncrafterConfig;

import java.util.function.Supplier;

/** Blocks, items and menus of the mod. Each loader calls {@link #init} once at startup. */
public final class ModContent {
    public static final String MOD_ID = "uncrafter_2";

    private static final SoundType METAL_ANVIL = new SoundType(1.0f, 1.2f,
            SoundEvents.ANVIL_BREAK, SoundEvents.METAL_STEP, SoundEvents.ANVIL_PLACE,
            SoundEvents.METAL_HIT, SoundEvents.METAL_FALL);
    private static final SoundType METAL_ANVIL_HEAVY = new SoundType(1.0f, 1.0f,
            SoundEvents.ANVIL_BREAK, SoundEvents.METAL_STEP, SoundEvents.ANVIL_PLACE,
            SoundEvents.METAL_HIT, SoundEvents.METAL_FALL);

    public static Supplier<UnCrafterBlock> UNCRAFTER_BLOCK;
    public static Supplier<UpgradedUnCrafterBlock> UNCRAFTER_UPGRADED_BLOCK;
    public static Supplier<UnCrafterBlockItem> UNCRAFTER_ITEM;
    public static Supplier<UnCrafterBlockItem> UNCRAFTER_UPGRADED_ITEM;
    public static Supplier<MenuType<UnCrafterMenu>> UNCRAFTER_MENU;
    public static Supplier<MenuType<UnCrafterMenu>> UNCRAFTER_UPGRADED_MENU;

    private static UncrafterConfig config;

    private ModContent() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static BlockBehaviour.Properties block(String name) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(name)));
    }

    private static Item.Properties item(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name))).useBlockDescriptionPrefix();
    }

    public static UncrafterConfig config() {
        return config;
    }

    public static void init(Registrar registrar, UncrafterConfig loaderConfig) {
        config = loaderConfig;

        UNCRAFTER_BLOCK = registrar.register(Registries.BLOCK, "uncrafter", () -> new UnCrafterBlock(
                block("uncrafter").mapColor(MapColor.COLOR_ORANGE).strength(3.5f, 6.0f).sound(METAL_ANVIL)));
        UNCRAFTER_UPGRADED_BLOCK = registrar.register(Registries.BLOCK, "uncrafter_upgraded", () -> new UpgradedUnCrafterBlock(
                block("uncrafter_upgraded").mapColor(MapColor.COLOR_PURPLE).strength(5.0f, 6.0f).sound(METAL_ANVIL_HEAVY)));

        UNCRAFTER_ITEM = registrar.register(Registries.ITEM, "uncrafter",
                () -> new UnCrafterBlockItem(UNCRAFTER_BLOCK.get(), item("uncrafter"), 1));
        UNCRAFTER_UPGRADED_ITEM = registrar.register(Registries.ITEM, "uncrafter_upgraded",
                () -> new UnCrafterBlockItem(UNCRAFTER_UPGRADED_BLOCK.get(), item("uncrafter_upgraded"), 3));

        UNCRAFTER_MENU = registrar.register(Registries.MENU, "uncrafter", () -> new MenuType<>(
                (id, inv) -> new UnCrafterMenu(UNCRAFTER_MENU.get(), id, inv, ContainerLevelAccess.NULL, 1),
                FeatureFlags.VANILLA_SET));
        UNCRAFTER_UPGRADED_MENU = registrar.register(Registries.MENU, "uncrafter_upgraded", () -> new MenuType<>(
                (id, inv) -> new UnCrafterMenu(UNCRAFTER_UPGRADED_MENU.get(), id, inv, ContainerLevelAccess.NULL, 3),
                FeatureFlags.VANILLA_SET));
    }
}
