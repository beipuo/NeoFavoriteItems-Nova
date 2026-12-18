package mycraft.yuyears.neofavoriteitems.mixin.compat;

import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.AePlayerInventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "ae2.api.inventories.InternalInventory", remap = false)
public interface AeInternalInventoryMixin {
    @Inject(method = "insertItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$insert(int slot, ItemStack stack, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        if (this instanceof AePlayerInventory owner
            && InventoryGuard.blocked(owner.nfi$owner(), slot, InteractionType.QUICK_MOVE)) cir.setReturnValue(stack);
    }

    @Inject(method = "extractItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$extract(int slot, int amount, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        if (this instanceof AePlayerInventory owner
            && InventoryGuard.blocked(owner.nfi$owner(), slot, InteractionType.QUICK_MOVE)) cir.setReturnValue(ItemStack.EMPTY);
    }
}
