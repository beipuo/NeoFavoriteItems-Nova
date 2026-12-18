package mycraft.yuyears.neofavoriteitems.integration;

import mycraft.yuyears.neofavoriteitems.mixin.CombinedAccess;
import mycraft.yuyears.neofavoriteitems.mixin.RangedAccess;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

/** Slot numbers in a window are never interchangeable with an InventoryPlayer index. */
public record PlayerSlots(InventoryPlayer inventory, int index) {
    public static PlayerSlots resolve(Slot slot) {
        if (slot == null) return null;
        // Forge's creative facade delegates getSlotIndex to its real slot.
        int index = slot.getSlotIndex();
        if (slot.inventory instanceof InventoryPlayer inventory) return of(inventory, index);
        if (slot instanceof SlotItemHandler forge) return resolve(forge.getItemHandler(), index);
        return null;
    }

    public static PlayerSlots resolve(IItemHandler handler, int index) {
        for (int depth = 0; handler != null && depth < 16 && index >= 0; depth++) {
            if (handler instanceof InvWrapper wrapper && wrapper.getInv() instanceof InventoryPlayer player) {
                return of(player, index);
            }
            if (handler instanceof RangedAccess range) {
                if (index >= handler.getSlots()) break;
                index += range.nfi$minSlot();
                handler = range.nfi$compose();
            } else if (handler instanceof CombinedAccess combined) {
                int part = combined.nfi$index(index);
                if (part < 0) break;
                index = combined.nfi$localSlot(index, part);
                handler = combined.nfi$handler(part);
            } else {
                break;
            }
        }
        return null;
    }

    public static int indexOf(Slot slot, EntityPlayer player) {
        PlayerSlots resolved = resolve(slot);
        return resolved != null && player != null && resolved.inventory == player.inventory ? resolved.index : -1;
    }

    private static PlayerSlots of(InventoryPlayer inventory, int index) {
        return SlotMappingService.isPlayerInventoryIndex(index) ? new PlayerSlots(inventory, index) : null;
    }
}
