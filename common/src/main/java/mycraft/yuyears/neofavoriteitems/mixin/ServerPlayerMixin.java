package mycraft.yuyears.neofavoriteitems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityPlayerMP.class)
public abstract class ServerPlayerMixin {
    @WrapOperation(method = "onDeath", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/player/InventoryPlayer;dropAllItems()V"))
    private void nfi$death(InventoryPlayer inventory, Operation<Void> original) {
        ServerFavoriteService.dropOnDeath(inventory, () -> original.call(inventory));
    }

    @WrapOperation(method = "copyFrom", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/player/InventoryPlayer;copyInventory(Lnet/minecraft/entity/player/InventoryPlayer;)V"))
    private void nfi$restore(InventoryPlayer target, InventoryPlayer source, Operation<Void> original) {
        ServerFavoriteService.runWithInventoryGuardsBypassed(target.player, () -> original.call(target, source));
    }
}
