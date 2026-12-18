package mycraft.yuyears.neofavoriteitems.mixin.compat;

import java.util.List;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.SorterSlots;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.cleanroommc.bogosorter.BogoSortAPI", remap = false)
public abstract class BogoInsertMixin {
    @ModifyVariable(method = "insert", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static List<?> nfi$destinations(List<?> slots) {
        return SorterSlots.unlocked(slots, InteractionType.QUICK_MOVE);
    }
}
