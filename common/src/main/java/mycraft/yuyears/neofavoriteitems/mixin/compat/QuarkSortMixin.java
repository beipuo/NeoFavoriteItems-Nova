package mycraft.yuyears.neofavoriteitems.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mycraft.yuyears.neofavoriteitems.integration.UnlockedHandler;
import net.minecraftforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "vazkii.quark.base.handler.SortingHandler", remap = false)
public abstract class QuarkSortMixin {
    @WrapMethod(method = "sortInventory(Lnet/minecraftforge/items/IItemHandler;II)V", require = 0)
    private static void nfi$sort(IItemHandler handler, int from, int to, Operation<Void> sort) {
        IItemHandler projected = UnlockedHandler.project(handler, from, to);
        if (projected == handler) sort.call(handler, from, to);
        else if (projected.getSlots() > 1) sort.call(projected, 0, projected.getSlots());
    }
}
