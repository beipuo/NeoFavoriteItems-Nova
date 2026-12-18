package mycraft.yuyears.neofavoriteitems.mixin;

import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.wrapper.InvWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ranged and combined wrappers forward to this leaf, including their simulation calls.
 * Reads must remain untouched or modded GUIs will appear to have lost the item. */
@Mixin(value = InvWrapper.class, remap = false)
public abstract class InvWrapperMixin {
    @Unique
    private boolean nfi$protected(int index) {
        return ((InvWrapper) (Object) this).getInv() instanceof InventoryPlayer player
            && InventoryGuard.blocked(player, index, InteractionType.QUICK_MOVE);
    }

    @Inject(method = "insertItem", at = @At("HEAD"), cancellable = true)
    private void nfi$insert(int index, ItemStack stack, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        if (nfi$protected(index)) cir.setReturnValue(stack);
    }

    @Inject(method = "extractItem", at = @At("HEAD"), cancellable = true)
    private void nfi$extract(int index, int amount, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        if (nfi$protected(index)) cir.setReturnValue(ItemStack.EMPTY);
    }

    @Inject(method = "setStackInSlot", at = @At("HEAD"), cancellable = true)
    private void nfi$set(int index, ItemStack stack, CallbackInfo ci) {
        if (nfi$protected(index)) ci.cancel();
    }
}
