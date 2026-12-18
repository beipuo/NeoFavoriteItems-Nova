package mycraft.yuyears.neofavoriteitems.mixin.client;

import mycraft.yuyears.neofavoriteitems.client.ClientInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiContainerCreative.class)
public abstract class GuiContainerCreativeMixin {
    @Inject(method = "handleMouseClick", at = @At("HEAD"), cancellable = true)
    private void nfi$creative(Slot slot, int id, int button, ClickType type, CallbackInfo ci) {
        GuiContainerCreative gui = (GuiContainerCreative) (Object) this;
        if (ClientInput.handle(gui.inventorySlots, slot, id, button, type, Minecraft.getMinecraft().player)) ci.cancel();
    }
}
