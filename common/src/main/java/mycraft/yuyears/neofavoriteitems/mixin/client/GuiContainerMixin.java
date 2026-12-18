package mycraft.yuyears.neofavoriteitems.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mycraft.yuyears.neofavoriteitems.client.ClientInput;
import mycraft.yuyears.neofavoriteitems.render.NovaOverlayRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiContainer.class)
public abstract class GuiContainerMixin {
    @WrapMethod(method = "drawSlot")
    private void nfi$draw(Slot slot, Operation<Void> original) {
        NovaOverlayRenderer.INSTANCE.drawSlot((GuiContainer) (Object) this, slot, () -> original.call(slot));
    }

    @Inject(method = "handleMouseClick", at = @At("HEAD"), cancellable = true)
    private void nfi$click(Slot slot, int id, int button, ClickType type, CallbackInfo ci) {
        GuiContainer gui = (GuiContainer) (Object) this;
        if (ClientInput.handle(gui.inventorySlots, slot, id, button, type, Minecraft.getMinecraft().player)) ci.cancel();
    }
}
