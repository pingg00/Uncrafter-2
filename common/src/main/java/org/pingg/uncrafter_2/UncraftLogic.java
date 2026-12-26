package org.pingg.uncrafter_2;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds the recipes an item can be uncrafted with.
 * Every recipe that makes the item becomes one variant the player can choose from.
 */
public final class UncraftLogic {
    private UncraftLogic() {}

    public enum Reason { NONE, NOT_PLAIN, DAMAGED, BLACKLISTED, NO_RECIPE, NEED_MORE, BAD_INGREDIENT, REMAINDER, LOOP }

    /** Collects why an item could not be uncrafted, so the screen can explain it. */
    public static final class Trace {
        private Reason reason = Reason.NO_RECIPE;
        private int needMin;

        void reject(Reason r) {
            reason = r;
        }

        void fail(Reason r) {
            if (r.ordinal() > reason.ordinal()) reason = r;
        }

        void needMore(int count) {
            fail(Reason.NEED_MORE);
            if (needMin == 0 || count < needMin) needMin = count;
        }

        public Reason reason() {
            return reason;
        }

        public int needMin() {
            return needMin;
        }
    }

    public record Result(ResourceLocation recipe, ItemStack source, int consume, List<ItemStack> grid) {
        int ingredientCount() {
            return (int) grid.stream().filter(s -> !s.isEmpty()).count();
        }
    }

    public record Entry(ItemStack input, List<List<ItemStack>> grid) {}

    private static Map<Item, List<RecipeHolder<?>>> recipesByResult(Level level) {
        List<RecipeHolder<?>> all = new ArrayList<>(level.getRecipeManager().getRecipes());
        all.sort(Comparator.comparing(RecipeHolder::id));

        Map<Item, List<RecipeHolder<?>>> out = new LinkedHashMap<>();
        for (RecipeHolder<?> holder : all) {
            Recipe<?> recipe = holder.value();
            if (recipe.isSpecial() || recipe.getType() != RecipeType.CRAFTING) continue;
            Item result = recipe.getResultItem(level.registryAccess()).getItem();
            out.computeIfAbsent(result, k -> new ArrayList<>()).add(holder);
        }
        return out;
    }

    public static List<Result> find(Level level, ItemStack stack, int maxTakes, Trace trace) {
        if (stack.isEmpty()) return List.of();
        return find(level, stack, maxTakes, recipesByResult(level), trace);
    }

    /** One JEI entry per uncraftable recipe; slots with several materials cycle through them. */
    public static List<Entry> entries(Level level) {
        Map<Item, List<RecipeHolder<?>>> recipes = recipesByResult(level);
        List<Entry> out = new ArrayList<>();
        for (Item item : recipes.keySet()) {
            ItemStack probe = new ItemStack(item, item.getDefaultMaxStackSize());
            Map<ResourceLocation, List<Result>> byRecipe = new LinkedHashMap<>();
            for (Result result : find(level, probe, 1, recipes, new Trace())) {
                byRecipe.computeIfAbsent(result.recipe(), k -> new ArrayList<>()).add(result);
            }
            for (List<Result> variants : byRecipe.values()) {
                List<List<ItemStack>> grid = new ArrayList<>();
                for (int i = 0; i < 9; i++) {
                    List<ItemStack> options = new ArrayList<>();
                    for (Result variant : variants) {
                        ItemStack s = variant.grid().get(i);
                        if (!s.isEmpty() && options.stream().noneMatch(o -> ItemStack.isSameItemSameComponents(o, s))) options.add(s);
                    }
                    grid.add(options);
                }
                out.add(new Entry(new ItemStack(item, variants.get(0).consume()), grid));
            }
        }
        return out;
    }

