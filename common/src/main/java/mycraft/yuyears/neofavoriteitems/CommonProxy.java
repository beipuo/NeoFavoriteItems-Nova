package mycraft.yuyears.neofavoriteitems;

import java.nio.file.Path;
import mycraft.yuyears.neofavoriteitems.network.FavoriteNetwork;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.INetHandler;

/** No references to Minecraft client classes on a dedicated server. */
public class CommonProxy {
    public void initialize(Path gameDirectory) {}
    public void receive(INetHandler connection, FavoriteNetwork.Reply message) {}
    public boolean isLocalPlayer(EntityPlayer player) { return false; }
    public boolean bypassHeld() { return false; }
    public boolean localPersistence() { return false; }
}
