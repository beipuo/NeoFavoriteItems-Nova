package mycraft.yuyears.neofavoriteitems.client.ui.control;

import java.util.function.Consumer;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiCanvas;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiGraphics;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiUiRenderer;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiTextField;

/** Let vanilla own selection, clipboard, IME characters and horizontal scrolling. */
public final class NfiEditBox extends NfiWidget {
    private final GuiTextField field;
    private final FontRenderer font;
    private Consumer<String> responder;
    private NfiCanvas leading;
    private int inset;

    public NfiEditBox(FontRenderer font, int x, int y, int width, int height, String hint) {
        super(x, y, width, height, hint);
        this.font = font == null ? Minecraft.getMinecraft().fontRenderer : font;
        field = new GuiTextField(0, this.font, x, y, width, height);
        field.setEnableBackgroundDrawing(false);
        field.setMaxStringLength(256);
    }

    public String getValue() { return field.getText(); }
    public void setEditable(boolean value) { field.setEnabled(value); }
    public void setResponder(Consumer<String> responder) { this.responder = responder; }

    public void setValue(String value) {
        if (field.getText().equals(value)) return;
        layout();
        field.setText(value);
        if (responder != null) responder.accept(field.getText());
    }

    public void setLeadingCanvas(NfiCanvas canvas, int width) {
        leading = canvas;
        inset = canvas == null ? 0 : Math.max(1, width);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        field.setFocused(focused);
    }

    private void layout() {
        field.x = getX() + 4 + inset;
        field.y = getY() + (getHeight() - font.FONT_HEIGHT) / 2 + 1;
        int width = Math.max(1, getWidth() - 8 - inset);
        if (width != field.width) {
            field.width = width;
            field.setSelectionPos(field.getSelectionEnd());
        }
    }

    @Override
    public void onClick(double x, double y) {
        setFocused(true);
        layout();
        field.mouseClicked(Math.clamp((int) x, field.x, field.x + field.width - 1), field.y, 0);
    }

    @Override
    public boolean keyTyped(char character, int key) {
        String before = field.getText();
        boolean handled = field.textboxKeyTyped(character, key);
        if (responder != null && !before.equals(field.getText())) responder.accept(field.getText());
        return handled;
    }

    @Override
    public void renderWidget(NfiGraphics graphics, int mouseX, int mouseY, float delta) {
        layout();
        int color = NfiUiRenderer.controlTextColor(isActive());
        NfiUiRenderer.control(graphics, getX(), getY(), getWidth(), getHeight(), isHoveredOrFocused(), isActive(), false);
        if (leading != null) leading.render(graphics, getX() + 2, getY() + 2, inset, getHeight() - 4, color);
        graphics.enableScissor(field.x - 1, getY() + 1, field.x + field.width + 1, getY() + getHeight() - 1);
        field.setTextColor(color);
        field.setDisabledTextColour(color);
        field.updateCursorCounter();
        field.drawTextBox();
        graphics.disableScissor();
    }
}
