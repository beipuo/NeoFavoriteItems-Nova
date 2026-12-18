package mycraft.yuyears.neofavoriteitems.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import mycraft.yuyears.neofavoriteitems.client.BogoClientLocks;
import mycraft.yuyears.neofavoriteitems.client.ClientInput;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.cleanroommc.bogosorter.common.network.NetworkHandler", remap = false)
public abstract class BogoClientPacketMixin {
    @WrapOperation(method = "sendToServer", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraftforge/fml/common/network/simpleimpl/SimpleNetworkWrapper;sendToServer(Lnet/minecraftforge/fml/common/network/simpleimpl/IMessage;)V"))
    private static void nfi$syncLocks(SimpleNetworkWrapper channel, IMessage packet, Operation<Void> original) {
        ClientInput.syncBypass();
        if (NeoFavoriteItemsMod.proxy.localPersistence()) {
            BogoClientLocks.send(channel, packet, () -> original.call(channel, packet));
        } else {
            original.call(channel, packet);
        }
    }
}
