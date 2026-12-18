package mycraft.yuyears.neofavoriteitems.mixin.compat;

import java.util.List;
import mycraft.yuyears.neofavoriteitems.common.util.ReflectionHelper;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.SorterSlots;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "invtweaks.InvTweaksHandlerSorting", remap = false)
public abstract class InventoryTweaksMixin {
    @Shadow private boolean[] frozenSlots;
    @Shadow private int[] lockPriorities;

    @Inject(method = "sort", at = @At("HEAD"), require = 0)
    private void nfi$freeze(CallbackInfo ci) {
        Object section = ReflectionHelper.readField(this, "containerMgr", Object.class);
        if (section == null || frozenSlots == null || lockPriorities == null) return;
        List<?> slots = ReflectionHelper.invokeMethod(section, "getSlots", List.class);
        if (slots == null) return;
        // Both arrays may be shared by the config and subsequent sorters.
        frozenSlots = frozenSlots.clone();
        lockPriorities = lockPriorities.clone();
        int end = Math.min(slots.size(), Math.min(frozenSlots.length, lockPriorities.length));
        for (int i = 0; i < end; i++) {
            if (SorterSlots.locked(slots.get(i), InteractionType.QUICK_MOVE)) {
                frozenSlots[i] = true;
                lockPriorities[i] = Integer.MAX_VALUE;
            }
        }
    }
}
