package com.zxkstudio.ruleta.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zxkstudio.ruleta.RuletaColor;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.Arrays;

/**
 * Estilo del panel de administracion: grises y blancos con el biselado de los inventarios de Minecraft
 * (borde negro, luz blanca arriba/izquierda, sombra #555 abajo/derecha), cubos de colores que resaltan encima.
 */
public final class AdminUi {
    public static final int LIGHT = 0xFFC6C6C6, WHITE = 0xFFFFFFFF, SHADOW = 0xFF555555, BLACK = 0xFF000000,
            SLOT = 0xFF8B8B8B, SLOT_DARK = 0xFF373737, DARK = 0xFF2B2B2B, DARKER = 0xFF1C1C1C, TEXT_DARK = 0xFF3F3F3F,
            TEXT_MUTED = 0xFF6E6E6E;

    private AdminUi() {}

    public static float time() { return (Util.getMillis() % 1_000_000L) / 50f; }

    /** Velo oscuro con trama de pixeles que se desplaza muy despacio; el juego se ve de fondo. */
    public static void backdrop(GuiGraphics g, int w, int h, float t) {
        g.fill(0, 0, w, h, 0xD0101010);
        int cell = 16, off = (int) (t * 0.25f) % (cell * 2);
        for (int j = -2; j * cell < h + cell * 2; j++) {
            for (int i = -2; i * cell < w + cell * 2; i++) {
                if (((i + j) & 1) == 0) g.fill(i * cell + off, j * cell + off / 2, i * cell + off + cell, j * cell + off / 2 + cell, 0x0CFFFFFF);
            }
        }
    }

    /** Panel elevado (gris claro con biselado de inventario). */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, BLACK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, LIGHT);
        g.fill(x + 1, y + 1, x + w - 2, y + 3, WHITE);
        g.fill(x + 1, y + 1, x + 3, y + h - 2, WHITE);
        g.fill(x + 2, y + h - 3, x + w - 1, y + h - 1, SHADOW);
        g.fill(x + w - 3, y + 2, x + w - 1, y + h - 1, SHADOW);
    }

    /** Panel hundido (hueco de slot). */
    public static void inset(GuiGraphics g, int x, int y, int w, int h, int body) {
        g.fill(x, y, x + w, y + h, body);
        g.fill(x, y, x + w - 1, y + 1, SLOT_DARK);
        g.fill(x, y, x + 1, y + h - 1, SLOT_DARK);
        g.fill(x + 1, y + h - 1, x + w, y + h, WHITE);
        g.fill(x + w - 1, y + 1, x + w, y + h, WHITE);
    }

    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    /** Banda oscura de titulo con brillo blanco que la cruza de vez en cuando. */
    public static void header(GuiGraphics g, Font font, int x, int y, int w, int h, String title, String sub, int textX, float t) {
        g.fill(x, y, x + w, y + h, DARK);
        g.fill(x, y, x + w, y + 1, 0xFF4A4A4A);
        g.fill(x, y + h - 2, x + w, y + h, DARKER);
        g.enableScissor(x, y, x + w, y + h);
        float cyc = (t % 160f) / 160f;
        int sx = x - 40 + (int) (cyc * (w + 120));
        for (int i = 0; i < 4; i++) g.fill(sx + i * 7, y, sx + i * 7 + 5, y + h, (0x16 + 0x10 * (i == 1 || i == 2 ? 1 : 0)) << 24 | 0xFFFFFF);
        g.disableScissor();
        text(g, font, title, textX + 1, y + 7, 0xFF000000, 1.5f, false);
        text(g, font, title, textX, y + 6, WHITE, 1.5f, false);
        if (sub != null) text(g, font, sub, textX, y + h - 14, 0xFFA8A8A8, 1f, false);
    }

    public static void text(GuiGraphics g, Font font, String s, int x, int y, int color, float scale, boolean shadow) {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(x, y, 0);
        ps.scale(scale, scale, 1f);
        g.drawString(font, s, 0, 0, color, shadow);
        ps.popPose();
    }

    public static void centered(GuiGraphics g, Font font, String s, int cx, int y, int color, float scale, boolean shadow) {
        int w = (int) (font.width(s) * scale);
        text(g, font, s, cx - w / 2, y, color, scale, shadow);
    }

    /** Cubo de la ruleta girando (mismo renderer de la animacion). */
    public static void cube(GuiGraphics g, float cx, float cy, float half, RuletaColor[] faces, float yaw, float pitch) {
        CubeRollRenderer.draw(g, cx, cy, half, new float[][]{{pitch, yaw, 0f}}, faces, 1f, 0f);
    }

    public static RuletaColor[] solid(RuletaColor c) {
        RuletaColor[] f = new RuletaColor[6];
        Arrays.fill(f, c);
        return f;
    }

    /** Boton plano con el biselado de Minecraft; PRIMARY es oscuro con texto blanco para la accion principal. */
    public static final class FlatButton extends Button {
        private final boolean primary;

        public FlatButton(int x, int y, int w, int h, Component label, OnPress onPress, boolean primary) {
            super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
            this.primary = primary;
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean hover = isHoveredOrFocused() && active;
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            Font font = net.minecraft.client.Minecraft.getInstance().font;
            if (primary) {
                g.fill(x, y, x + w, y + h, BLACK);
                g.fill(x + 1, y + 1, x + w - 1, y + h - 1, !active ? 0xFF4A4A4A : hover ? 0xFF5A5A5A : SLOT_DARK);
                g.fill(x + 1, y + 1, x + w - 2, y + 2, active ? 0xFF8A8A8A : 0xFF606060);
                g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0xFF1C1C1C);
                if (hover) outline(g, x - 1, y - 1, w + 2, h + 2, WHITE);
            } else {
                g.fill(x, y, x + w, y + h, BLACK);
                g.fill(x + 1, y + 1, x + w - 1, y + h - 1, !active ? 0xFF9A9A9A : hover ? 0xFFE2E2E2 : LIGHT);
                g.fill(x + 1, y + 1, x + w - 2, y + 2, WHITE);
                g.fill(x + 1, y + 1, x + 2, y + h - 2, WHITE);
                g.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, SHADOW);
                g.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, SHADOW);
                if (hover) outline(g, x - 1, y - 1, w + 2, h + 2, WHITE);
            }
            int tc = primary ? (active ? WHITE : 0xFF8A8A8A) : (active ? TEXT_DARK : 0xFF707070);
            String s = getMessage().getString();
            g.drawString(font, s, x + (w - font.width(s)) / 2, y + (h - 8) / 2 + (hover ? 0 : 0), tc, false);
        }
    }
}
