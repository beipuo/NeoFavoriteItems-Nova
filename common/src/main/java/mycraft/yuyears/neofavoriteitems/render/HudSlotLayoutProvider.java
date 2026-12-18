package mycraft.yuyears.neofavoriteitems.render;

import java.util.function.Consumer;
import net.minecraft.entity.player.EntityPlayer;

/** Supplies complete HUD slot geometry, including slots that contain ItemStack.EMPTY. */
@FunctionalInterface
public interface HudSlotLayoutProvider {
    boolean collect(EntityPlayer player, int guiWidth, int guiHeight, Consumer<SlotRenderTarget> sink);
}
