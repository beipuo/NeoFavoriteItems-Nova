package mycraft.yuyears.neofavoriteitems.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Container.class)
public abstract class ContainerMixin {
    @WrapMethod(method = "slotClick")
    private ItemStack nfi$click(int id, int button, ClickType type, EntityPlayer player, Operation<ItemStack> original) {
        return InventoryGuard.click((Container) (Object) this, id, button, type, player,
            () -> original.call(id, button, type, player));
    }

    // The first loop merges into an existing stack in place, without calling Slot#isItemValid.
    @WrapOperation(method = "mergeItemStack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/inventory/Slot;getStack()Lnet/minecraft/item/ItemStack;", ordinal = 0))
    private ItemStack nfi$occupiedTarget(Slot slot, Operation<ItemStack> original) {
        return InventoryGuard.blocked(slot, InteractionType.QUICK_MOVE) ? ItemStack.EMPTY : original.call(slot);
    }

    @WrapOperation(method = {"mergeItemStack", "slotClick"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/inventory/Slot;isItemValid(Lnet/minecraft/item/ItemStack;)Z"))
    private boolean nfi$accepts(Slot slot, ItemStack stack, Operation<Boolean> original) {
        return !InventoryGuard.blocked(slot, InteractionType.QUICK_MOVE) && original.call(slot, stack);
    }

    // Includes armor slots and other Slot implementations that override canTakeStack.
    @WrapOperation(method = "slotClick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/inventory/Slot;canTakeStack(Lnet/minecraft/entity/player/EntityPlayer;)Z"))
    private boolean nfi$take(Slot slot, EntityPlayer player, Operation<Boolean> original) {
        return !InventoryGuard.blocked(slot, InteractionType.CLICK) && original.call(slot, player);
    }
}