    private static List<Result> find(Level level, ItemStack stack, int maxTakes,
                                     Map<Item, List<RecipeHolder<?>>> recipes, Trace t) {
        if (stack.isEmpty()) return List.of();

        if (hasExtraData(stack)) {
            t.reject(Reason.NOT_PLAIN);
            return List.of();
        }
        if (stack.isDamaged() && !ModContent.config().allowDamagedItems()) {
            t.reject(Reason.DAMAGED);
            return List.of();
        }

        Item item = stack.getItem();
        if (ModContent.config().blacklist().contains(BuiltInRegistries.ITEM.getKey(item).toString())) {
            t.reject(Reason.BLACKLISTED);
            return List.of();
        }

        List<RecipeHolder<?>> sameResult = recipes.getOrDefault(item, List.of());
        List<Result> results = new ArrayList<>();
        for (RecipeHolder<?> holder : sameResult) {
            Recipe<?> recipe = holder.value();
            ItemStack out = recipe.getResultItem(level.registryAccess());

            if (hasExtraData(out)) {
                t.fail(Reason.NO_RECIPE);
                continue;
            }
            int consume = out.getCount();
            if (consume < 1) continue;
            if (consume > stack.getMaxStackSize()) {
                t.fail(Reason.NO_RECIPE);
                continue;
            }
            if (consume > stack.getCount()) {
                t.needMore(consume);
                continue;
            }
            if ((consume > 1 && isUnpacking(recipe, item, recipes)) || isRecolor(recipe, out)) {
                t.fail(Reason.NO_RECIPE);
                continue;
            }

            for (List<ItemStack> layout : layouts(recipe, out, t)) {
                List<ItemStack> grid = stack.isDamaged() ? scaleByDurability(layout, stack) : layout;
                if (allowsDuplication(grid, consume, maxTakes, sameResult, level)) {
                    t.fail(Reason.LOOP);
                    continue;
                }
                if (results.stream().anyMatch(r -> sameGrid(r.grid(), grid))) continue;
                results.add(new Result(holder.id(), stack.copyWithCount(1), consume, grid));
            }
        }
        results.sort(Comparator.comparingDouble(r -> r.ingredientCount() / (double) r.consume()));
        return results;
    }

    /**
     * Recipes that split one thing into many (iron block -> 9 ingots, log -> 4 planks)
     * would glue the pieces back together, so they are never reversed.
     */
    private static boolean isUnpacking(Recipe<?> recipe, Item item, Map<Item, List<RecipeHolder<?>>> recipes) {
        List<Ingredient> ingredients = recipe.getIngredients().stream().filter(i -> !i.isEmpty()).toList();
        if (ingredients.size() == 1) return true;

        ItemStack piece = new ItemStack(item);
        for (Ingredient ingredient : ingredients) {
            for (ItemStack source : ingredient.getItems()) {
                for (RecipeHolder<?> holder : recipes.getOrDefault(source.getItem(), List.of())) {
                    List<Ingredient> needed = holder.value().getIngredients().stream().filter(i -> !i.isEmpty()).toList();
                    if (!needed.isEmpty() && needed.stream().allMatch(i -> i.test(piece))) return true;
                }
            }
        }
        return false;
    }

