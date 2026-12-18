package mycraft.yuyears.neofavoriteitems.mixin.client;

import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.client.ClientInput;
import mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.PlayerSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerControllerMP.class)
public abstract class PlayerControllerMixin {
    @Inject(method = "windowClick", at = @At("HEAD"), cancellable = true)
    private void nfi$window(int window, int slot, int button, ClickType type, EntityPlayer player,
                            CallbackInfoReturnable<ItemStack> cir) {
        if (player.openContainer.windowId == window
            && ClientInput.handle(player.openContainer, null, slot, button, type, player)) cir.setReturnValue(ItemStack.EMPTY);
    }

    @Inject(method = "sendSlotPacket", at = @At("HEAD"), cancellable = true)
    private void nfi$creativeSlot(ItemStack stack, int slotId, CallbackInfo ci) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (player == null || slotId < 1 || slotId >= player.inventoryContainer.inventorySlots.size()) return;
        int index = PlayerSlots.indexOf(player.inventoryContainer.getSlot(slotId), player);
        ClientInput.syncBypass();
        if (InventoryGuard.denied(player, index, InteractionType.CLICK)) ci.cancel();
    }

    @Inject(method = "pickItem", at = @At("HEAD"), cancellable = true)
    private void nfi$pickItem(int index, CallbackInfo ci) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (player == null || index < 0 || index >= 36) return;
        ClientInput.syncBypass();
        if (InventoryGuard.cancelSwap(player, index, player.inventory.getBestHotbarSlot(),
            !player.inventory.getStackInSlot(index).isEmpty())) {
            ClientInteractionFeedback.playDeniedSound();
            ci.cancel();
        }
    }
}
