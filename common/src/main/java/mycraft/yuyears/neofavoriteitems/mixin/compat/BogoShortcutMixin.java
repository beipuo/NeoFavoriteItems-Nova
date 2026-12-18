package mycraft.yuyears.neofavoriteitems.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.SorterSlots;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cleanroommc.bogosorter.ShortcutHandler", remap = false)
public abstract class BogoShortcutMixin {
    @Inject(method = "moveItemStack", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nfi$source(EntityPlayer player, Container container, @Coerce Object slot, boolean merge,
                                   int count, CallbackInfo ci) {
        if (SorterSlots.locked(slot, InteractionType.QUICK_MOVE)) ci.cancel();
    }

    @Inject(method = "insert", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nfi$insert(@Coerce Object slot, ItemStack stack, boolean simulate,
                                   CallbackInfoReturnable<ItemStack> cir) {
        if (SorterSlots.locked(slot, InteractionType.QUICK_MOVE)) cir.setReturnValue(stack);
    }

    @ModifyExpressionValue(method = {"moveAllItems", "moveItemStack"}, require = 0,
        at = @At(value = "INVOKE", target = "Lcom/cleanroommc/bogosorter/common/sort/SlotGroup;getSlots()Ljava/util/List;"))
    private static List<?> nfi$transfer(List<?> slots) {
        return SorterSlots.unlocked(slots, InteractionType.QUICK_MOVE);
    }

    @ModifyExpressionValue(method = "dropItems", require = 0,
        at = @At(value = "INVOKE", target = "Lcom/cleanroommc/bogosorter/common/sort/SlotGroup;getSlots()Ljava/util/List;"))
    private static List<?> nfi$drop(List<?> slots) {
        return SorterSlots.unlocked(slots, InteractionType.DROP);
    }
}