    /** Recipes that only recolor an item (any bed + dye -> white bed) are never reversed. */
    private static boolean isRecolor(Recipe<?> recipe, ItemStack out) {
        String kind = kindOf(out.getItem());
        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] options = ingredient.getItems();
            if (options.length < 2) continue;
            for (ItemStack option : options) {
                if (option.getItem() != out.getItem() && kindOf(option.getItem()).equals(kind)) return true;
            }
        }
        return false;
    }

    private static String kindOf(Item item) {
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        return path.substring(path.lastIndexOf('_') + 1);
    }

    private static boolean sameGrid(List<ItemStack> a, List<ItemStack> b) {
        for (int i = 0; i < a.size(); i++) {
            if (!ItemStack.isSameItemSameComponents(a.get(i), b.get(i))) return false;
        }
        return true;
    }

    /** Items with data besides damage (names, enchantments, stored items) are never uncrafted. */
    private static boolean hasExtraData(ItemStack stack) {
        for (var entry : stack.getComponentsPatch().entrySet()) {
            DataComponentType<?> type = entry.getKey();
            if (type != DataComponents.DAMAGE && type != DataComponents.REPAIR_COST) return true;
        }
        return false;
    }

    /**
     * Places the recipe on a 3x3 grid. The ingredient that fills the most slots and accepts several
     * items (any stone, any planks) gives one layout per item; every other ingredient uses its first item.
     */
    private static List<List<ItemStack>> layouts(Recipe<?> recipe, ItemStack out, Trace t) {
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        boolean shaped = recipe instanceof ShapedRecipe;
        int width = shaped ? ((ShapedRecipe) recipe).getWidth() : 3;
        if ((shaped && (width > 3 || ((ShapedRecipe) recipe).getHeight() > 3)) || (!shaped && ingredients.size() > 9)) {
            t.fail(Reason.NO_RECIPE);
            return List.of();
        }

        List<List<ItemStack>> slotOptions = new ArrayList<>();
        for (int i = 0; i < 9; i++) slotOptions.add(List.of());
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            if (ingredient.isEmpty()) continue;
            List<ItemStack> options = usableItems(ingredient, out, t);
            if (options.isEmpty()) return List.of();
            int slot = shaped ? (i / width) * 3 + (i % width) : i;
            if (slot >= 9) return List.of();
            slotOptions.set(slot, options);
        }
        if (slotOptions.stream().allMatch(List::isEmpty)) {
            t.fail(Reason.NO_RECIPE);
            return List.of();
        }

        List<ItemStack> main = List.of();
        int mainSlots = 0;
        for (List<ItemStack> options : slotOptions) {
            if (options.size() < 2) continue;
            int slots = (int) slotOptions.stream().filter(o -> sameItems(o, options)).count();
            if (slots > mainSlots) {
                main = options;
                mainSlots = slots;
            }
        }

        List<List<ItemStack>> layouts = new ArrayList<>();
        int variants = ModContent.config().allowMaterialChoice() ? Math.max(1, main.size()) : 1;
        for (int v = 0; v < variants; v++) {
            List<ItemStack> grid = new ArrayList<>();
            for (List<ItemStack> options : slotOptions) {
                if (options.isEmpty()) grid.add(ItemStack.EMPTY);
                else grid.add((sameItems(options, main) ? options.get(v) : options.get(0)).copyWithCount(1));
            }
            layouts.add(grid);
        }
        return layouts;
    }

    private static boolean sameItems(List<ItemStack> a, List<ItemStack> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (a.get(i).getItem() != b.get(i).getItem()) return false;
        return true;
    }

    private static List<ItemStack> usableItems(Ingredient ingredient, ItemStack out, Trace t) {
        int seen = 0, isResult = 0, hasData = 0, hasRemainder = 0;
        List<ItemStack> usable = new ArrayList<>();

        for (ItemStack option : ingredient.getItems()) {
            if (option.isEmpty()) continue;
            seen++;
            if (option.getItem() == out.getItem()) {
                isResult++;
            } else if (hasExtraData(option)) {
                hasData++;
            } else if (option.getItem().hasCraftingRemainingItem()) {
                hasRemainder++;
            } else if (usable.stream().noneMatch(u -> u.getItem() == option.getItem())) {
                usable.add(option);
            }
        }
        if (usable.isEmpty()) {
            boolean onlyRemainder = seen > 0 && hasRemainder > 0 && hasData == 0 && isResult == 0;
            t.fail(onlyRemainder ? Reason.REMAINDER : Reason.BAD_INGREDIENT);
        }
        return usable;
    }

    /** Damaged items give back fewer ingredients, in proportion to the durability left. */
    private static List<ItemStack> scaleByDurability(List<ItemStack> grid, ItemStack stack) {
        float left = 1f - stack.getDamageValue() / (float) stack.getMaxDamage();
        int total = (int) grid.stream().filter(s -> !s.isEmpty()).count();
        int keep = Math.max(1, (int) Math.floor(total * left));
        List<ItemStack> out = new ArrayList<>();
        int kept = 0;
        for (ItemStack s : grid) {
            if (!s.isEmpty() && kept < keep) {
                out.add(s);
                kept++;
            } else {
                out.add(ItemStack.EMPTY);
            }
        }
        return out;
    }

    /**
     * True when the ingredients a player may take from this grid can craft
     * more of the item than the uncraft consumed, with any recipe of the item.
     */
    private static boolean allowsDuplication(List<ItemStack> grid, int consume, int maxTakes,
                                             List<RecipeHolder<?>> sameResult, Level level) {
        List<ItemStack> taken = grid.stream().filter(s -> !s.isEmpty()).toList();
        for (RecipeHolder<?> holder : sameResult) {
            Recipe<?> recipe = holder.value();
            if (recipe.getResultItem(level.registryAccess()).getCount() <= consume) continue;
            List<Ingredient> needed = recipe.getIngredients().stream().filter(i -> !i.isEmpty()).toList();
            if (!needed.isEmpty() && needed.size() <= maxTakes && canAssemble(needed, taken, new boolean[taken.size()], 0)) {
                return true;
            }
        }
        return false;
    }

    private static boolean canAssemble(List<Ingredient> needed, List<ItemStack> pool, boolean[] used, int index) {
        if (index == needed.size()) return true;
        for (int i = 0; i < pool.size(); i++) {
            if (used[i] || !needed.get(index).test(pool.get(i))) continue;
            used[i] = true;
            if (canAssemble(needed, pool, used, index + 1)) return true;
            used[i] = false;
        }
        return false;
    }
}
