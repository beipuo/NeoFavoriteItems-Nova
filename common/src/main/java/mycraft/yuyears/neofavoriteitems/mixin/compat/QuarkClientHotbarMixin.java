package mycraft.yuyears.neofavoriteitems.mixin.compat;

import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import mycraft.yuyears.neofavoriteitems.application.HotbarRowSwapCompatService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "vazkii.quark.base.network.message.MessageChangeHotbar", remap = false)
public abstract class QuarkClientHotbarMixin {
    @Inject(method = "<init>(I)V", at = @At("RETURN"), require = 0)
    private void nfi$moveLocal(int row, CallbackInfo ci) {
        if (NeoFavoriteItemsMod.proxy.localPersistence()) {
            HotbarRowSwapCompatService.moveClientFavoriteState(row, HotbarRowSwapCompatService.ALL_COLUMNS_MASK);
        }
    }
}
