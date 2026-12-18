package mycraft.yuyears.neofavoriteitems.mixin.compat;

import mycraft.yuyears.neofavoriteitems.client.ClientInput;
import net.minecraft.client.gui.inventory.GuiContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "fi.dy.masa.enderutilities.gui.client.base.GuiEnderUtilities", remap = false)
public abstract class EnderUtilitiesInputMixin {
    // Ender Utilities can dispatch mouse clicks directly from its own Forge event handler.
    @Inject(method = {"mouseClicked", "func_73864_a"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$click(int x, int y, int button, CallbackInfo ci) {
        if (ClientInput.capturingMouse() || ClientInput.beginGesture((GuiContainer) (Object) this, x, y, button)) {
            ci.cancel();
        }
    }
}
