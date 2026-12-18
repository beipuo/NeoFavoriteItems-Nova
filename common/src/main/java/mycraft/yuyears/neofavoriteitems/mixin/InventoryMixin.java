package mycraft.yuyears.neofavoriteitems.mixin;

import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryPlayer.class)
public abstract class InventoryMixin {
    @Inject(method = "decrStackSize", at = @At("HEAD"), cancellable = true)
    private void nfi$remove(int index, int count, CallbackInfoReturnable<ItemStack> cir) {
        if (InventoryGuard.blocked((InventoryPlayer) (Object) this, index, InteractionType.QUICK_MOVE)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }

    @Inject(method = "removeStackFromSlot", at = @At("HEAD"), cancellable = true)
    private void nfi$removeSlot(int index, CallbackInfoReturnable<ItemStack> cir) {
        if (InventoryGuard.blocked((InventoryPlayer) (Object) this, index, InteractionType.QUICK_MOVE)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }

    @Inject(method = "setInventorySlotContents", at = @At("HEAD"), cancellable = true)
    private void nfi$write(int index, ItemStack stack, CallbackInfo ci) {
        if (InventoryGuard.cancelWrite((InventoryPlayer) (Object) this, index, stack, true)) ci.cancel();
    }

    @Inject(method = "isItemValidForSlot", at = @At("HEAD"), cancellable = true)
    private void nfi$accepts(int index, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (InventoryGuard.blocked((InventoryPlayer) (Object) this, index, InteractionType.QUICK_MOVE)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void nfi$add(int index, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (index >= 0 && InventoryGuard.blocked((InventoryPlayer) (Object) this, index, InteractionType.QUICK_MOVE)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getFirstEmptyStack", at = @At("RETURN"), cancellable = true)
    private void nfi$emptyTarget(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(InventoryGuard.emptyTarget((InventoryPlayer) (Object) this, cir.getReturnValueI()));
    }

    @Inject(method = "storeItemStack", at = @At("RETURN"), cancellable = true)
    private void nfi$stackTarget(ItemStack incoming, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(InventoryGuard.stackTarget((InventoryPlayer) (Object) this, incoming, cir.getReturnValueI()));
    }

    @Inject(method = "pickItem", at = @At("HEAD"), cancellable = true)
    private void nfi$pick(int index, CallbackInfo ci) {
        InventoryPlayer inventory = (InventoryPlayer) (Object) this;
        if (index < 0 || index >= inventory.mainInventory.size()) return;
        if (InventoryGuard.cancelSwap(inventory.player, index, inventory.getBestHotbarSlot(),
            !inventory.getStackInSlot(index).isEmpty())) {
            if (inventory.player instanceof EntityPlayerMP server) ServerFavoriteService.correct(server);
            ci.cancel();
        }
    }
}
