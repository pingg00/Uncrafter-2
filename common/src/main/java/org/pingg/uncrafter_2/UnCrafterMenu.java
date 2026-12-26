package org.pingg.uncrafter_2;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Uncrafter menu: one input slot, a 3x3 preview of the ingredients and a side panel
 * with every recipe variant of the input item.
 * All decisions are made on the server; the client only sends clicks and button ids.
 */
public class UnCrafterMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 25, INPUT_Y = 38;
    public static final int GRID_X = 100, GRID_Y = 18;
    public static final int INV_Y = 94, HOTBAR_Y = 152;
    public static final int PANEL_X = -78, PANEL_W = 76, PANEL_H = 86;
    public static final int VARIANT_COLS = 3, VARIANT_ROWS = 4;

    public static final int BUTTON_SCROLL_UP = 1, BUTTON_SCROLL_DOWN = 2, BUTTON_SCROLL_TO = 1000;

    private static final int INPUT = 0;
    private static final int PREVIEW_START = 1, PREVIEW_END = 10;
    private static final int INV_START = 10, INV_END = 37, HOTBAR_END = 46;
    private static final int VARIANT_START = 46, VARIANT_END = VARIANT_START + VARIANT_COLS * VARIANT_ROWS;

    private final ContainerLevelAccess access;
    private final int maxTakes;
    private final Player owner;

    private final DataSlot takesLeft = DataSlot.standalone();
    private final DataSlot xpCost = DataSlot.standalone();
    private final DataSlot lossPercent = DataSlot.standalone();
    private final DataSlot failReason = DataSlot.standalone();
    private final DataSlot failArg = DataSlot.standalone();
    private final DataSlot selectedVariant = DataSlot.standalone();
    private final DataSlot variantCount = DataSlot.standalone();
    private final DataSlot scrollRow = DataSlot.standalone();

    private final SimpleContainer input = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            UnCrafterMenu.this.slotsChanged(this);
        }
    };
    private final SimpleContainer preview = new SimpleContainer(9) {
        @Override
        public void setChanged() {}
    };
    private final SimpleContainer variantIcons = new SimpleContainer(VARIANT_COLS * VARIANT_ROWS) {
        @Override
        public void setChanged() {}
    };

    private List<UncraftLogic.Result> variants = List.of();
    private List<ItemStack> variantTiles = List.of();
    private UncraftLogic.Result selected;
    private Item lastItem;

    public UnCrafterMenu(MenuType<?> type, int id, Inventory playerInv, ContainerLevelAccess access, int maxTakes) {
        super(type, id);
        this.access = access;
        this.maxTakes = maxTakes;
        this.owner = playerInv.player;
        addDataSlot(takesLeft);
        addDataSlot(xpCost);
        addDataSlot(lossPercent);
        addDataSlot(failReason);
        addDataSlot(failArg);
        addDataSlot(selectedVariant);
        addDataSlot(variantCount);
        addDataSlot(scrollRow);

        addSlot(new InputSlot(input, 0, INPUT_X, INPUT_Y));
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++)
                addSlot(new PreviewSlot(preview, c + r * 3, GRID_X + c * 18, GRID_Y + r * 18));
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(playerInv, c + r * 9 + 9, 8 + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++)
            addSlot(new Slot(playerInv, c, 8 + c * 18, HOTBAR_Y));
        for (int r = 0; r < VARIANT_ROWS; r++)
            for (int c = 0; c < VARIANT_COLS; c++)
                addSlot(new VariantSlot(variantIcons, c + r * VARIANT_COLS, PANEL_X + 8 + c * 18, 8 + r * 18));
    }

    public boolean isLocked() {
        return takesLeft.get() > 0;
    }

    public int getTakesLeft() {
        return takesLeft.get();
    }

    public int getXpCost() {
        return xpCost.get();
    }

    public int getLossPercent() {
        return lossPercent.get();
    }

    public UncraftLogic.Reason getFailReason() {
        UncraftLogic.Reason[] all = UncraftLogic.Reason.values();
        int i = failReason.get();
        return i > 0 && i < all.length ? all[i] : UncraftLogic.Reason.NONE;
    }

    public int getFailArg() {
        return failArg.get();
    }

    public int getSelectedVariant() {
        return selectedVariant.get();
    }

    public int getVariantCount() {
        return variantCount.get();
    }

    public int getScrollRow() {
        return scrollRow.get();
    }

    public int getMaxScrollRow() {
        return Math.max(0, Mth.positiveCeilDiv(variantCount.get(), VARIANT_COLS) - VARIANT_ROWS);
    }

    @Override
    public void broadcastChanges() {
        if (!owner.level().isClientSide()) {
            xpCost.set(ModContent.config().xpLevels());
            lossPercent.set(ModContent.config().lossPercent());
        }
        super.broadcastChanges();
    }

    @Override
    public void slotsChanged(Container container) {
        if (container == input && !isLocked()) refreshVariants();
        super.slotsChanged(container);
    }

    /** Rebuilds the variant list for the input item, keeping the player's choice for the same item. */
    private void refreshVariants() {
        access.execute((level, pos) -> {
            if (level.isClientSide()) return;
            ItemStack in = input.getItem(0);
            UncraftLogic.Trace trace = new UncraftLogic.Trace();
            boolean sameItem = !in.isEmpty() && in.getItem() == lastItem;
            if (!in.isEmpty()) lastItem = in.getItem();

            variants = UncraftLogic.find(level, in, maxTakes, trace);
            variantTiles = buildVariantTiles();
            if (!variants.isEmpty()) selectedVariant.set(sameItem ? Math.min(selectedVariant.get(), variants.size() - 1) : 0);
            variantCount.set(variants.size());
            scrollRow.set(Mth.clamp(sameItem ? scrollRow.get() : 0, 0, getMaxScrollRow()));
            selected = variants.isEmpty() ? null : variants.get(selectedVariant.get());

            boolean showReason = selected == null && !in.isEmpty();
            failReason.set(showReason ? trace.reason().ordinal() : 0);
            failArg.set(showReason ? trace.needMin() : 0);
            showSelected();
        });
    }

    private void showSelected() {
        for (int i = 0; i < 9; i++) {
            preview.setItem(i, selected == null ? ItemStack.EMPTY : selected.grid().get(i).copy());
        }
        showVariantPage();
    }

    private void showVariantPage() {
        int first = scrollRow.get() * VARIANT_COLS;
        for (int i = 0; i < variantIcons.getContainerSize(); i++) {
            int v = first + i;
            variantIcons.setItem(i, v < variantTiles.size() ? variantTiles.get(v).copy() : ItemStack.EMPTY);
        }
    }

    /**
     * Every variant is shown by its main material: the ingredient it uses most.
     * When that material is already shown by an earlier variant, the rarest ingredient is used instead.
     * The tooltip lists the whole recipe.
     */
    private List<ItemStack> buildVariantTiles() {
        List<ItemStack> tiles = new ArrayList<>();
        for (int v = 0; v < variants.size(); v++) {
            List<ItemStack> ingredients = countIngredients(variants.get(v));
            if (ingredients.isEmpty()) {
                tiles.add(ItemStack.EMPTY);
                continue;
            }
            ingredients.sort(Comparator.comparingInt((ItemStack s) -> -s.getCount()).thenComparingInt(this::variantsUsing));

            ItemStack icon = ingredients.get(0);
            if (hasTileFor(tiles, icon)) {
                for (ItemStack candidate : ingredients) {
                    if (hasTileFor(tiles, candidate)) continue;
                    if (hasTileFor(tiles, icon) || variantsUsing(candidate) < variantsUsing(icon)) icon = candidate;
                }
            }

            List<Component> lines = new ArrayList<>();
            for (ItemStack ingredient : ingredients) {
                lines.add(Component.literal(ingredient.getCount() + " × ").append(ingredient.getHoverName())
                        .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)));
            }
            ItemStack tile = icon.copyWithCount(1);
            tile.set(DataComponents.ITEM_NAME, Component.translatable("gui.uncrafter_2.recipe", v + 1));
            tile.set(DataComponents.LORE, new ItemLore(lines));
            tiles.add(tile);
        }
        return tiles;
    }

    private static boolean hasTileFor(List<ItemStack> tiles, ItemStack stack) {
        for (ItemStack tile : tiles) if (tile.getItem() == stack.getItem()) return true;
        return false;
    }

    private static List<ItemStack> countIngredients(UncraftLogic.Result result) {
        List<ItemStack> counted = new ArrayList<>();
        for (ItemStack s : result.grid()) {
            if (s.isEmpty()) continue;
            ItemStack same = null;
            for (ItemStack c : counted) if (ItemStack.isSameItemSameComponents(c, s)) same = c;
            if (same != null) same.grow(1); else counted.add(s.copyWithCount(1));
        }
        return counted;
    }

    private int variantsUsing(ItemStack stack) {
        int n = 0;
        for (UncraftLogic.Result v : variants) {
            if (v.grid().stream().anyMatch(s -> ItemStack.isSameItemSameComponents(s, stack))) n++;
        }
        return n;
    }

    private boolean selectVariant(int index) {
        if (isLocked() || index < 0 || index >= variants.size() || index == selectedVariant.get()) return false;
        selectedVariant.set(index);
        selected = variants.get(index);
        showSelected();
        return true;
    }

    private boolean scrollTo(int row) {
        int next = Mth.clamp(row, 0, getMaxScrollRow());
        if (next == scrollRow.get()) return false;
        scrollRow.set(next);
        showVariantPage();
        return true;
    }

    private int previewCount() {
        int n = 0;
        for (int i = 0; i < 9; i++) if (!preview.getItem(i).isEmpty()) n++;
        return n;
    }

    private void endSession() {
        takesLeft.set(0);
        selected = null;
        for (int i = 0; i < 9; i++) preview.setItem(i, ItemStack.EMPTY);
        refreshVariants();
    }

    /**
     * Pays for one ingredient. The first take of an uncraft consumes the input and the XP;
     * an Upgraded Uncrafter then stays locked until the remaining takes are used.
     */
    private boolean payForTake(int previewIndex) {
        UncraftLogic.Result current = selected;
        if (current == null) return false;

        if (!ItemStack.isSameItemSameComponents(preview.getItem(previewIndex), current.grid().get(previewIndex))) return false;

        if (isLocked()) {
            takesLeft.set(takesLeft.get() - 1);
            return true;
        }

        ItemStack in = input.getItem(0);
        if (in.isEmpty() || !ItemStack.isSameItemSameComponents(current.source(), in) || in.getCount() < current.consume()) {
            return false;
        }

        int cost = ModContent.config().xpLevels();
        boolean free = cost == 0 || owner.getAbilities().instabuild;
        if (!free && owner.experienceLevel < cost) {
            owner.displayClientMessage(Component.translatable("message.uncrafter_2.no_xp", cost), true);
            return false;
        }

        if (maxTakes > 1 && previewCount() > 1) takesLeft.set(maxTakes - 1);

        in.shrink(current.consume());
        if (in.isEmpty()) input.setItem(0, ItemStack.EMPTY);
        if (!free) owner.giveExperienceLevels(-cost);

        playUncraftEffects();
        award("first_uncraft");
        if (maxTakes > 1) award("upgraded_uncraft");
        return true;
    }

    private void finishTake(Slot slot) {
        slot.set(ItemStack.EMPTY);
        if (!isLocked() || previewCount() == 0) endSession();
    }

    private boolean hasInventoryRoom(ItemStack stack) {
        for (int i = INV_START; i < HOTBAR_END; i++) {
            ItemStack s = slots.get(i).getItem();
            if (s.isEmpty() || (ItemStack.isSameItemSameComponents(s, stack) && s.getCount() < s.getMaxStackSize())) {
                return true;
            }
        }
        return false;
    }

    /** Takes one ingredient from the preview. Where it goes is checked before anything is paid. */
    private boolean takeIngredient(int slotId, int button, ClickType type, Player player) {
        if (player != owner || !player.isAlive() || player.isSpectator() || !stillValid(player)) return false;

        Slot slot = slots.get(slotId);
        if (!slot.hasItem()) return false;
        ItemStack ingredient = slot.getItem().copyWithCount(1);

        Runnable give;
        switch (type) {
            case PICKUP -> {
                ItemStack carried = getCarried();
                boolean fits = carried.isEmpty() || (ItemStack.isSameItemSameComponents(carried, ingredient)
                        && carried.getCount() < carried.getMaxStackSize());
                if (!fits) return false;
                give = () -> {
                    if (carried.isEmpty()) setCarried(ingredient); else carried.grow(1);
                };
            }
            case QUICK_MOVE -> {
                if (!hasInventoryRoom(ingredient)) return false;
                give = () -> {
                    ItemStack rest = ingredient.copy();
                    moveItemStackTo(rest, INV_START, HOTBAR_END, true);
                    if (!rest.isEmpty()) player.drop(rest, false);
                };
            }
            case THROW -> give = () -> player.drop(ingredient, true);
            case SWAP -> {
                if (!(button >= 0 && button < 9) && button != 40) return false;
                Inventory inv = player.getInventory();
                if (!inv.getItem(button).isEmpty()) return false;
                give = () -> inv.setItem(button, ingredient);
            }
            default -> {
                return false;
            }
        }

        if (!payForTake(slotId - PREVIEW_START)) return false;
        if (owner.getRandom().nextInt(100) < ModContent.config().lossPercent()) playLossEffects(); else give.run();
        finishTake(slot);
        return true;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= VARIANT_START && slotId < VARIANT_END) {
            if (!player.level().isClientSide() && player == owner && clickType == ClickType.PICKUP) {
                selectVariant(scrollRow.get() * VARIANT_COLS + slotId - VARIANT_START);
            }
            return;
        }
        if (slotId >= PREVIEW_START && slotId < PREVIEW_END) {
            if (!player.level().isClientSide()) takeIngredient(slotId, button, clickType, player);
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (player != owner) return false;
        return switch (id) {
            case BUTTON_SCROLL_UP -> scrollTo(scrollRow.get() - 1);
            case BUTTON_SCROLL_DOWN -> scrollTo(scrollRow.get() + 1);
            default -> id >= BUTTON_SCROLL_TO && scrollTo(id - BUTTON_SCROLL_TO);
        };
    }

    private void award(String name) {
        if (!(owner instanceof ServerPlayer sp)) return;
        AdvancementHolder holder = sp.level().getServer().getAdvancements().get(ModContent.id(name));
        if (holder != null) sp.getAdvancements().award(holder, "uncraft");
    }

    private void playLossEffects() {
        owner.displayClientMessage(Component.translatable("message.uncrafter_2.lost"), true);
        access.execute((level, pos) -> {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 1.2f);
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.02);
            }
        });
    }

    private void playUncraftEffects() {
        access.execute((level, pos) -> {
            if (maxTakes > 1) {
                level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 0.8f);
                level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.3f, 1.2f);
                level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.5f, 1.2f);
            } else {
                level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, 1.0f);
                level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5f, 1.4f);
            }
            if (level instanceof ServerLevel sl) {
                double x = pos.getX() + 0.5, y = pos.getY() + 1.05, z = pos.getZ() + 0.5;
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 10, 0.25, 0.1, 0.25, 0.3);
                sl.sendParticles(ParticleTypes.CRIT, x, y, z, 6, 0.3, 0.1, 0.3, 0.4);
                if (maxTakes > 1) sl.sendParticles(ParticleTypes.END_ROD, x, y, z, 8, 0.25, 0.15, 0.25, 0.05);
            }
        });
    }

    private class InputSlot extends Slot {
        InputSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !isLocked();
        }
    }

    /** Shows an item that can never be picked up or replaced directly. */
    private static class PreviewSlot extends Slot {
        PreviewSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    private static class VariantSlot extends PreviewSlot {
        VariantSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean isActive() {
            return hasItem();
        }
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !(slot instanceof PreviewSlot) && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem() || slot instanceof PreviewSlot) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index == INPUT) {
            if (!moveItemStackTo(stack, INV_START, HOTBAR_END, true)) return ItemStack.EMPTY;
        } else if (isLocked() || !moveItemStackTo(stack, INPUT, INPUT + 1, false)) {
            if (index < INV_END) {
                if (!moveItemStackTo(stack, INV_END, HOTBAR_END, false)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, INV_START, INV_END, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide()) return;
        giveRemainingTakes(player);
        access.execute((level, pos) -> clearContainer(player, input));
    }

    /** Closing the menu in the middle of an uncraft hands out the takes that were already paid for. */
    private void giveRemainingTakes(Player player) {
        int left = takesLeft.get();
        takesLeft.set(0);
        boolean gone = !player.isAlive() || (player instanceof ServerPlayer sp && sp.hasDisconnected());

        for (int i = 0; i < 9 && left > 0; i++) {
            ItemStack s = preview.getItem(i);
            if (s.isEmpty()) continue;
            left--;
            preview.setItem(i, ItemStack.EMPTY);
            if (player.getRandom().nextInt(100) < ModContent.config().lossPercent()) continue;
            if (gone) player.drop(s, false); else player.getInventory().placeItemBackInInventory(s);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockState(pos).getBlock() instanceof UnCrafterBlock
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0, true);
    }
}
