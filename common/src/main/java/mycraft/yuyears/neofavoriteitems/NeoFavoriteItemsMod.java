package mycraft.yuyears.neofavoriteitems;

import java.nio.file.Path;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import mycraft.yuyears.neofavoriteitems.network.FavoriteNetwork;
import mycraft.yuyears.neofavoriteitems.persistence.DataPersistenceManager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid = NeoFavoriteItemsMod.MOD_ID, name = "Neo Favorite Items - Nova",
    acceptedMinecraftVersions = "[1.12.2]", acceptableRemoteVersions = "*",
    guiFactory = "mycraft.yuyears.neofavoriteitems.client.ConfigGuiFactory", useMetadata = true)
public final class NeoFavoriteItemsMod {
    public static final String MOD_ID = "neo_favorite_items";

    @SidedProxy(clientSide = "mycraft.yuyears.neofavoriteitems.client.ClientProxy",
                serverSide = "mycraft.yuyears.neofavoriteitems.CommonProxy")
    public static CommonProxy proxy;

    private Path gameDirectory;
    private MinecraftServer server;
    private ServerRulesSnapshot lastRules;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Path config = event.getModConfigurationDirectory().toPath().toAbsolutePath().normalize();
        gameDirectory = config.getParent();
        ConfigManager.getInstance().initialize(config);
        FavoriteNetwork.register();
        MinecraftForge.EVENT_BUS.register(this);
        proxy.initialize(gameDirectory);
    }

    @Mod.EventHandler
    public void start(FMLServerStartingEvent event) {
        server = event.getServer();
        Path world = server.getWorld(0).getSaveHandler().getWorldDirectory().toPath();
        DataPersistenceManager.getInstance().initialize(gameDirectory, world.toAbsolutePath().normalize(), true);
        lastRules = ServerRulesSnapshot.from(ConfigManager.getInstance().getConfig());
    }

    @Mod.EventHandler
    public void stop(FMLServerStoppingEvent event) {
        if (server == null) return;
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            ServerFavoriteService.logout(player);
        }
        DataPersistenceManager.getInstance().saveAllData();
        ServerFavoriteService.stop();
        lastRules = null;
        server = null;
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP player) ServerFavoriteService.login(player);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP player) ServerFavoriteService.logout(player);
    }

    @SubscribeEvent
    public void onClone(Clone event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP player && event.isWasDeath()) {
            ServerFavoriteService.cloneAfterDeath(event.getOriginal(), player);
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP player) FavoriteNetwork.sendFull(player);
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP player) FavoriteNetwork.sendFull(player);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || server == null) return;
        ConfigManager manager = ConfigManager.getInstance();
        manager.reloadIfChanged();
        ServerRulesSnapshot current = ServerRulesSnapshot.from(manager.getConfig());
        if (!current.equals(lastRules)) {
            lastRules = current;
            for (EntityPlayerMP player : server.getPlayerList().getPlayers()) FavoriteNetwork.sendRules(player);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof EntityPlayerMP player) {
            ServerFavoriteService.tick(player);
        }
    }
}
