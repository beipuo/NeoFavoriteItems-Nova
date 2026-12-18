package mycraft.yuyears.neofavoriteitems.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mycraft.yuyears.neofavoriteitems.application.ClientDropGuard;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.client.ClientInput;
import mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @WrapOperation(method = "processKeyBinds", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/settings/KeyBinding;isPressed()Z"))
    private boolean nfi$beforeAction(KeyBinding binding, Operation<Boolean> original) {
        if (!original.call(binding)) return false;
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.player == null || mc.player.isSpectator()) return true;
        if (binding != mc.gameSettings.keyBindDrop && binding != mc.gameSettings.keyBindSwapHands) return true;
        ClientInput.syncBypass();
        int selected = mc.player.inventory.currentItem;
        boolean hasItem = !mc.player.getHeldItemMainhand().isEmpty();
        if (binding == mc.gameSettings.keyBindDrop) {
            return !ClientDropGuard.shouldBlockSelectedHotbarDrop(selected, hasItem, ClientInput.bypassHeld());
        }
        if (InventoryGuard.cancelSwap(mc.player, selected, 40, hasItem)) {
            ClientInteractionFeedback.playDeniedSound();
            return false;
        }
        return true;
    }
}
