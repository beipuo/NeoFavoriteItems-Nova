package mycraft.yuyears.neofavoriteitems.application;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig.SlotMoveBehavior;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import mycraft.yuyears.neofavoriteitems.ServerConfigAccess;
import mycraft.yuyears.neofavoriteitems.integration.PlayerSlots;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

/** Tracks actual changes only. A rejected click or a split that leaves the source intact cannot move its lock. */
public final class FavoriteMovement {
    private static final Set<EntityPlayer> CURSOR = Collections.synchronizedSet(
        Collections.newSetFromMap(new WeakHashMap<>()));
    private static final FavoritesManager FAVORITES = FavoritesManager.getInstance();
    private final ItemStack[] before = new ItemStack[41];
    private final ItemStack carried;
    private final int clicked;
    private final Set<Integer> locked;

    private FavoriteMovement(EntityPlayer player, int clicked) {
        this.clicked = clicked;
        locked = FAVORITES.getFavoriteSlots();
        carried = player.inventory.getItemStack().copy();
        for (int i = 0; i < before.length; i++) before[i] = player.inventory.getStackInSlot(i).copy();
    }

    public static FavoriteMovement before(EntityPlayer player, Container menu, int slot, ClickType click) {
        if (click == ClickType.CLONE || !InventoryGuard.select(player)
            || player.world.isRemote && !NeoFavoriteItemsMod.proxy.localPersistence()
            || ServerConfigAccess.rules().slotBehavior.moveBehavior != SlotMoveBehavior.FOLLOW_ITEM) return null;
        if (!CURSOR.contains(player) && FAVORITES.getFavoriteSlots().isEmpty()) return null;
        int index = menu != null && slot >= 0 && slot < menu.inventorySlots.size()
            ? PlayerSlots.indexOf(menu.inventorySlots.get(slot), player) : -1;
        return new FavoriteMovement(player, index);
    }

    public static void clear(EntityPlayer player) { CURSOR.remove(player); }

    public static boolean unlockEmpty(EntityPlayer player) {
        if (!InventoryGuard.select(player)) return false;
        boolean changed = false;
        for (int i : FAVORITES.getFavoriteSlots()) {
            if (player.inventory.getStackInSlot(i).isEmpty()) {
                FAVORITES.setSlotFavorite(i, false);
                changed = true;
            }
        }
        return changed;
    }

    public void after(EntityPlayer player) {
        if (!InventoryGuard.select(player)) return;
        ItemStack cursor = player.inventory.getItemStack();
        boolean wasCarried = CURSOR.remove(player);
        boolean stillCarried = wasCarried && same(carried, cursor);
        Set<Integer> moved = new java.util.HashSet<>(locked);
        for (int i : locked) {
            ItemStack stack = before[i];
            if (stack.isEmpty() || same(stack, player.inventory.getStackInSlot(i))) continue;
            moved.remove(i);
        }
        for (int i : locked) {
            ItemStack stack = before[i];
            if (stack.isEmpty() || same(stack, player.inventory.getStackInSlot(i))) continue;
            int target = destination(player, stack);
            if (target >= 0) moved.add(target);
            else if (i == clicked && same(stack, cursor)) stillCarried = true;
        }
        if (wasCarried && !stillCarried) {
            int target = destination(player, carried);
            if (target >= 0) moved.add(target);
        }
        if (stillCarried) CURSOR.add(player);
        if (!locked.equals(moved)) {
            for (int i : locked) if (!moved.contains(i)) FAVORITES.setSlotFavorite(i, false);
            for (int i : moved) if (!locked.contains(i)) FAVORITES.setSlotFavorite(i, true);
            if (player instanceof EntityPlayerMP server) ServerFavoriteService.markFavoriteStateChanged(server, "move");
        }
    }

    private int destination(EntityPlayer player, ItemStack source) {
        for (int i = 0; i < before.length; i++) {
            ItemStack now = player.inventory.getStackInSlot(i);
            if (same(source, now) && (!same(before[i], now) || now.getCount() > before[i].getCount())) return i;
        }
        return -1;
    }

    private static boolean same(ItemStack left, ItemStack right) {
        return !left.isEmpty() && !right.isEmpty() && ItemHandlerHelper.canItemStacksStack(left, right);
    }
}
