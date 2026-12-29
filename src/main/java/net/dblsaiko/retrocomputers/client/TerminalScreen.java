package net.dblsaiko.retrocomputers.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Arrays;
import net.dblsaiko.retrocomputers.block.TerminalBlockEntity;
import net.dblsaiko.retrocomputers.core.TerminalCore;
import net.dblsaiko.retrocomputers.network.TerminalKeyPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The terminal's amber 80x50 screen and keyboard. */
public final class TerminalScreen extends Screen {
    private static final int PIXELS_X = TerminalCore.WIDTH * 8;
    private static final int PIXELS_Y = TerminalCore.HEIGHT * 8;
    private static final int BACKGROUND = 0xFF171200;
    private static final int FOREGROUND = 0xFFC79303;

    private final TerminalBlockEntity terminal;
    private NativeImage image;
    private GpuTexture texture;
    private GpuTextureView view;
    private byte[] shownCells;
    private byte[] shownCharset;

    public TerminalScreen(TerminalBlockEntity terminal) {
        super(Component.translatable("block.retrocomputers.terminal"));
        this.terminal = terminal;
    }

    @Override
    protected void init() {
        if (image == null) {
            image = new NativeImage(PIXELS_X, PIXELS_Y, false);
            GpuDevice device = RenderSystem.getDevice();
            texture = device.createTexture(() -> "RetroComputers terminal",
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                    GpuFormat.RGBA8_UNORM, PIXELS_X, PIXELS_Y, 1, 1);
            view = device.createTextureView(texture);
            shownCells = null;
        }
        // Without this the game does not report typed characters.
        Minecraft.getInstance().onTextInputFocusChange(this, true);
    }

    @Override
    public void removed() {
        Minecraft.getInstance().onTextInputFocusChange(this, false);
        if (image != null) {
            view.close();
            texture.close();
            image.close();
            image = null;
        }
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (terminal.isRemoved() || minecraft.player == null
                || !minecraft.player.isWithinBlockInteractionRange(terminal.getBlockPos(), 5.0)) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false; // the computer has to keep running
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        if (image == null) return;
        redraw();
        int w = PIXELS_X / 2;
        int h = PIXELS_Y / 2;
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        graphics.fill(x - 6, y - 6, x + w + 6, y + h + 6, 0xFF2A2A2A);
        graphics.fill(x - 4, y - 4, x + w + 4, y + h + 4, BACKGROUND);
        FilterMode filter = Minecraft.getInstance().getWindow().getGuiScale() % 2 == 0 ? FilterMode.NEAREST : FilterMode.LINEAR;
        graphics.blit(view, RenderSystem.getSamplerCache().getClampToEdge(filter), x, y, x + w, y + h, 0f, 1f, 0f, 1f);
    }

    /** Repaint the texture if the text, font or cursor changed. */
    private void redraw() {
        TerminalCore core = terminal.core();
        byte[] cells = core.screen.clone();
        boolean cursorOn = core.cursorMode == 1
                || core.cursorMode == 2 && (System.currentTimeMillis() / 500) % 2 == 0;
        if (cursorOn) cells[core.cursorX + core.cursorY * TerminalCore.WIDTH] ^= (byte) 0x80;
        if (Arrays.equals(cells, shownCells) && Arrays.equals(core.charset, shownCharset)) return;
        shownCells = cells;
        shownCharset = core.charset.clone();

        for (int cell = 0; cell < cells.length; cell++) {
            int glyph = (cells[cell] & 0xFF) * 8;
            int left = cell % TerminalCore.WIDTH * 8;
            int top = cell / TerminalCore.WIDTH * 8;
            for (int y = 0; y < 8; y++) {
                int line = shownCharset[glyph + y] & 0xFF;
                for (int x = 0; x < 8; x++) {
                    image.setPixel(left + x, top + y, (line >> (7 - x) & 1) != 0 ? FOREGROUND : BACKGROUND);
                }
            }
        }
        image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int code = switch (event.key()) {
            case InputConstants.KEY_BACKSPACE -> 0x08;
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> 0x0D;
            case InputConstants.KEY_HOME -> 0x80;
            case InputConstants.KEY_END -> 0x81;
            case InputConstants.KEY_UP -> 0x82;
            case InputConstants.KEY_DOWN -> 0x83;
            case InputConstants.KEY_LEFT -> 0x84;
            case InputConstants.KEY_RIGHT -> 0x85;
            default -> -1;
        };
        if (code < 0) return super.keyPressed(event); // includes Escape
        send(code);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int c = event.codepoint();
        if (c < 1 || c > 127) return super.charTyped(event);
        send(c);
        return true;
    }

    private void send(int code) {
        ClientPacketDistributor.sendToServer(new TerminalKeyPayload(terminal.getBlockPos(), code));
    }
}
