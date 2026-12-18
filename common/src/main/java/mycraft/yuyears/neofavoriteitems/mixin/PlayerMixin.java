package mycraft.yuyears.neofavoriteitems.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityPlayer.class)
public abstract class PlayerMixin {
    @WrapMethod(method = "dropItem(Z)Lnet/minecraft/entity/item/EntityItem;")
    private EntityItem nfi$drop(boolean all, Operation<EntityItem> original) {
        EntityPlayer player = (EntityPlayer) (Object) this;
        if (InventoryGuard.denied(player, player.inventory.currentItem, InteractionType.DROP)) {
            if (player instanceof EntityPlayerMP server) ServerFavoriteService.correct(server);
            return null;
        }
        return InventoryGuard.during(player, InteractionType.DROP, () -> original.call(all));
    }

    @Inject(method = "setItemStackToSlot", at = @At("HEAD"), cancellable = true)
    private void nfi$hand(EntityEquipmentSlot slot, ItemStack incoming, CallbackInfo ci) {
        EntityPlayer player = (EntityPlayer) (Object) this;
        if (slot == EntityEquipmentSlot.MAINHAND && !incoming.isEmpty() && player.inventory.getCurrentItem().isEmpty()
            && InventoryGuard.cancelWrite(player.inventory, player.inventory.currentItem, incoming, true)) ci.cancel();
    }
}
