package mycraft.yuyears.neofavoriteitems.mixin.compat;

import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.AePlayerInventory;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "ae2.util.inv.PlayerInternalInventory", remap = false)
public abstract class AePlayerInventoryMixin implements AePlayerInventory {
    @Shadow @Final private InventoryPlayer inventory;

    @Override public InventoryPlayer nfi$owner() { return inventory; }

    @Inject(method = "setItemDirect", at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$direct(int slot, ItemStack stack, CallbackInfo ci) {
        if (InventoryGuard.blocked(inventory, slot, InteractionType.QUICK_MOVE)) ci.cancel();
    }
}
