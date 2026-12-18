package mycraft.yuyears.neofavoriteitems.mixin;

import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = CombinedInvWrapper.class, remap = false)
public interface CombinedAccess {
    @Invoker("getIndexForSlot") int nfi$index(int slot);
    @Invoker("getSlotFromIndex") int nfi$localSlot(int slot, int index);
    @Invoker("getHandlerFromIndex") IItemHandlerModifiable nfi$handler(int index);
}
