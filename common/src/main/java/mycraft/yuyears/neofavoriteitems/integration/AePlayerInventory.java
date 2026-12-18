package mycraft.yuyears.neofavoriteitems.integration;

import net.minecraft.entity.player.InventoryPlayer;

/** Implemented only by AE2 Supergiant's player-backed internal inventory. */
public interface AePlayerInventory {
    InventoryPlayer nfi$owner();
}
