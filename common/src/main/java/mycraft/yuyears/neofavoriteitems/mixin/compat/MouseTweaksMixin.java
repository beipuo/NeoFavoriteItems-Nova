package mycraft.yuyears.neofavoriteitems.mixin.compat;

import mycraft.yuyears.neofavoriteitems.client.ClientInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "yalter.mousetweaks.Main", remap = false)
public abstract class MouseTweaksMixin {
    @Inject(method = "onMouseInput", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nfi$ignoreConsumedGesture(CallbackInfo ci) {
        if (ClientInput.capturingMouse()) ci.cancel();
    }
}
