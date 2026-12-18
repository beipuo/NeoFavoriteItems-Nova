package mycraft.yuyears.neofavoriteitems.client;

import java.util.BitSet;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConstants;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import mycraft.yuyears.neofavoriteitems.ServerConfigAccess;
import mycraft.yuyears.neofavoriteitems.application.FavoriteLockRules;
import mycraft.yuyears.neofavoriteitems.application.InventoryGuard;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.integration.PlayerSlots;
import mycraft.yuyears.neofavoriteitems.mixin.client.ContainerAccess;
import mycraft.yuyears.neofavoriteitems.network.FavoriteNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

public final class ClientInput {
    private static final KeyBinding LOCK = key(NeoFavoriteItemsConstants.LOCK_OPERATION_KEY_ID,
        NeoFavoriteItemsConstants.DEFAULT_LOCK_OPERATION_KEY_CODE);
    private static final KeyBinding TOGGLE = key("key.neo_favorite_items.toggle_hovered", Keyboard.KEY_NONE);
    private static final KeyBinding BYPASS = key(NeoFavoriteItemsConstants.BYPASS_LOCK_KEY_ID,
        NeoFavoriteItemsConstants.DEFAULT_BYPASS_LOCK_KEY_CODE);
    private static final KeyBinding CONFIG = key(NeoFavoriteItemsConstants.CONFIG_UI_KEY_ID,
        NeoFavoriteItemsConstants.DEFAULT_CONFIG_UI_KEY_CODE);
    private static final KeyBinding[] ROW_KEYS = new KeyBinding[3];
    private static final BitSet VISITED = new BitSet(41);
    private static GuiContainer dragScreen;
    private static int dragButton = -1;

    private ClientInput() {}

    private static KeyBinding key(String id, int code) {
        return new KeyBinding(id, code, NeoFavoriteItemsConstants.KEY_CATEGORY);
    }

    public static void register() {
        ClientRegistry.registerKeyBinding(LOCK);
        ClientRegistry.registerKeyBinding(TOGGLE);
        ClientRegistry.registerKeyBinding(BYPASS);
        ClientRegistry.registerKeyBinding(CONFIG);
        for (int i = 0; i < ROW_KEYS.length; i++) {
            ROW_KEYS[i] = key("key.neo_favorite_items.row_" + (i + 1), Keyboard.KEY_NONE);
            ClientRegistry.registerKeyBinding(ROW_KEYS[i]);
        }
        MinecraftForge.EVENT_BUS.register(new ClientInput());
    }

    public static boolean capturingMouse() { return dragScreen != null; }

    public static void reset() {
        dragScreen = null;
        dragButton = -1;
        VISITED.clear();
    }

    public static void tick(Minecraft mc) {
        if (dragScreen != mc.currentScreen || dragButton >= 0 && !Mouse.isButtonDown(dragButton)) reset();
        if (CONFIG.isPressed() && mc.currentScreen == null) NeoFavoriteItemsConfigScreen.open(mc);
        for (int i = 0; i < ROW_KEYS.length; i++) {
            if (ROW_KEYS[i].isPressed() && mc.currentScreen == null && !NeoFavoriteItemsMod.proxy.localPersistence()) {
                FavoriteNetwork.swapRow(i + 1, 0x1ff);
            }
        }
    }

    private static boolean held(KeyBinding key) {
        int code = key.getKeyCode();
        if (!Display.isActive() || code == Keyboard.KEY_NONE || !key.isActiveAndMatches(code)) return false;
        if (code < 0) return code >= -100 && code + 100 < Mouse.getButtonCount() && Mouse.isButtonDown(code + 100);
        return code < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(code);
    }

    public static boolean lockHeld() { return held(LOCK); }
    public static boolean bypassHeld() { return held(BYPASS); }

