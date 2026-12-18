package mycraft.yuyears.neofavoriteitems.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mycraft.yuyears.neofavoriteitems.application.FavoriteMovement;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "vazkii.quark.management.feature.FToSwitchItems", remap = false)
public abstract class QuarkOffhandMixin {
    @WrapMethod(method = "switchItems", require = 0)
    private static void nfi$offhand(EntityPlayer player, int slot, Operation<Void> original) {
        if (slot < 0 || slot >= 36) return;
        if (InventoryGuard.cancelSwap(player, slot, 40, !player.inventory.getStackInSlot(slot).isEmpty())) {
            if (player instanceof EntityPlayerMP server) ServerFavoriteService.correct(server);
            return;
        }
        var movement = FavoriteMovement.before(player, null, -1, ClickType.SWAP);
        InventoryGuard.during(player, InteractionType.SWAP, () -> original.call(player, slot));
        if (movement != null) movement.after(player);
    }
}
