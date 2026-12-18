package mycraft.yuyears.neofavoriteitems.integration;

import java.util.ArrayList;
import java.util.List;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.common.util.ReflectionHelper;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import net.minecraft.inventory.Slot;

/** BogoSorter can use the original Slot, a delegate or a virtual widget. Never change its cached list. */
public final class SorterSlots {
    private SorterSlots() {}

    public static boolean locked(Object value, InteractionType type) {
        if (value == null) return false;
        Slot slot = value instanceof Slot vanilla ? vanilla : ReflectionHelper.invokeMethod(value, "bogo$getRealSlot", Slot.class);
        PlayerSlots target = PlayerSlots.resolve(slot);
        if (target == null) return false;
        return InventoryGuard.denied(target.inventory().player, target.index(), type)
            || type != InteractionType.QUICK_MOVE && InventoryGuard.external(target.inventory(), target.index());
    }

    public static <T> List<T> unlocked(List<T> slots, InteractionType type) {
        List<T> result = null;
        for (int i = 0; i < slots.size(); i++) {
            T slot = slots.get(i);
            if (locked(slot, type)) {
                if (result == null) result = new ArrayList<>(slots.subList(0, i));
            } else if (result != null) {
                result.add(slot);
            }
        }
        return result == null ? slots : result;
    }
}
