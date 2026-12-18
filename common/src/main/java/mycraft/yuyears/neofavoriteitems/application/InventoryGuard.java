package mycraft.yuyears.neofavoriteitems.application;

import java.util.function.Supplier;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import mycraft.yuyears.neofavoriteitems.ServerConfigAccess;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.integration.PlayerSlots;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Carries the original operation down to Slot, InventoryPlayer and Forge handlers.
 * A permitted drop, for example, must not be rejected as an unrelated quick move
 * by decrStackSize after the player has already initiated the toss.
 */
public final class InventoryGuard {
    private record Operation(EntityPlayer player, InteractionType type) {}
    private static final ThreadLocal<Operation> OPERATION = new ThreadLocal<>();

    private InventoryGuard() {}

    public static boolean select(EntityPlayer player) {
        if (player == null || player.world == null) return false;
        if (player.world.isRemote) {
            if (NeoFavoriteItemsMod.proxy == null || !NeoFavoriteItemsMod.proxy.isLocalPlayer(player)) return false;
            FavoritesManager.getInstance().useClientState();
        } else {
            if (!ServerFavoriteService.active(player)) return false;
            FavoritesManager.getInstance().setPlayer(player.getUniqueID());
        }
        return !ScopedPlayerOperationService.isInventoryGuardBypassed(player.getUniqueID());
    }

    public static boolean bypass(EntityPlayer player) {
        return player.world.isRemote ? NeoFavoriteItemsMod.proxy.bypassHeld() : ServerFavoriteService.bypassHeld(player);
    }

    public static boolean denied(EntityPlayer player, int index, InteractionType type) {
        if (!LogicalSlotIndex.isValid(index) || !select(player)) return false;
        if (!FavoritesManager.getInstance().isSlotFavorite(index)) return false;
        boolean hasItem = !player.inventory.getStackInSlot(index).isEmpty();
        return InteractionGuardService.getInstance().evaluate(index, type, bypass(player), hasItem).denied();
    }

    public static boolean external(InventoryPlayer inventory, int index) {
        return inventory != null && denied(inventory.player, index, InteractionType.QUICK_MOVE);
    }

    public static boolean blocked(Slot slot, InteractionType fallback) {
        PlayerSlots resolved = PlayerSlots.resolve(slot);
        return resolved != null && blocked(resolved.inventory(), resolved.index(), fallback);
    }

    public static boolean blocked(InventoryPlayer inventory, int index, InteractionType fallback) {
        if (inventory == null || inventory.player == null || !LogicalSlotIndex.isValid(index)) return false;
        EntityPlayer owner = inventory.player;
        Operation operation = OPERATION.get();
        boolean scoped = operation != null && operation.player == owner;
        // Slot updates from SPacketSetSlot and SPacketWindowItems are authoritative.
        if (!scoped && owner.world.isRemote) return false;
        return denied(owner, index, scoped ? operation.type : fallback);
    }

    public static boolean cancelWrite(InventoryPlayer inventory, int index, ItemStack incoming, boolean canReroute) {
        if (!blocked(inventory, index, InteractionType.QUICK_MOVE)) return false;
        ItemStack previous = inventory.getStackInSlot(index);
        if (previous == incoming || ItemStack.areItemStacksEqual(previous, incoming)) return false;
        if (canReroute && OPERATION.get() == null && previous.isEmpty() && !incoming.isEmpty()
            && index == inventory.currentItem && !inventory.player.world.isRemote) {
            reroute(inventory, incoming);
        }
        return true;
    }

    private static void reroute(InventoryPlayer inventory, ItemStack incoming) {
        int target = LockedEmptySlotFallback.findEmptyUnlockedFallbackSlot(
            i -> inventory.getStackInSlot(i).isEmpty(), i -> FavoritesManager.getInstance().isSlotFavorite(i));
        ItemStack copy = incoming.copy();
        if (target >= 0) {
            inventory.setInventorySlotContents(target, copy);
            inventory.markDirty();
            incoming.setCount(0);
        } else if (inventory.player.dropItem(copy, false, false) != null) {
            incoming.setCount(0);
        }
    }