    public static void syncBypass() {
        if (NeoFavoriteItemsMod.proxy instanceof ClientProxy proxy) proxy.syncBypass();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void mouse(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (!(event.getGui() instanceof GuiContainer gui)) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;
        syncBypass();
        int button = Mouse.getEventButton();
        int x = Mouse.getEventX() * gui.width / mc.displayWidth;
        int y = gui.height - Mouse.getEventY() * gui.height / mc.displayHeight - 1;
        if (dragScreen == gui && dragButton >= 0) {
            if (button == dragButton && !Mouse.getEventButtonState()) {
                reset();
            } else if (lockHeld()) {
                visit(gui, x, y);
            }
            event.setCanceled(true);
            return;
        }
        if (Mouse.getEventButtonState() && beginGesture(gui, x, y, button)) event.setCanceled(true);
    }

    public static boolean beginGesture(GuiContainer gui, int x, int y, int button) {
        if (button < 0 || Minecraft.getMinecraft().player == null) return false;
        if (TOGGLE.isActiveAndMatches(button - 100)) return toggleAt(gui, x, y);
        if ((button != 0 && button != 1) || !lockHeld() || indexAt(gui, x, y) < 0) return false;
        reset();
        dragScreen = gui;
        dragButton = button;
        visit(gui, x, y);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void keyboard(GuiScreenEvent.KeyboardInputEvent.Pre event) {
        if (!(event.getGui() instanceof GuiContainer gui) || !Keyboard.getEventKeyState() || Keyboard.isRepeatEvent()) return;
        syncBypass();
        if (dragScreen != null || !TOGGLE.isActiveAndMatches(Keyboard.getEventKey())) return;
        Minecraft mc = Minecraft.getMinecraft();
        int x = Mouse.getX() * gui.width / mc.displayWidth;
        int y = gui.height - Mouse.getY() * gui.height / mc.displayHeight - 1;
        if (toggleAt(gui, x, y)) event.setCanceled(true);
    }

    private static boolean toggleAt(GuiContainer gui, int x, int y) {
        int index = indexAt(gui, x, y);
        if (index < 0) return false;
        toggle(index);
        return true;
    }

    private static int indexAt(GuiContainer gui, int x, int y) {
        Slot slot = ((ContainerAccess) gui).nfi$slotAt(x, y);
        return PlayerSlots.indexOf(slot, Minecraft.getMinecraft().player);
    }

    private static void visit(GuiContainer gui, int x, int y) {
        int index = indexAt(gui, x, y);
        if (index >= 0 && !VISITED.get(index)) {
            VISITED.set(index);
            toggle(index);
        }
    }

    private static void toggle(int index) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (player == null || player.isSpectator()) return;
        FavoritesManager manager = FavoritesManager.getInstance();
        manager.useClientState();
        if (!FavoriteLockRules.canToggleFavorite(manager.isSlotFavorite(index),
            !player.inventory.getStackInSlot(index).isEmpty(), ServerConfigAccess.rules())) {
            ClientInteractionFeedback.playDeniedSound();
            return;
        }
        manager.toggleSlotFavorite(index);
        if (!NeoFavoriteItemsMod.proxy.localPersistence()) FavoriteNetwork.toggle(index);
        ClientInteractionFeedback.toggled(index);
    }

    /** Also covers simulated clicks sent directly by Mouse Tweaks and custom containers. */
    public static boolean handle(Container menu, Slot slot, int id, int button, ClickType type, EntityPlayer player) {
        if (player == null || menu == null || player != Minecraft.getMinecraft().player) return false;
        syncBypass();
        if (slot == null && id >= 0 && id < menu.inventorySlots.size()) slot = menu.inventorySlots.get(id);
        int index = PlayerSlots.indexOf(slot, player);
        if (index >= 0 && lockHeld() && (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE)) {
            if (dragScreen == null || !VISITED.get(index)) {
                if (dragScreen != null) VISITED.set(index);
                toggle(index);
            }
            return true;
        }
        if (index >= 9 && index < 36 && type == ClickType.SWAP && button >= 0 && button < 9
            && lockHeld() && !NeoFavoriteItemsMod.proxy.localPersistence() && player.inventory.getItemStack().isEmpty()) {
            FavoriteNetwork.swapSlot(index, button);
            return true;
        }
        if (dragScreen != null) return true;
        boolean denied = type == ClickType.QUICK_MOVE && GuiScreen.isShiftKeyDown()
            && InventoryGuard.denied(player, index, InteractionType.SHIFT_CLICK);
        if (type == ClickType.SWAP && slot != null) {
            denied |= InventoryGuard.cancelSwap(player, index, button, slot.getHasStack());
        } else if (id >= 0 && id < menu.inventorySlots.size() && menu.getSlot(id) == slot) {
            denied |= InventoryGuard.cancelClick(menu, id, button, type, player);
        } else if (index >= 0) {
            denied |= InventoryGuard.denied(player, index, switch (type) {
                case THROW -> InteractionType.DROP;
                case QUICK_CRAFT -> InteractionType.DRAG;
                case QUICK_MOVE -> InteractionType.QUICK_MOVE;
                default -> InteractionType.CLICK;
            });
        }
        if (denied) ClientInteractionFeedback.playDeniedSound();
        return denied;
    }
}
