package mycraft.yuyears.neofavoriteitems.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mycraft.yuyears.neofavoriteitems.application.InventorySortingCompatService;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "vazkii.quark.base.network.message.MessageChangeHotbar", remap = false)
public abstract class QuarkHotbarMixin {
    @WrapMethod(method = "swap", require = 0)
    private void nfi$swap(IInventory target, int first, int second, Operation<Void> swap) {
        if (target instanceof InventoryPlayer inventory && ServerFavoriteService.active(inventory.player)
            && InventorySortingCompatService.isHotbarRowPair(first, second)) {
            ServerFavoriteService.runWithInventoryGuardsBypassed(inventory.player, () -> swap.call(target, first, second));
            InventorySortingCompatService.applyHotbarSwapFavoriteState(inventory, first, second);
        } else {
            swap.call(target, first, second);
        }
    }
}
