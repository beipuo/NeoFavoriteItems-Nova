package mycraft.yuyears.neofavoriteitems.application;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import mycraft.yuyears.neofavoriteitems.ConfigManager;
import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.network.FavoriteNetwork;
import mycraft.yuyears.neofavoriteitems.persistence.DataPersistenceManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;

/** A session belongs to a negotiated connection. Unmodded and fake players stay vanilla. */
public final class ServerFavoriteService {
    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final FavoritesManager FAVORITES = FavoritesManager.getInstance();

    private static final class Session {
        long revision;
        long correctedAt = Long.MIN_VALUE;
        boolean bypass;
    }

    private ServerFavoriteService() {}

    public static void login(EntityPlayerMP player) {
        if (player instanceof FakePlayer || !FavoriteNetwork.supports(player)) return;
        UUID id = player.getUniqueID();
        Session session = SESSIONS.computeIfAbsent(id, ignored -> new Session());
        FAVORITES.setPlayer(id);
        DataPersistenceManager.getInstance().loadData(id);
        FavoriteNetwork.sendFull(player);
        FavoriteNetwork.sendRules(player);
    }

    public static void logout(EntityPlayerMP player) {
        UUID id = player.getUniqueID();
        if (player instanceof FakePlayer || SESSIONS.remove(id) == null) return;
        FAVORITES.setPlayer(id);
        DataPersistenceManager.getInstance().saveData(id);
        FAVORITES.removePlayer(id);
        FAVORITES.clearPlayer();
        FavoriteMovement.clear(player);
    }

    public static void stop() {
        for (UUID player : SESSIONS.keySet()) FAVORITES.removePlayer(player);
        SESSIONS.clear();
    }

    public static boolean active(EntityPlayer player) {
        return player instanceof EntityPlayerMP && !(player instanceof FakePlayer)
            && SESSIONS.containsKey(player.getUniqueID());
    }

    public static void toggleFavorite(EntityPlayerMP player, int index) {
        Session session = SESSIONS.get(player.getUniqueID());
        if (session == null) return;
        FAVORITES.setPlayer(player.getUniqueID());
        if (!LogicalSlotIndex.isValid(index) || !player.isEntityAlive() || player.isSpectator()
            || !FavoriteLockRules.canToggleFavorite(FAVORITES.isSlotFavorite(index),
                !player.inventory.getStackInSlot(index).isEmpty(), ConfigManager.getInstance().getConfig())) {
            FavoriteNetwork.sendFull(player);
            return;
        }
        FAVORITES.toggleSlotFavorite(index);
        DataPersistenceManager.getInstance().cacheData(player.getUniqueID());
        FavoriteNetwork.sendChange(player, index, FAVORITES.isSlotFavorite(index), ++session.revision);
    }

    public static long currentRevision(EntityPlayerMP player) {
        Session session = SESSIONS.get(player.getUniqueID());
        return session == null ? 0 : session.revision;
    }

    public static Set<Integer> getFavoritesFor(EntityPlayerMP player) {
        FAVORITES.setPlayer(player.getUniqueID());
        return FAVORITES.getFavoriteSlots();
    }

    public static void markFavoriteStateChanged(EntityPlayer player, String reason) {
        if (!(player instanceof EntityPlayerMP serverPlayer)) return;
        Session session = SESSIONS.get(serverPlayer.getUniqueID());
        if (session == null) return;
        FAVORITES.setPlayer(serverPlayer.getUniqueID());
        DataPersistenceManager.getInstance().cacheData(serverPlayer.getUniqueID());
        ++session.revision;
        DebugLogger.debug("Favorite state changed: player={} reason={} revision={}",
            serverPlayer.getName(), reason, session.revision);
        FavoriteNetwork.sendFull(serverPlayer);
    }

    public static void updateBypassState(EntityPlayerMP player, boolean held) {
        Session session = SESSIONS.get(player.getUniqueID());
        if (session != null) session.bypass = held;
    }

    public static boolean bypassHeld(EntityPlayer player) {
        Session session = player instanceof EntityPlayerMP ? SESSIONS.get(player.getUniqueID()) : null;
        return session != null && session.bypass;
    }

    public static void correct(EntityPlayerMP player) {
        Session session = SESSIONS.get(player.getUniqueID());
        if (session == null || session.correctedAt == player.world.getTotalWorldTime()) return;
        session.correctedAt = player.world.getTotalWorldTime();
        player.sendContainerToPlayer(player.openContainer);
        if (player.openContainer != player.inventoryContainer) player.sendContainerToPlayer(player.inventoryContainer);
        FavoriteNetwork.sendFull(player);
    }

    public static void tick(EntityPlayerMP player) {
        if (!active(player) || !player.isEntityAlive()) return;
        if (player.inventory.getItemStack().isEmpty()) FavoriteMovement.clear(player);
        if (FavoriteLockRules.canKeepEmptySlotLocked(ConfigManager.getInstance().getConfig())) return;
        if (FavoriteMovement.unlockEmpty(player)) markFavoriteStateChanged(player, "empty");
    }

    public static void runWithInventoryGuardsBypassed(EntityPlayer player, Runnable action) {
        UUID id = player.getUniqueID();
        ScopedPlayerOperationService.beginInventoryGuardBypass(id);
        try {
            action.run();
        } finally {
            ScopedPlayerOperationService.endInventoryGuardBypass(id);
        }
    }

