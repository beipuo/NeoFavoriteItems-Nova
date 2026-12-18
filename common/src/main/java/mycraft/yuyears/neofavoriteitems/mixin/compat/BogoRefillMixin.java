package mycraft.yuyears.neofavoriteitems.mixin.compat;

import it.unimi.dsi.fastutil.ints.IntList;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import net.minecraft.entity.player.InventoryPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cleanroommc.bogosorter.common.refill.RefillHandler", remap = false)
public abstract class BogoRefillMixin {
    @Shadow @Final private InventoryPlayer inventory;
    @Shadow @Final private int hotbarIndex;
    @Shadow @Final private IntList slots;

    @Inject(method = "handleRefill", at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$refill(CallbackInfoReturnable<Boolean> cir) {
        if (InventoryGuard.external(inventory, hotbarIndex)) {
            cir.setReturnValue(false);
            return;
        }
        for (int i = slots.size() - 1; i >= 0; i--) {
            if (InventoryGuard.external(inventory, slots.getInt(i))) slots.removeInt(i);
        }
        if (slots.isEmpty()) cir.setReturnValue(false);
    }
}
