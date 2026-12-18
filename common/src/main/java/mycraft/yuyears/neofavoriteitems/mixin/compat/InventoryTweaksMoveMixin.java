package mycraft.yuyears.neofavoriteitems.mixin.compat;

import java.util.List;
import java.util.Map;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.SorterSlots;
import net.minecraft.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {"invtweaks.container.DirectContainerManager", "invtweaks.container.MirroredContainerManager"},
    remap = false)
public abstract class InventoryTweaksMoveMixin {
    @Shadow private Map<?, List<Slot>> slotRefs;

    @Unique
    private boolean nfi$locked(Object section, int index, InteractionType type) {
        List<Slot> slots = slotRefs.get(section);
        return index >= 0 && slots != null && index < slots.size() && SorterSlots.locked(slots.get(index), type);
    }

    @Inject(method = "move", at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$move(@Coerce Object from, int source, @Coerce Object to, int target,
                          CallbackInfoReturnable<Boolean> cir) {
        if (nfi$locked(from, source, target < 0 ? InteractionType.DROP : InteractionType.QUICK_MOVE)
            || nfi$locked(to, target, InteractionType.QUICK_MOVE)) cir.setReturnValue(false);
    }

    @Inject(method = "moveSome", at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$partial(@Coerce Object from, int source, @Coerce Object to, int target, int amount,
                             CallbackInfoReturnable<Boolean> cir) {
        if (nfi$locked(from, source, InteractionType.QUICK_MOVE) || nfi$locked(to, target, InteractionType.QUICK_MOVE)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getFirstEmptyIndex", at = @At("RETURN"), cancellable = true, require = 0)
    private void nfi$free(@Coerce Object section, CallbackInfoReturnable<Integer> cir) {
        int start = cir.getReturnValueI();
        if (!nfi$locked(section, start, InteractionType.QUICK_MOVE)) return;
        List<Slot> slots = slotRefs.get(section);
        for (int i = start + 1; i < slots.size(); i++) {
            if (!slots.get(i).getHasStack() && !nfi$locked(section, i, InteractionType.QUICK_MOVE)) {
                cir.setReturnValue(i);
                return;
            }
        }
        cir.setReturnValue(-1);
    }
}