    /** Called specifically around the vanilla death drop, after the vanishing curse has run. */
    public static void dropOnDeath(InventoryPlayer inventory, Runnable drop) {
        if (!active(inventory.player) || !ConfigManager.getInstance().getConfig().deathBehavior.preserveLockedSlotContents) {
            drop.run();
            return;
        }
        runWithInventoryGuardsBypassed(inventory.player, () -> {
            FAVORITES.setPlayer(inventory.player.getUniqueID());
            Map<Integer, ItemStack> saved = new java.util.HashMap<>();
            try {
                for (int index : FAVORITES.getFavoriteSlots()) {
                    ItemStack stack = inventory.getStackInSlot(index);
                    if (stack.isEmpty()) continue;
                    saved.put(index, stack.copy());
                    inventory.setInventorySlotContents(index, ItemStack.EMPTY);
                }
                drop.run();
            } finally {
                saved.forEach(inventory::setInventorySlotContents);
            }
        });
    }

    public static void cloneAfterDeath(EntityPlayer original, EntityPlayerMP player) {
        if (!(original instanceof EntityPlayerMP oldPlayer)
            || player == null || player instanceof FakePlayer
            || !SESSIONS.containsKey(oldPlayer.getUniqueID())
            || !FavoriteNetwork.supports(player)) {
            return;
        }

        UUID oldId = oldPlayer.getUniqueID();
        UUID newId = player.getUniqueID();
        Session oldSession = SESSIONS.get(oldId);
        Session newSession = new Session();
        newSession.revision = oldSession.revision;
        newSession.bypass = oldSession.bypass;
        SESSIONS.put(newId, newSession);

        FAVORITES.setPlayer(oldId);
        Set<LogicalSlotIndex> oldFavorites = FAVORITES.getFavoriteLogicalSlots();
        FAVORITES.setPlayer(newId);
        FAVORITES.setFavoriteSlots(oldFavorites);

        boolean keepInventory = player.world.getGameRules().getBoolean("keepInventory") || original.isSpectator();
        if (!keepInventory) {
            if (ConfigManager.getInstance().getConfig().deathBehavior.preserveLockedSlotContents) {
                runWithInventoryGuardsBypassed(player, () -> {
                    for (LogicalSlotIndex slot : oldFavorites) {
                        int index = slot.value();
                        ItemStack saved = original.inventory.getStackInSlot(index);
                        if (saved.isEmpty()) continue;
                        ItemStack existing = player.inventory.getStackInSlot(index);
                        if (ItemStack.areItemStacksEqual(existing, saved)) continue;
                        player.inventory.setInventorySlotContents(index, saved.copy());
                        if (!existing.isEmpty()) player.inventory.placeItemBackInInventory(player.world, existing);
                    }
                });
            } else {
                FAVORITES.clearFavorites();
            }
        }

        FAVORITES.setPlayer(newId);
        DataPersistenceManager.getInstance().cacheData(newId);
        DebugLogger.debug("Transferred favorite state across respawn: old={} new={} slots={} keepInventory={}",
            oldId, newId, FAVORITES.getFavoriteSlots(), keepInventory);
    }

    public static void executeHotbarRowSwap(EntityPlayerMP player, int row, int mask) {
        HotbarRowSwapCompatService.createPlan(row, mask).ifPresent(plan -> {
            if (player.openContainer == player.inventoryContainer) swapPairs(player, plan.slotPairs());
        });
    }

    public static void executeHotbarSwap(EntityPlayerMP player, int index, int hotbar) {
        if (index >= 9 && index < 36 && hotbar >= 0 && hotbar < 9) {
            swapPairs(player, new int[]{index, hotbar});
        }
    }

    private static void swapPairs(EntityPlayerMP player, int[] pairs) {
        if (!active(player) || !player.isEntityAlive() || player.isSpectator()
            || !player.inventory.getItemStack().isEmpty() || !player.openContainer.getCanCraft(player)
            || !InstantSwapCompatService.areHotbarMainInventoryPairs(pairs)) return;
        Set<Integer> before = getFavoritesFor(player);
        Set<Integer> after = FavoriteSlotTransferHelper.movePairs(before, pairs);
        runWithInventoryGuardsBypassed(player, () -> {
            for (int i = 0; i < pairs.length; i += 2) {
                int a = pairs[i], b = pairs[i + 1];
                ItemStack stack = player.inventory.getStackInSlot(a);
                player.inventory.setInventorySlotContents(a, player.inventory.getStackInSlot(b));
                player.inventory.setInventorySlotContents(b, stack);
                FAVORITES.setSlotFavorite(a, after.contains(a));
                FAVORITES.setSlotFavorite(b, after.contains(b));
            }
        });
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        if (player.openContainer != player.inventoryContainer) player.openContainer.detectAndSendChanges();
        if (!before.equals(after)) markFavoriteStateChanged(player, "hotbar swap");
    }

    public static boolean shouldPreventInventoryRemove(InventoryPlayer inventory, int index) {
        return InventoryGuard.external(inventory, index);
    }

    public static boolean shouldPreventInventoryReceive(InventoryPlayer inventory, int index, ItemStack stack) {
        return stack != null && !stack.isEmpty() && InventoryGuard.external(inventory, index);
    }

    public static boolean shouldProtectInventorySlotForExternalMove(InventoryPlayer inventory, int index) {
        return InventoryGuard.external(inventory, index);
    }
}
