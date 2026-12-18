package mycraft.yuyears.neofavoriteitems.client.ui;

import java.nio.IntBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** Coordinates are local to the current GUI matrix. GL scissors use absolute framebuffer pixels. */
public final class NfiGraphics {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final int originX, originY;
    private final Deque<Clip> clips = new ArrayDeque<>();
    private Clip previous;
    private String tooltip;

    public NfiGraphics(int originX, int originY) {
        this.originX = originX;
        this.originY = originY;
    }

    public void tooltip(String text) { tooltip = text; }
    public String tooltip() { return tooltip; }

    public void fill(int x, int y, int right, int bottom, int color) {
        Gui.drawRect(x, y, right, bottom, color);
    }

    public void blit(ResourceLocation texture, int x, int y, int u, int v, int width, int height, int tw, int th) {
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        blit(texture, x, y, width, height, u, v, width, height, tw, th);
    }

    public void blit(ResourceLocation texture, int x, int y, int width, int height, float u, float v,
                     int regionWidth, int regionHeight, int tw, int th) {
        mc.getTextureManager().bindTexture(texture);
        Gui.drawScaledCustomSizeModalRect(x, y, u, v, regionWidth, regionHeight, width, height, tw, th);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        GlStateManager.enableDepth();
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableDepth();
        GlStateManager.color(1, 1, 1, 1);
    }

    public void enableScissor(int left, int top, int right, int bottom) {
        int scale = new ScaledResolution(mc).getScaleFactor();
        if (clips.isEmpty()) {
            previous = null;
            if (GL11.glIsEnabled(GL11.GL_SCISSOR_TEST)) {
                IntBuffer box = BufferUtils.createIntBuffer(16);
                GL11.glGetInteger(GL11.GL_SCISSOR_BOX, box);
                previous = new Clip(box.get(0), box.get(1), box.get(0) + box.get(2), box.get(1) + box.get(3));
            }
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
        }
        Clip parent = clips.isEmpty() ? previous : clips.peek();
        Clip next = new Clip((left + originX) * scale, mc.displayHeight - (originY + bottom) * scale,
            (right + originX) * scale, mc.displayHeight - (originY + top) * scale);
        if (parent != null) next = next.intersect(parent);
        clips.push(next);
        next.apply();
    }

    public void disableScissor() {
        if (clips.isEmpty()) return;
        clips.pop();
        if (!clips.isEmpty()) clips.peek().apply();
        else if (previous != null) previous.apply();
        else GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    public void endClipping() {
        while (!clips.isEmpty()) disableScissor();
    }

    private record Clip(int x, int y, int right, int top) {
        Clip intersect(Clip other) {
            return new Clip(Math.max(x, other.x), Math.max(y, other.y),
                Math.min(right, other.right), Math.min(top, other.top));
        }
        void apply() { GL11.glScissor(x, y, Math.max(0, right - x), Math.max(0, top - y)); }
    }
}
