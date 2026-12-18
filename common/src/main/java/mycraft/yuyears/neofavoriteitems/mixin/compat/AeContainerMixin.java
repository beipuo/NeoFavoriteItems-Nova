package mycraft.yuyears.neofavoriteitems.mixin.compat;

import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "ae2.container.AEBaseContainer", remap = false)
public abstract class AeContainerMixin {
    // MOVE_REGION bypasses Container#slotClick and may operate on an entire semantic group.
    @Inject(method = "isValidQuickMoveSource", at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$source(Slot slot, EntityPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (InventoryGuard.blocked(slot, InteractionType.QUICK_MOVE)) cir.setReturnValue(false);
    }

    // Filter before ME extraction (including simulation), not after poweredExtraction has charged the network.
    @Inject(method = "isValidQuickMoveDestination", at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$destination(Slot slot, ItemStack stack, boolean fromPlayer, CallbackInfoReturnable<Boolean> cir) {
        if (InventoryGuard.blocked(slot, InteractionType.QUICK_MOVE)) cir.setReturnValue(false);
    }
}
