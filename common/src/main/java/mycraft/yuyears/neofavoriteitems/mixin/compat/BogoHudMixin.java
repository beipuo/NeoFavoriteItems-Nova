package mycraft.yuyears.neofavoriteitems.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import mycraft.yuyears.neofavoriteitems.application.InventorySortingCompatService;
import mycraft.yuyears.neofavoriteitems.render.NovaOverlayRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.cleanroommc.bogosorter.common.HotbarSwap", remap = false)
public abstract class BogoHudMixin {
    @Shadow private static int verticalIndex;
    @Unique private static int nfi$row;

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private static void nfi$start(CallbackInfo ci) {
        nfi$row = 0;
    }

    @WrapMethod(method = "renderHotbarItem", require = 0)
    private static void nfi$draw(int x, int y, float partial, EntityPlayer player, ItemStack stack, Operation<Void> draw) {
        int index = ++nfi$row * 9 + player.inventory.currentItem;
        NovaOverlayRenderer.INSTANCE.drawExtraSlot(index, x, y, !stack.isEmpty(),
            () -> draw.call(x, y, partial, player, stack));
    }

    @Inject(method = "onKeyInput", at = @At(value = "INVOKE",
        target = "Lcom/cleanroommc/bogosorter/common/network/NetworkHandler;sendToServer(Lcom/cleanroommc/bogosorter/common/network/IPacket;)V"),
        require = 0)
    private static void nfi$localSwap(CallbackInfo ci) {
        if (!NeoFavoriteItemsMod.proxy.localPersistence()) return;
        var inventory = Minecraft.getMinecraft().player.inventory;
        int column = inventory.currentItem;
        InventorySortingCompatService.applyHotbarSwapFavoriteState(inventory, column, column + (4 - verticalIndex) * 9);
    }
}