    public static boolean cancelSwap(EntityPlayer player, int clicked, int partner, boolean clickedOccupied) {
        if (!select(player) || clicked == partner || !LogicalSlotIndex.isValid(partner)) return false;
        return InteractionGuardService.getInstance().shouldCancelSwap(clicked, clickedOccupied, partner,
            !player.inventory.getStackInSlot(partner).isEmpty(), bypass(player));
    }

    public static boolean cancelClick(Container menu, int slotId, int button, ClickType click, EntityPlayer player) {
        if (menu == null || slotId < 0 || slotId >= menu.inventorySlots.size() || !select(player)) return false;
        Slot slot = menu.inventorySlots.get(slotId);
        int index = PlayerSlots.indexOf(slot, player);
        if (click == ClickType.SWAP) {
            return (button >= 0 && button <= 8 || button == 40)
                && cancelSwap(player, index, button, slot.getHasStack());
        }
        if (denied(player, index, type(click))) return true;
        // The vanilla personal container auto-equips armor and shields before trying the other row.
        if (click == ClickType.QUICK_MOVE && menu instanceof ContainerPlayer && index >= 0
            && index < 36 && slot.getHasStack()) {
            EntityEquipmentSlot equipment = EntityLiving.getSlotForItemStack(slot.getStack());
            int target = equipment == EntityEquipmentSlot.OFFHAND ? 40
                : equipment.getSlotType() == EntityEquipmentSlot.Type.ARMOR ? 36 + equipment.getIndex() : -1;
            return target >= 0 && player.inventory.getStackInSlot(target).isEmpty()
                && denied(player, target, InteractionType.QUICK_MOVE);
        }
        return false;
    }

    private static InteractionType type(ClickType click) {
        return switch (click) {
            case QUICK_MOVE -> InteractionType.QUICK_MOVE;
            case QUICK_CRAFT -> InteractionType.DRAG;
            case SWAP -> InteractionType.SWAP;
            case THROW -> InteractionType.DROP;
            case CLONE, PICKUP_ALL, PICKUP -> InteractionType.CLICK;
        };
    }

    public static <T> T during(EntityPlayer player, InteractionType type, Supplier<T> action) {
        Operation previous = OPERATION.get();
        OPERATION.set(new Operation(player, type));
        try {
            return action.get();
        } finally {
            if (previous == null) OPERATION.remove();
            else OPERATION.set(previous);
        }
    }

    public static ItemStack click(Container menu, int slotId, int button, ClickType click, EntityPlayer player,
                                  Supplier<ItemStack> original) {
        Operation current = OPERATION.get();
        if (current != null && current.player == player || !select(player)) return original.get();
        if (cancelClick(menu, slotId, button, click, player)) {
            if (player instanceof EntityPlayerMP serverPlayer) ServerFavoriteService.correct(serverPlayer);
            return ItemStack.EMPTY;
        }
        var movement = FavoriteMovement.before(player, menu, slotId, click);
        ItemStack result = during(player, type(click), original);
        if (movement != null) movement.after(player);
        return result;
    }

    /** Preserve vanilla priority and Forge capabilities when skipping a full or protected merge candidate. */
    public static int stackTarget(InventoryPlayer inventory, ItemStack incoming, int first) {
        if (first < 0 || !blocked(inventory, first, InteractionType.QUICK_MOVE)) return first;
        for (int order = -2; order < inventory.mainInventory.size(); order++) {
            int i = order == -2 ? inventory.currentItem : order == -1 ? 40 : order;
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty() && stack.isStackable()
                && stack.getCount() < Math.min(stack.getMaxStackSize(), inventory.getInventoryStackLimit())
                && ItemHandlerHelper.canItemStacksStack(stack, incoming)
                && !blocked(inventory, i, InteractionType.QUICK_MOVE)) return i;
        }
        return -1;
    }

    public static int emptyTarget(InventoryPlayer inventory, int first) {
        if (first < 0 || !blocked(inventory, first, InteractionType.QUICK_MOVE)) return first;
        for (int i = first + 1; i < inventory.mainInventory.size(); i++) {
            if (inventory.mainInventory.get(i).isEmpty() && !blocked(inventory, i, InteractionType.QUICK_MOVE)) return i;
        }
        return -1;
    }
}
