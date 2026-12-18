package mycraft.yuyears.neofavoriteitems.client.ui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Converts the 1.12 GuiScreen input hooks into ordered events for NFI widgets. */
public abstract class NfiScreen extends GuiScreen {
    protected final String title;
    private final List<NfiWidget> widgets = new ArrayList<>();
    private final NfiGraphics graphics = new NfiGraphics(0, 0);
    private NfiWidget focused;
    private double lastX, lastY;
    private boolean wasRepeating;

    protected NfiScreen(String title) {
        this.title = title;
        wasRepeating = Keyboard.areRepeatEventsEnabled();
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        clearWidgets();
        init();
    }

    protected abstract void init();
    public abstract void onClose();

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(wasRepeating);
        clearWidgets();
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }

    protected void clearWidgets() {
        setFocused(null);
        widgets.clear();
    }

    protected <W extends NfiWidget> W addRenderableWidget(W widget) {
        if (!widgets.contains(widget)) widgets.add(widget);
        return widget;
    }

    protected void setFocused(NfiWidget widget) {
        if (focused == widget) return;
        if (focused != null) focused.setFocused(false);
        focused = widget;
        if (widget != null) widget.setFocused(true);
    }

    @Override
    public final void drawScreen(int mouseX, int mouseY, float delta) {
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.color(1, 1, 1, 1);
        graphics.tooltip(null);
        try {
            render(graphics, mouseX, mouseY, delta);
            String tooltip = graphics.tooltip();
            if (tooltip != null && !tooltip.isEmpty()) {
                drawHoveringText(fontRenderer.listFormattedStringToWidth(tooltip, Math.min(240, width - 20)), mouseX, mouseY);
            }
        } finally {
            graphics.endClipping();
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableDepth();
        }
    }

    public void render(NfiGraphics graphics, int mouseX, int mouseY, float delta) {
        for (NfiWidget widget : widgets) widget.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    protected final void mouseClicked(int x, int y, int button) {
        lastX = x;
        lastY = y;
        mouseHandled = mouseClicked((double) x, y, button);
    }

    public boolean mouseClicked(double x, double y, int button) {
        for (int i = widgets.size() - 1; i >= 0; --i) {
            NfiWidget widget = widgets.get(i);
            if (widget.mouseClicked(x, y, button)) {
                if (mc.currentScreen == this) setFocused(widget);
                return true;
            }
        }
        return false;
    }

    @Override
    protected final void mouseReleased(int x, int y, int button) {
        mouseHandled = mouseReleased((double) x, y, button);
    }

    public boolean mouseReleased(double x, double y, int button) {
        return focused != null && focused.mouseReleased(x, y, button);
    }

    @Override
    protected final void mouseClickMove(int x, int y, int button, long elapsed) {
        mouseHandled = mouseDragged(x, y, button, x - lastX, y - lastY);
        lastX = x;
        lastY = y;
    }

    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return focused != null && focused.isActive() && focused.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            double x = Mouse.getEventX() * width / (double) mc.displayWidth;
            double y = height - Mouse.getEventY() * height / (double) mc.displayHeight - 1;
            mouseHandled |= mouseScrolled(x, y, 0, Math.signum(wheel));
        }
    }

    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) { return false; }

    @Override
    protected final void keyTyped(char character, int key) {
        keyHandled = keyPressed(key, character);
    }

    public boolean keyPressed(int key, char character) {
        if (key == Keyboard.KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (key == Keyboard.KEY_TAB && !widgets.isEmpty()) {
            int current = widgets.indexOf(focused);
            int step = isShiftKeyDown() ? -1 : 1;
            for (int n = 0; n < widgets.size(); n++) {
                current = Math.floorMod(current + step, widgets.size());
                if (widgets.get(current).isActive()) {
                    setFocused(widgets.get(current));
                    break;
                }
            }
            return true;
        }
        return focused != null && focused.isActive() && focused.keyTyped(character, key);
    }
}
