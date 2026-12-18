package mycraft.yuyears.neofavoriteitems.application;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/** Loader-neutral input for optional inventory compatibility hooks. */
public record InventoryMutationContext(
    EntityPlayerMP player,
    int inventoryIndex,
    ItemStack stack,
    Direction direction,
    Source source
) {
    public enum Direction { EXTRACT, INSERT }
    public enum Source { EXTERNAL_TRANSFER, RECIPE_TRANSFER, AUTOMATION }
}
