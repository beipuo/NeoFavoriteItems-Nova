package mycraft.yuyears.neofavoriteitems.mixin.compat;

import mycraft.yuyears.neofavoriteitems.application.InventorySortingCompatService;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import net.minecraft.network.NetHandlerPlayServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cleanroommc.bogosorter.common.network.CHotbarSwap", remap = false)
public abstract class BogoHotbarMixin {
    @Shadow private int hotbarIndex;
    @Shadow private int swapIndex;

    @Inject(method = "executeServer", at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$swap(NetHandlerPlayServer handler, CallbackInfoReturnable<Object> cir) {
        if (!ServerFavoriteService.active(handler.player)) return;
        if (InventorySortingCompatService.isHotbarRowPair(hotbarIndex, swapIndex)) {
            ServerFavoriteService.executeHotbarSwap(handler.player, swapIndex, hotbarIndex);
        }
        cir.setReturnValue(null);
    }
}
