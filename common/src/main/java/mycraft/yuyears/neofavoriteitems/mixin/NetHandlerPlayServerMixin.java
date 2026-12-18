package mycraft.yuyears.neofavoriteitems.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mycraft.yuyears.neofavoriteitems.application.FavoriteMovement;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.PlayerSlots;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.CPacketCreativeInventoryAction;
import net.minecraft.network.play.client.CPacketPlayerDigging;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NetHandlerPlayServer.class)
public abstract class NetHandlerPlayServerMixin {
    // Guard here as well as in Container so overrides which never call super are covered.
    // Leave Minecraft's window ID, spectator and transaction handling in charge.
    @WrapOperation(method = "processClickWindow", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/inventory/Container;slotClick(IILnet/minecraft/inventory/ClickType;Lnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/item/ItemStack;"))
    private ItemStack nfi$window(Container menu, int id, int button, ClickType type, EntityPlayer player,
                               Operation<ItemStack> original) {
        return InventoryGuard.click(menu, id, button, type, player,
            () -> original.call(menu, id, button, type, player));
    }

    @WrapMethod(method = "processPlayerDigging")
    private void nfi$swap(CPacketPlayerDigging packet, Operation<Void> original) {
        EntityPlayerMP player = ((NetHandlerPlayServer) (Object) this).player;
        if (packet.getAction() != CPacketPlayerDigging.Action.SWAP_HELD_ITEMS
            || !player.getServerWorld().isCallingFromMinecraftThread() || !ServerFavoriteService.active(player)) {
            original.call(packet);
            return;
        }
        if (InventoryGuard.cancelSwap(player, player.inventory.currentItem, 40, !player.getHeldItemMainhand().isEmpty())) {
            ServerFavoriteService.correct(player);
            return;
        }
        var movement = FavoriteMovement.before(player, null, -1, ClickType.SWAP);
        InventoryGuard.during(player, InteractionType.SWAP, () -> original.call(packet));
        if (movement != null) movement.after(player);
    }

    @WrapMethod(method = "processCreativeInventoryAction")
    private void nfi$creative(CPacketCreativeInventoryAction packet, Operation<Void> original) {
        EntityPlayerMP player = ((NetHandlerPlayServer) (Object) this).player;
        int id = packet.getSlotId();
        if (!player.getServerWorld().isCallingFromMinecraftThread() || !ServerFavoriteService.active(player)
            || !player.isCreative() || id < 1 || id >= player.inventoryContainer.inventorySlots.size()) {
            original.call(packet);
            return;
        }
        int index = PlayerSlots.indexOf(player.inventoryContainer.getSlot(id), player);
        if (index >= 0 && !ItemStack.areItemStacksEqual(player.inventory.getStackInSlot(index), packet.getStack())
            && InventoryGuard.denied(player, index, InteractionType.CLICK)) {
            ServerFavoriteService.correct(player);
            return;
        }
        InventoryGuard.during(player, InteractionType.CLICK, () -> original.call(packet));
    }
}
