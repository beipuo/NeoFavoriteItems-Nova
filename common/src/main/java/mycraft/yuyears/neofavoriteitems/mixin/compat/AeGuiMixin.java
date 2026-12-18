package mycraft.yuyears.neofavoriteitems.mixin.compat;

import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.client.ClientInput;
import mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.PlayerSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Slot;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "ae2.client.gui.AEBaseGui", remap = false)
public abstract class AeGuiMixin {
    @Inject(method = {"handleMouseClick", "func_184098_a"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$region(Slot slot, int id, int button, ClickType click, CallbackInfo ci) {
        if (slot == null || !Keyboard.isKeyDown(Keyboard.KEY_SPACE)) return;
        ClientInput.syncBypass();
        if (!NeoFavoriteItemsMod.proxy.localPersistence()) return;
        // A remote server without NFI cannot skip a single source in a region.
        // Decline the bulk request rather than silently sending locked stacks.
        var player = Minecraft.getMinecraft().player;
        for (Slot candidate : ((GuiContainer) (Object) this).inventorySlots.inventorySlots) {
            int index = PlayerSlots.indexOf(candidate, player);
            if (InventoryGuard.denied(player, index, InteractionType.QUICK_MOVE)) {
                ClientInteractionFeedback.playDeniedSound();
                ci.cancel();
                return;
            }
        }
    }
}
