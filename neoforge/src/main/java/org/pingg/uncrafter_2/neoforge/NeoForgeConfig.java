package org.pingg.uncrafter_2.neoforge;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.pingg.uncrafter_2.platform.UncrafterConfig;

import java.util.List;

/** Common config file of the mod, stored by NeoForge. */
public final class NeoForgeConfig implements UncrafterConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.IntValue XP_LEVELS = BUILDER
            .comment("Experience levels one uncraft costs, in every Uncrafter. 0 = free.")
            .defineInRange("uncrafterXpLevels", 0, 0, 100);

    private static final ModConfigSpec.IntValue LOSS_PERCENT = BUILDER
            .comment("Chance in percent that a taken ingredient is lost. 0 = never.")
            .defineInRange("ingredientLossPercent", 0, 0, 100);

    private static final ModConfigSpec.BooleanValue ALLOW_DAMAGED = BUILDER
            .comment("Allow uncrafting damaged tools and armor. The ingredient count shrinks with the remaining durability.")
            .define("allowDamagedItems", true);

    private static final ModConfigSpec.BooleanValue MATERIAL_CHOICE = BUILDER
            .comment("Let players choose the material when a recipe accepts several items,",
                    "for example any planks for a shield or any stone for a furnace.",
                    "When false, the first item of the ingredient is always given back.")
            .define("allowMaterialChoice", true);

    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST = BUILDER
            .comment("Item ids that can never be uncrafted, for example [\"minecraft:tnt\"].")
            .defineListAllowEmpty("blacklist", List.of(), () -> "minecraft:air",
                    o -> o instanceof String s && ResourceLocation.tryParse(s) != null);

    public static final ModConfigSpec SPEC = BUILDER.build();

    @Override
    public int xpLevels() {
        return XP_LEVELS.get();
    }

    @Override
    public int lossPercent() {
        return LOSS_PERCENT.get();
    }

    @Override
    public boolean allowDamagedItems() {
        return ALLOW_DAMAGED.get();
    }

    @Override
    public boolean allowMaterialChoice() {
        return MATERIAL_CHOICE.get();
    }

    @Override
    public List<? extends String> blacklist() {
        return BLACKLIST.get();
    }
}
