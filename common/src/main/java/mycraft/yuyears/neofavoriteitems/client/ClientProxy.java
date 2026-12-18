package mycraft.yuyears.neofavoriteitems.client;

import java.net.SocketAddress;
import java.nio.file.Path;
import java.util.UUID;
import mycraft.yuyears.neofavoriteitems.CommonProxy;
import mycraft.yuyears.neofavoriteitems.ConfigManager;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConstants;
import mycraft.yuyears.neofavoriteitems.PlatformFavoriteSupport;
import mycraft.yuyears.neofavoriteitems.ServerConfigAccess;
import mycraft.yuyears.neofavoriteitems.application.ClientFavoriteSyncService;
import mycraft.yuyears.neofavoriteitems.application.FavoriteLockRules;
import mycraft.yuyears.neofavoriteitems.application.FavoriteMovement;
import mycraft.yuyears.neofavoriteitems.network.FavoriteNetwork;
import mycraft.yuyears.neofavoriteitems.persistence.DataPersistenceManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

public final class ClientProxy extends CommonProxy {
    private final DataPersistenceManager storage = DataPersistenceManager.client();
    private NetHandlerPlayClient connection;
    private UUID playerId;
    private boolean authoritative;
    private boolean lastBypass;
    private String namespace;

    @Override
    public void initialize(Path gameDirectory) {
        storage.initialize(gameDirectory, null, false);
        PlatformFavoriteSupport.initializeClient(gameDirectory);
        ClientInput.register();
        MinecraftForge.EVENT_BUS.register(mycraft.yuyears.neofavoriteitems.render.NovaOverlayRenderer.INSTANCE);
        MinecraftForge.EVENT_BUS.register(this);
        ServerConfigAccess.configureClient(() -> authoritative, FavoriteNetwork::requestRules, FavoriteNetwork::editRules);
    }

    @Override
    public boolean isLocalPlayer(EntityPlayer player) {
        return player != null && player == Minecraft.getMinecraft().player;
    }

    @Override public boolean bypassHeld() { return ClientInput.bypassHeld(); }
    @Override public boolean localPersistence() { return !authoritative; }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        ConfigManager.getInstance().reloadIfChanged();
        if (mc.player == null || mc.world == null || mc.getConnection() == null) {
            disconnect();
            return;
        }
        connect(mc, false);
        syncBypass();
        if (!authoritative) {
            if (!FavoriteLockRules.canKeepEmptySlotLocked(ServerConfigAccess.rules())) FavoriteMovement.unlockEmpty(mc.player);
            if (mc.player.inventory.getItemStack().isEmpty()) FavoriteMovement.clear(mc.player);
        }
        ClientInput.tick(mc);
    }

    public void syncBypass() {
        boolean held = bypassHeld();
        if (authoritative && lastBypass != held) {
            FavoriteNetwork.bypass(held);
            lastBypass = held;
        }
    }

    @SubscribeEvent
    public void disconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            if (connection != null && connection.getNetworkManager() == event.getManager()) disconnect();
        });
    }

    private void connect(Minecraft mc, boolean receivedReply) {
        NetHandlerPlayClient next = mc.getConnection();
        UUID id = mc.player.getUniqueID();
        if (connection != next || !id.equals(playerId)) disconnect();
        boolean remote = receivedReply || authoritative || FavoriteNetwork.present(next.getNetworkManager());
        String address = remote ? null : address(mc, next);
        if (connection == next && authoritative == remote && java.util.Objects.equals(address, namespace)) return;

        disconnect();
        connection = next;
        playerId = id;
        namespace = address;
        authoritative = remote;
        FavoritesManager.getInstance().useClientState();
        if (remote) {
            if (!receivedReply) FavoriteNetwork.requestSync();
        } else {
            storage.setClientStorageNamespace(address);
            storage.loadData(playerId);
        }
    }

    private static String address(Minecraft mc, NetHandlerPlayClient handler) {
        var data = mc.getCurrentServerData();
        if (data != null && data.serverIP != null && !data.serverIP.isBlank()) return data.serverIP;
        SocketAddress address = handler.getNetworkManager().getRemoteAddress();
        return address == null ? NeoFavoriteItemsConstants.DEFAULT_SERVER_DIRECTORY
            : address.toString().replaceFirst("^/", "");
    }

    private void disconnect() {
        if (connection == null) return;
        FavoritesManager.getInstance().useClientState();
        if (!authoritative && playerId != null) storage.saveData(playerId);
        FavoritesManager.getInstance().clearPlayer();
        ClientFavoriteSyncService.resetSession();
        ServerConfigAccess.reset();
        ClientInput.reset();
        connection = null;
        playerId = null;
        authoritative = false;
        lastBypass = false;
        namespace = null;
    }

    @Override
    public void receive(INetHandler handler, FavoriteNetwork.Reply packet) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (handler != mc.getConnection() || mc.player == null || packet.type() == null) return;
            connect(mc, true);
            FavoritesManager.getInstance().useClientState();
            switch (packet.type()) {
                case FULL -> ClientFavoriteSyncService.applyFullSync(packet.revision(), packet.added());
                case CHANGE -> {
                    if (ClientFavoriteSyncService.applyIncrementalSync(packet.revision(), packet.added(), packet.removed())
                        == ClientFavoriteSyncService.ApplyResult.GAP) FavoriteNetwork.requestSync();
                }
                case RULES -> {
                    ServerConfigAccess.updateRules(packet.rules());
                    ServerConfigAccess.receive(true, packet.canEdit(), packet.rules());
                }
            }
        });
    }
}
