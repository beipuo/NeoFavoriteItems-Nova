package mycraft.yuyears.neofavoriteitems.mixin.compat;

import mycraft.yuyears.neofavoriteitems.application.BetterExperienceCompatService;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "vazkii.quark.base.handler.DropoffHandler$Dropoff", remap = false)
public abstract class QuarkDropoffMixin {
    @Shadow @Final public EntityPlayer player;

    @Inject(method = "insert", at = @At("HEAD"), cancellable = true, require = 0)
    private void nfi$skipSource(ItemStack stack, @Coerce Object predicate, CallbackInfoReturnable<ItemStack> cir) {
        if (BetterExperienceCompatService.shouldSkipPlayerInventorySource(player.inventory, stack)) {
            cir.setReturnValue(stack);
        }
    }
}
