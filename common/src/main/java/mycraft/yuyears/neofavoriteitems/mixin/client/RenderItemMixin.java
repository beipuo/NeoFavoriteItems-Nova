package mycraft.yuyears.neofavoriteitems.mixin.client;

import mycraft.yuyears.neofavoriteitems.render.NovaOverlayRenderer;
import mycraft.yuyears.neofavoriteitems.render.OverlayRenderPhase;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderItem.class)
public abstract class RenderItemMixin {
    @Inject(method = "renderItemAndEffectIntoGUI(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;II)V",
        at = @At("HEAD"))
    private void nfi$before(EntityLivingBase entity, ItemStack stack, int x, int y, CallbackInfo ci) {
        NovaOverlayRenderer.INSTANCE.probe(stack, x, y, OverlayRenderPhase.BELOW_ITEM);
    }

    @Inject(method = "renderItemAndEffectIntoGUI(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;II)V",
        at = @At("RETURN"))
    private void nfi$after(EntityLivingBase entity, ItemStack stack, int x, int y, CallbackInfo ci) {
        NovaOverlayRenderer.INSTANCE.probe(stack, x, y, OverlayRenderPhase.ABOVE_ITEM);
    }
}
