package mycraft.yuyears.neofavoriteitems.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mycraft.yuyears.neofavoriteitems.render.NovaOverlayRenderer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

// Handy Bag draws its own stacks without delegating to GuiContainer.drawSlot.
@Pseudo
@Mixin(targets = "fi.dy.masa.enderutilities.gui.client.base.GuiContainerLargeStacks", remap = false)
public abstract class EnderUtilitiesGuiMixin {
    @WrapMethod(method = {"drawSlot", "func_146977_a"}, require = 0)
    private void nfi$drawPlayerSlot(Slot slot, Operation<Void> original) {
        NovaOverlayRenderer.INSTANCE.drawSlot((GuiContainer) (Object) this, slot, () -> original.call(slot));
    }
}
