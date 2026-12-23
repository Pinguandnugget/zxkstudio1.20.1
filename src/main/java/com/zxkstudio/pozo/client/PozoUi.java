package com.zxkstudio.pozo.client;

import com.mojang.authlib.GameProfile;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Cosas de dibujo compartidas por las dos pantallas del pozo. */
final class PozoUi {
    static final int GOLD = 0xFFFFC93A, GOLD_LIGHT = 0xFFFFF29A, GOLD_DARK = 0xFF8A5A0A;
    static final int PANEL = 0xF0140F08, PANEL_IN = 0xF01E1710;

    private static final Map<UUID, ResourceLocation> SKINS = new HashMap<>();

    private PozoUi() {}

    /** Cabeza del jugador. Los jugadores desconectados salen con la skin por defecto (Steve/Alex). */
    static void head(GuiGraphics g, UUID id, String name, int x, int y, int size) {
        ResourceLocation skin = SKINS.computeIfAbsent(id,
                u -> Minecraft.getInstance().getSkinManager().getInsecureSkinLocation(new GameProfile(u, name)));
        PlayerFaceRenderer.draw(g, skin, x, y, size);
    }

    /** Marco dorado doble con fondo oscuro. */
    static void frame(GuiGraphics g, int x1, int y1, int x2, int y2) {
        g.fill(x1 - 3, y1 - 3, x2 + 3, y2 + 3, 0xFF000000);
        g.fill(x1 - 2, y1 - 2, x2 + 2, y2 + 2, GOLD_DARK);
        g.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, GOLD);
        g.fill(x1, y1, x2, y2, PANEL);
        g.fill(x1 + 3, y1 + 3, x2 - 3, y2 - 3, PANEL_IN);
        g.renderOutline(x1 + 3, y1 + 3, x2 - x1 - 6, y2 - y1 - 6, 0x66FFC93A);
        // esquinas
        for (int[] c : new int[][]{{x1, y1}, {x2 - 4, y1}, {x1, y2 - 4}, {x2 - 4, y2 - 4}}) {
            g.fill(c[0], c[1], c[0] + 4, c[1] + 4, GOLD_LIGHT);
        }
    }

    /** Chispas doradas que suben flotando dentro del rectangulo. */
    static void sparkles(GuiGraphics g, int x1, int y1, int x2, int y2) {
        long now = Util.getMillis();
        int w = x2 - x1, h = y2 - y1;
        for (int i = 0; i < 26; i++) {
            float speed = 0.012f + (i % 5) * 0.004f;
            float p = ((now * speed + i * 97f) % (h + 20f)) / (h + 20f);
            int y = y2 - (int) (p * h);
            int x = x1 + (int) ((i * 53 % w) + Math.sin(now / 700.0 + i) * 4);
            float a = (float) Math.sin(Math.PI * p) * (0.35f + 0.25f * (float) Math.sin(now / 200.0 + i));
            int col = TeethHud.withAlpha(i % 3 == 0 ? GOLD_LIGHT : GOLD, Math.max(0f, a));
            g.fill(x, y, x + 1 + (i % 2), y + 1 + (i % 2), col);
        }
    }

    /** "2 h 15 min", "3 d 4 h", "menos de 1 min". */
    static String ago(long sinceMillis) {
        long s = Math.max(0, (System.currentTimeMillis() - sinceMillis) / 1000);
        long d = s / 86400, h = (s % 86400) / 3600, m = (s % 3600) / 60;
        if (d > 0) return d + " d " + h + " h";
        if (h > 0) return h + " h " + m + " min";
        if (m > 0) return m + " min";
        return "menos de 1 min";
    }

    /** Fila de N dientes (llenos o vacios) a partir de (x, y), con escala entera. */
    static void teethRow(GuiGraphics g, int x, int y, int scale, int full, int total, int gap) {
        for (int i = 0; i < total; i++) {
            g.pose().pushPose();
            g.pose().translate(x + i * (TeethHud.W * scale + gap), y, 0);
            g.pose().scale(scale, scale, 1f);
            if (i < full) {
                TeethHud.drawShadow(g);
                TeethHud.drawTooth(g, 0f, 1f);
            } else {
                TeethHud.drawEmpty(g);
            }
            g.pose().popPose();
        }
    }
}
