package mycraft.yuyears.neofavoriteitems.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mycraft.yuyears.neofavoriteitems.render.NovaOverlayRenderer;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GuiIngame.class)
public abstract class GuiIngameMixin {
    @WrapMethod(method = "renderHotbarItem")
    private void nfi$hotbarItem(int x, int y, float ticks, EntityPlayer player, ItemStack stack, Operation<Void> original) {
        NovaOverlayRenderer.INSTANCE.hotbar(x, y, player, stack, () -> original.call(x, y, ticks, player, stack));
    }
}
