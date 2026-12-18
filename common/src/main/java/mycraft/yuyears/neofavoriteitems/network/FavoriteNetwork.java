package mycraft.yuyears.neofavoriteitems.network;

import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;
import mycraft.yuyears.neofavoriteitems.ConfigManager;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConstants;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import mycraft.yuyears.neofavoriteitems.ServerRulesSnapshot;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetworkManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.handshake.NetworkDispatcher;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** The channel name includes the wire version. No probe packets are sent to vanilla peers. */
public final class FavoriteNetwork {
    private static final String CHANNEL_NAME = "NFI|Nova" + NeoFavoriteItemsConstants.NETWORK_PROTOCOL_VERSION;
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL_NAME);
    private static final Set<NetworkManager> PEERS =
        Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private FavoriteNetwork() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new FavoriteNetwork());
        CHANNEL.registerMessage((Request request, net.minecraftforge.fml.common.network.simpleimpl.MessageContext context) -> {
            var handler = context.getServerHandler();
            handler.player.getServerWorld().addScheduledTask(() -> {
                EntityPlayerMP player = handler.player;
                if (player.connection == handler && handler.netManager.isChannelOpen()
                    && ServerFavoriteService.active(player)) request.apply(player);
            });
            return null;
        }, Request.class, 0, Side.SERVER);
        CHANNEL.registerMessage((Reply reply, net.minecraftforge.fml.common.network.simpleimpl.MessageContext context) -> {
            NeoFavoriteItemsMod.proxy.receive(context.netHandler, reply);
            return null;
        }, Reply.class, 1, Side.CLIENT);
    }

    @SubscribeEvent
    public void registration(FMLNetworkEvent.CustomPacketRegistrationEvent<?> event) {
        if (!event.getRegistrations().contains(CHANNEL_NAME)) return;
        if ("REGISTER".equals(event.getOperation())) PEERS.add(event.getManager());
        else PEERS.remove(event.getManager());
    }

    public static boolean present(NetworkManager connection) {
        return connection != null && (connection.isLocalChannel() || PEERS.contains(connection));
    }

    public static boolean supports(EntityPlayerMP player) {
        if (player.connection == null) return false;
        NetworkManager connection = player.connection.netManager;
        if (present(connection)) return true;
        // The server can also consult the FML handshake if registration preceded the event listener.
        NetworkDispatcher dispatcher = NetworkDispatcher.get(connection);
        return dispatcher != null && dispatcher.getModList().containsKey(NeoFavoriteItemsMod.MOD_ID);
    }

    public static void sendFull(EntityPlayerMP player) {
        if (ServerFavoriteService.active(player)) {
            CHANNEL.sendTo(new Reply(Type.FULL, ServerFavoriteService.currentRevision(player),
                mask(ServerFavoriteService.getFavoritesFor(player)), 0, null, false), player);
        }
    }

    public static void sendChange(EntityPlayerMP player, int index, boolean locked, long revision) {
        long changed = 1L << index;
        CHANNEL.sendTo(new Reply(Type.CHANGE, revision, locked ? changed : 0, locked ? 0 : changed,
            null, false), player);
    }

    public static void sendRules(EntityPlayerMP player) {
        if (ServerFavoriteService.active(player)) {
            CHANNEL.sendTo(new Reply(Type.RULES, 0, 0, 0, ServerRulesSnapshot.from(
                ConfigManager.getInstance().getConfig()), player.canUseCommand(2, NeoFavoriteItemsMod.MOD_ID)), player);
        }
    }

    private static long mask(Set<Integer> slots) {
        long mask = 0;
        for (int slot : slots) if (LogicalSlotIndex.isValid(slot)) mask |= 1L << slot;
        return mask;
    }

    private static Set<Integer> slots(long bits) {
        Set<Integer> values = new HashSet<>();
        for (int i = 0; i <= LogicalSlotIndex.MAX_INDEX; i++) {
            if ((bits & (1L << i)) != 0) values.add(i);
        }
        return values;
    }

    public enum Type { FULL, CHANGE, RULES }
    private enum Action { SYNC, TOGGLE, BYPASS, RULES, EDIT_RULES, SWAP_ROW, SWAP_SLOT }

    public static void requestSync() { send(new Request(Action.SYNC)); }
    public static void requestRules() { send(new Request(Action.RULES)); }
    public static void editRules(ServerRulesSnapshot rules) {
        Request packet = new Request(Action.EDIT_RULES);
        packet.rules = rules;
        send(packet);
    }
    public static void toggle(int slot) { send(new Request(Action.TOGGLE, slot, 0)); }
    public static void bypass(boolean held) { send(new Request(Action.BYPASS, held ? 1 : 0, 0)); }
    public static void swapRow(int row, int mask) { send(new Request(Action.SWAP_ROW, row, mask)); }
    public static void swapSlot(int slot, int hotbar) { send(new Request(Action.SWAP_SLOT, slot, hotbar)); }

    private static void send(Request request) {
        if (!NeoFavoriteItemsMod.proxy.localPersistence()) CHANNEL.sendToServer(request);
    }

    public static final class Request implements IMessage {
        private Action action;
        private int first;
        private int second;
        private ServerRulesSnapshot rules;

        public Request() {}
        private Request(Action action) { this(action, 0, 0); }
        private Request(Action action, int first, int second) {
            this.action = action;
            this.first = first;
            this.second = second;
        }

        @Override
        public void toBytes(ByteBuf out) {
            out.writeByte(action.ordinal());
            switch (action) {
                case TOGGLE, BYPASS -> out.writeByte(first);
                case EDIT_RULES -> rules.write(out);
                case SWAP_ROW, SWAP_SLOT -> out.writeByte(first).writeShort(second);
                default -> {}
            }
        }

        @Override
        public void fromBytes(ByteBuf in) {
            if (!in.isReadable()) return;
            int id = in.readUnsignedByte();
            if (id >= Action.values().length) return;
            Action requested = Action.values()[id];
            int size = switch (requested) {
                case TOGGLE, BYPASS -> 1;
                case EDIT_RULES -> 13;
                case SWAP_ROW, SWAP_SLOT -> 3;
                default -> 0;
            };
            if (in.readableBytes() != size) return;
            action = requested;
            switch (action) {
                case TOGGLE, BYPASS -> first = in.readUnsignedByte();
                case EDIT_RULES -> rules = ServerRulesSnapshot.read(in);
                case SWAP_ROW, SWAP_SLOT -> {
                    first = in.readUnsignedByte();
                    second = in.readUnsignedShort();
                }
                default -> {}
            }
        }

        private void apply(EntityPlayerMP player) {
            if (action == null) return;
            switch (action) {
                case SYNC -> {
                    sendFull(player);
                    sendRules(player);
                }
                case TOGGLE -> ServerFavoriteService.toggleFavorite(player, first);
                case BYPASS -> ServerFavoriteService.updateBypassState(player, first == 1);
                case RULES -> sendRules(player);
                case EDIT_RULES -> {
                    if (player.canUseCommand(2, NeoFavoriteItemsMod.MOD_ID)) {
                        ConfigManager config = ConfigManager.getInstance();
                        synchronized (config) {
                            rules.applyTo(config.getConfig());
                            config.saveServerConfig();
                        }
                    }
                    sendRules(player);
                }
                case SWAP_ROW -> ServerFavoriteService.executeHotbarRowSwap(player, first, second);
                case SWAP_SLOT -> ServerFavoriteService.executeHotbarSwap(player, first, second);
            }
        }
    }

    public static final class Reply implements IMessage {
        private Type type;
        private long revision;
        private long added;
        private long removed;
        private ServerRulesSnapshot rules;
        private boolean canEdit;

        public Reply() {}
        private Reply(Type type, long revision, long added, long removed, ServerRulesSnapshot rules, boolean canEdit) {
            this.type = type;
            this.revision = revision;
            this.added = added;
            this.removed = removed;
            this.rules = rules;
            this.canEdit = canEdit;
        }

        @Override
        public void toBytes(ByteBuf out) {
            out.writeByte(type.ordinal());
            if (type == Type.RULES) {
                out.writeBoolean(canEdit);
                rules.write(out);
            } else {
                out.writeLong(revision).writeLong(added);
                if (type == Type.CHANGE) out.writeLong(removed);
            }
        }

        @Override
        public void fromBytes(ByteBuf in) {
            if (!in.isReadable()) return;
            int id = in.readUnsignedByte();
            if (id >= Type.values().length) return;
            Type kind = Type.values()[id];
            if (in.readableBytes() != (kind == Type.RULES ? 14 : kind == Type.FULL ? 16 : 24)) return;
            type = kind;
            if (kind == Type.RULES) {
                canEdit = in.readBoolean();
                rules = ServerRulesSnapshot.read(in);
            } else {
                revision = in.readLong();
                added = in.readLong();
                if (kind == Type.CHANGE) removed = in.readLong();
            }
        }

        public Type type() { return type; }
        public long revision() { return revision; }
        public Set<Integer> added() { return slots(added); }
        public Set<Integer> removed() { return slots(removed); }
        public ServerRulesSnapshot rules() { return rules; }
        public boolean canEdit() { return canEdit; }
    }
}
