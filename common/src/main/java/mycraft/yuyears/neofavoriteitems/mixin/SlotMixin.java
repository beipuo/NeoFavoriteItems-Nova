package mycraft.yuyears.neofavoriteitems.mixin;

import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public abstract class SlotMixin {
    @Inject(method = "canTakeStack", at = @At("HEAD"), cancellable = true)
    private void nfi$take(EntityPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (InventoryGuard.blocked((Slot) (Object) this, InteractionType.CLICK)) cir.setReturnValue(false);
    }

    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void nfi$place(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (InventoryGuard.blocked((Slot) (Object) this, InteractionType.QUICK_MOVE)) cir.setReturnValue(false);
    }

    @Inject(method = "decrStackSize", at = @At("HEAD"), cancellable = true)
    private void nfi$remove(int count, CallbackInfoReturnable<ItemStack> cir) {
        if (InventoryGuard.blocked((Slot) (Object) this, InteractionType.QUICK_MOVE)) cir.setReturnValue(ItemStack.EMPTY);
    }

    @Inject(method = "putStack", at = @At("HEAD"), cancellable = true)
    private void nfi$put(ItemStack stack, CallbackInfo ci) {
        if (InventoryGuard.blocked((Slot) (Object) this, InteractionType.QUICK_MOVE)) ci.cancel();
    }
}
