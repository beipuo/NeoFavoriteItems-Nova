package mycraft.yuyears.neofavoriteitems.application;

import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import mycraft.yuyears.neofavoriteitems.common.util.ReflectionHelper;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** Common policy boundary used by small, optional third-party compatibility hooks. */
public final class ExternalInventoryGuard {
    private ExternalInventoryGuard() {}

    public static MutationDecision beforeMutation(InventoryMutationContext context) {
        if (context == null || context.player() == null || context.inventoryIndex() < 0
            || context.inventoryIndex() >= context.player().inventory.getSizeInventory()) {
            return MutationDecision.ALLOW;
        }
        InventoryPlayer inventory = context.player().inventory;
        boolean denied = context.direction() == InventoryMutationContext.Direction.EXTRACT
            ? ServerFavoriteService.shouldPreventInventoryRemove(inventory, context.inventoryIndex())
            : ServerFavoriteService.shouldPreventInventoryReceive(inventory, context.inventoryIndex(), context.stack());
        return denied ? MutationDecision.DENY : MutationDecision.ALLOW;
    }

    public static boolean isFavoriteSlot(EntityPlayer player, int inventoryIndex) {
        if (player == null || inventoryIndex < 0 || inventoryIndex >= player.inventory.getSizeInventory()) return false;
        if (player.world.isRemote) FavoritesManager.getStateService().useClientState();
        else FavoritesManager.getStateService().setPlayer(player.getUniqueID());
        return FavoritesManager.getInstance().isSlotFavorite(inventoryIndex);
    }

    public static boolean deniesMoveRegionTarget(EntityPlayerMP player, Container menu, ItemStack incoming) {
        if (player == null || menu == null || incoming == null || incoming.isEmpty()) return false;
        for (Slot slot : menu.inventorySlots) {
            if (slot.inventory != player.inventory || !canReceive(slot, incoming)) continue;
            InventoryMutationContext context = new InventoryMutationContext(
                player, slot.getSlotIndex(), incoming,
                InventoryMutationContext.Direction.INSERT,
                InventoryMutationContext.Source.EXTERNAL_TRANSFER
            );
            if (beforeMutation(context) == MutationDecision.DENY) return true;
        }
        return false;
    }

    public static ItemStack externalKeyStack(Object key) {
        if (key == null) return ItemStack.EMPTY;
        ItemStack stack = ReflectionHelper.invokeMethod(key, "toStack", ItemStack.class);
        if (stack == null) stack = ReflectionHelper.invokeMethod(key, "getReadOnlyStack", ItemStack.class);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    private static boolean canReceive(Slot slot, ItemStack incoming) {
        ItemStack current = slot.getStack();
        return current.isEmpty() || net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(current, incoming)
            && current.getCount() < slot.getItemStackLimit(current);
    }
}
