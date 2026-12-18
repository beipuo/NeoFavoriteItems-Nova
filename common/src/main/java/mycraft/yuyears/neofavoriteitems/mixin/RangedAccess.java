package mycraft.yuyears.neofavoriteitems.mixin;

import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.RangedWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = RangedWrapper.class, remap = false)
public interface RangedAccess {
    @Accessor("compose") IItemHandlerModifiable nfi$compose();
    @Accessor("minSlot") int nfi$minSlot();
}
