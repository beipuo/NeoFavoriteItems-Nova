package mycraft.yuyears.neofavoriteitems.integration;

import java.util.Arrays;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/** A contiguous view for sorters that clear, merge and re-insert a complete range.
 * Keeping the projection fixed also makes the sorter's rollback use the same physical slots. */
public final class UnlockedHandler implements IItemHandler {
    private final IItemHandler delegate;
    private final int[] indices;

    private UnlockedHandler(IItemHandler delegate, int[] indices) {
        this.delegate = delegate;
        this.indices = indices;
    }

    public static IItemHandler project(IItemHandler handler, int from, int to) {
        if (from < 0 || to > handler.getSlots() || to <= from) return handler;
        int[] storage = null;
        int count = 0;
        for (int slot = from; slot < to; slot++) {
            PlayerSlots target = PlayerSlots.resolve(handler, slot);
            if (target != null && InventoryGuard.external(target.inventory(), target.index())) {
                if (storage == null) {
                    storage = new int[to - from];
                    for (int i = from; i < slot; i++) storage[count++] = i;
                }
            } else if (storage != null) {
                storage[count++] = slot;
            }
        }
        return storage == null ? handler : new UnlockedHandler(handler, Arrays.copyOf(storage, count));
    }

    @Override public int getSlots() { return indices.length; }
    @Override public int getSlotLimit(int slot) { return delegate.getSlotLimit(indices[slot]); }
    @Override public ItemStack getStackInSlot(int slot) { return delegate.getStackInSlot(indices[slot]); }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return delegate.isItemValid(indices[slot], stack); }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return delegate.insertItem(indices[slot], stack, simulate);
    }
    @Override public ItemStack extractItem(int slot, int count, boolean simulate) {
        return delegate.extractItem(indices[slot], count, simulate);
    }
}
