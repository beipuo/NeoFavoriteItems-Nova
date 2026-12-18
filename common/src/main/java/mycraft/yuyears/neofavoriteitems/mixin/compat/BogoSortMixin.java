package mycraft.yuyears.neofavoriteitems.mixin.compat;

import java.util.List;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.SorterSlots;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cleanroommc.bogosorter.common.sort.SortHandler", remap = false)
public abstract class BogoSortMixin {
    @Inject(method = "getSortableSlots", at = @At("RETURN"), cancellable = true, require = 0)
    private void nfi$exclude(CallbackInfoReturnable<List<?>> cir) {
        cir.setReturnValue(SorterSlots.unlocked(cir.getReturnValue(), InteractionType.QUICK_MOVE));
    }
}
