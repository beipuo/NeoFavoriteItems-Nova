package mycraft.yuyears.neofavoriteitems.render;

import mycraft.yuyears.neofavoriteitems.ServerConfigAccess;
import mycraft.yuyears.neofavoriteitems.client.ClientInput;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiGraphics;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.integration.PlayerSlots;
import mycraft.yuyears.neofavoriteitems.render.pipeline.OverlayDrawEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Draw on either side of the actual item, including count/durability decorations. */
public final class NovaOverlayRenderer extends OverlayRenderer {
    public static final NovaOverlayRenderer INSTANCE = new NovaOverlayRenderer();
    private final OverlayDrawEngine engine = new OverlayDrawEngine();
    private final NfiGraphics hud = new NfiGraphics(0, 0);
    private boolean inHotbar;
    private ScaledResolution resolution;

    private NovaOverlayRenderer() {}

    public void clear() {
        engine.clearTextureCache();
        HudSlotProbe.clearObserved();
    }

    private boolean bypass() {
        return ServerConfigAccess.rules().lockBehavior.allowBypassWithKey && ClientInput.bypassHeld();
    }

    public void drawSlot(GuiContainer gui, Slot slot, Runnable original) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        int index = PlayerSlots.indexOf(slot, player);
        if (index < 0 || !slot.isEnabled() || slot.xPos < -1000 || slot.yPos < -1000) {
            original.run();
            return;
        }
        var target = SlotRenderTarget.standard(LogicalSlotIndex.of(index), slot.getHasStack(), slot.xPos, slot.yPos);
        var profile = resolveProfile(target, bypass(), ClientInput.lockHeld());
        if (profile == null) {
            original.run();
            return;
        }
        NfiGraphics graphics = new NfiGraphics(gui.getGuiLeft(), gui.getGuiTop());
        HudSlotProbe.enterGuiSlot();
        try {
            engine.renderOne(graphics, target, profile, OverlayRenderPhase.BELOW_ITEM);
            original.run();
            engine.renderOne(graphics, target, profile, OverlayRenderPhase.ABOVE_ITEM);
        } finally {
            HudSlotProbe.exitGuiSlot();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void beginHud(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) inHotbar = false;
        if (event.getType() != RenderGameOverlayEvent.ElementType.HOTBAR) return;
        Minecraft mc = Minecraft.getMinecraft();
        inHotbar = mc.player != null && !mc.player.isSpectator() && mc.getRenderViewEntity() == mc.player;
        resolution = event.getResolution();
        HudSlotProbe.clearObserved();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void cancelledHud(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.HOTBAR && event.isCanceled()) inHotbar = false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void endHud(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || !inHotbar) return;
        inHotbar = false;
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (player == null) return;
        // Layout providers can also supply empty slots not reached through the item renderer.
        HudSlotLayouts.collect(player, resolution.getScaledWidth(), resolution.getScaledHeight(), target -> {
            if (!HudSlotProbe.wasObserved(target.logicalSlot())) drawHud(target, OverlayRenderPhase.ALL);
        });
    }

    public void hotbar(int x, int y, EntityPlayer player, ItemStack stack, Runnable original) {
        if (!inHotbar || player != Minecraft.getMinecraft().player) {
            original.run();
            return;
        }
        int index = stack.isEmpty() ? -1 : HudSlotProbe.resolveIdentity(player.inventory.mainInventory, stack, 36);
        if (!stack.isEmpty() && stack == player.getHeldItemOffhand()) index = 40;
        if (index < 0) index = HotbarSlotLayout.slotAt(resolution.getScaledWidth(), resolution.getScaledHeight(), x, y);
        if (index < 0) {
            original.run();
            return;
        }
        var target = SlotRenderTarget.standard(LogicalSlotIndex.of(index), !stack.isEmpty(), x, y);
        HudSlotProbe.markObserved(target.logicalSlot(), x, y);
        drawHud(target, OverlayRenderPhase.BELOW_ITEM);
        original.run();
        drawHud(target, OverlayRenderPhase.ABOVE_ITEM);
    }

    public void drawExtraSlot(int index, int x, int y, boolean occupied, Runnable draw) {
        if (!LogicalSlotIndex.isValid(index)) {
            draw.run();
            return;
        }
        var target = SlotRenderTarget.standard(LogicalSlotIndex.of(index), occupied, x, y);
        drawHud(target, OverlayRenderPhase.BELOW_ITEM);
        draw.run();
        drawHud(target, OverlayRenderPhase.ABOVE_ITEM);
    }

    public void probe(ItemStack stack, int x, int y, OverlayRenderPhase phase) {
        if (!inHotbar || HudSlotProbe.insideGuiSlot()) return;
        HudSlotProbe.resolve(Minecraft.getMinecraft().player, stack).ifPresent(slot -> {
            if (HudSlotProbe.wasObserved(slot, x, y)) return;
            drawHud(SlotRenderTarget.standard(slot, true, x, y), phase);
            if (phase == OverlayRenderPhase.ABOVE_ITEM) HudSlotProbe.markObserved(slot, x, y);
        });
    }

    private void drawHud(SlotRenderTarget target, OverlayRenderPhase phase) {
        OverlayProfile profile = resolveHudProfile(target, bypass());
        if (profile != null) engine.renderOne(hud, target, profile, phase);
    }
}
