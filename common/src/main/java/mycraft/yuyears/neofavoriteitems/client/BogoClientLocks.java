package mycraft.yuyears.neofavoriteitems.client;

import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.common.util.ReflectionHelper;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.SorterSlots;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

/** On a Bogo-only server, bracket the sort with Bogo's own slot mask packets.
 * Never persist NFI favorites to Bogo's client capability. */
public final class BogoClientLocks {
    private BogoClientLocks() {}

    public static void send(SimpleNetworkWrapper channel, IMessage packet, Runnable send) {
        String action = packet.getClass().getSimpleName();
        var player = Minecraft.getMinecraft().player;
        if (player == null || !action.equals("CSort") && !action.equals("CShortcut")) {
            send.run();
            return;
        }
        long mask = 0;
        if (action.equals("CShortcut")) {
            Integer id = ReflectionHelper.readIntField(packet, "slotNumber");
            if (id != null && id >= 0 && id < player.openContainer.inventorySlots.size()
                && SorterSlots.locked(player.openContainer.getSlot(id), InteractionType.QUICK_MOVE)) {
                ClientInteractionFeedback.playDeniedSound();
                return;
            }
        }
        for (int index : FavoritesManager.getInstance().getFavoriteSlots()) {
            if (index < 36 && InventoryGuard.external(player.inventory, index)) mask |= 1L << index;
        }
        if (mask == 0) {
            send.run();
            return;
        }
        IMessage apply;
        IMessage restore;
        try {
            Class<?> locks = Class.forName("com.cleanroommc.bogosorter.common.lock.SlotLock");
            Object client = locks.getMethod("getClientCap").invoke(null);
            long current = (long) client.getClass().getMethod("getLockedSlots").invoke(client);
            var constructor = Class.forName("com.cleanroommc.bogosorter.common.network.UpdateSlotLock")
                .asSubclass(IMessage.class).getConstructor(long.class);
            apply = constructor.newInstance(current | mask);
            restore = constructor.newInstance(current);
        } catch (ReflectiveOperationException | LinkageError failure) {
            DebugLogger.warn("Unable to scope BogoSorter locks: {}", failure.toString());
            ClientInteractionFeedback.playDeniedSound();
            return;
        }
        channel.sendToServer(apply);
        try {
            send.run();
        } finally {
            channel.sendToServer(restore);
        }
    }
}
