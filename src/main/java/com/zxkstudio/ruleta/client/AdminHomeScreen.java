package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import com.zxkstudio.vidas.net.AdminPacket;
import com.zxkstudio.vidas.net.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Inicio del panel de administracion: "Cubos" y "Detener ruleta". Solo para admins. */
public class AdminHomeScreen extends Screen {
    private static final RuletaColor[] MIX = {RuletaColor.ROJO, RuletaColor.AMARILLO, RuletaColor.AZUL,
            RuletaColor.ROSA, RuletaColor.VERDE, RuletaColor.CIAN};

    private int px, py, pw, ph;
    private int tileW, tileH, tileY, tile1X, tile2X, tile3X;
    private int hover = -1;
    private long stopFlash;

    public AdminHomeScreen() {
        super(Component.literal("Panel de administracion"));
    }

    @Override
    protected void init() {
        pw = Math.min(width - 24, 380);
        ph = Math.min(height - 24, 232);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        tileW = (pw - 48) / 3;
        tileH = ph - 44 - 44;
        tileY = py + 50;
        tile1X = px + 12;
        tile2X = px + 24 + tileW;
        tile3X = px + 36 + 2 * tileW;
        addRenderableWidget(new AdminUi.FlatButton(px + pw - 82, py + ph - 26, 70, 18, Component.literal("Cerrar"), b -> onClose(), false));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = AdminUi.time() + pt;
        AdminUi.backdrop(g, width, height, t);
        AdminUi.panel(g, px, py, pw, ph);
        AdminUi.header(g, font, px + 4, py + 4, pw - 8, 40, "PANEL DE ADMINISTRACION", "ZXK Studio  ·  Ruleta de cubos", px + 52, t);
        AdminUi.cube(g, px + 28, py + 24, 13f, MIX, t * 3.2f, -20f + (float) Math.sin(t * 0.05f) * 6f);

        hover = inside(mx, my, tile1X, tileY, tileW, tileH) ? 0 : inside(mx, my, tile2X, tileY, tileW, tileH) ? 1
                : inside(mx, my, tile3X, tileY, tileW, tileH) ? 2 : -1;
        drawTile(g, 0, tile1X, "CUBOS", "Elige un cubo y escribe su", "titulo y texto de la ruleta", t);
        drawTile(g, 1, tile2X, "DETENER RULETA", "Corta la tirada que este", "en curso para todos", t);
        drawTile(g, 2, tile3X, "MISIONES", "Misiones por dia, dia", "actual y recompensas", t);

        boolean live = RollOverlay.isActive();
        int dot = live ? 0xFFFFFFFF : 0xFF8B8B8B;
        g.fill(px + 14, py + ph - 20, px + 20, py + ph - 14, 0xFF000000);
        g.fill(px + 15, py + ph - 19, px + 19, py + ph - 15, live && ((int) (t / 4) & 1) == 0 ? 0xFFFFFFFF : dot);
        AdminUi.text(g, font, live ? "Ruleta en curso en tu pantalla" : "Sin ruleta en curso", px + 26, py + ph - 20, AdminUi.TEXT_DARK, 1f, false);
        if (System.currentTimeMillis() - stopFlash < 1800) {
            AdminUi.text(g, font, "Orden de parar enviada", px + 26, py + ph - 31, 0xFF000000, 1f, false);
        }
        super.render(g, mx, my, pt);
    }

    private void drawTile(GuiGraphics g, int idx, int x, String title, String l1, String l2, float t) {
        boolean h = hover == idx;
        int y = tileY - (h ? 2 : 0);
        AdminUi.inset(g, x, y, tileW, tileH, h ? 0xFFA6A6A6 : AdminUi.SLOT);
        if (h) AdminUi.outline(g, x - 1, y - 1, tileW + 2, tileH + 2, AdminUi.WHITE);
        int cx = x + tileW / 2;
        if (idx == 0) {
            AdminUi.cube(g, cx, y + tileH * 0.36f, Math.min(tileW, tileH) * (h ? 0.25f : 0.22f), MIX, t * (h ? 5f : 2.4f), -22f);
        } else if (idx == 2) {                                    // icono: el Informe de mision
            float sc = Math.min(tileW, tileH) / 16f * 0.42f * (h ? 1.12f : 1f);
            var ps = g.pose();
            ps.pushPose();
            ps.translate(cx - 8 * sc, y + tileH * 0.36f - 8 * sc, 0);
            ps.scale(sc, sc, 1f);
            g.renderItem(new net.minecraft.world.item.ItemStack(com.zxkstudio.missions.ModItems.REPORT.get()), 0, 0);
            ps.popPose();
        } else {                                                  // icono de "stop" a base de cuadrados
            int s = Math.min(tileW, tileH) / 3;
            int sx = cx - s / 2, sy = (int) (y + tileH * 0.36f - s / 2f);
            g.fill(sx - 2, sy - 2, sx + s + 2, sy + s + 2, AdminUi.BLACK);
            g.fill(sx, sy, sx + s, sy + s, h ? 0xFFFFFFFF : 0xFFE6E6E6);
            g.fill(sx, sy, sx + s - 2, sy + 2, 0xFFFFFFFF);
            g.fill(sx + 2, sy + s - 3, sx + s, sy + s, 0xFF9A9A9A);
            int in = s / 4;
            g.fill(sx + in + 1, sy + in + 1, sx + s - in + 1, sy + s - in + 1, AdminUi.SLOT_DARK);
            g.fill(sx + in, sy + in, sx + s - in, sy + s - in, AdminUi.DARK);
        }
        int ty = (int) (y + tileH * 0.68f);
        AdminUi.centered(g, font, title, cx + 1, ty + 1, 0xFF2B2B2B, 1.25f, false);
        AdminUi.centered(g, font, title, cx, ty, AdminUi.WHITE, 1.25f, false);
        AdminUi.centered(g, font, l1, cx, ty + 15, 0xFF2B2B2B, 1f, false);
        AdminUi.centered(g, font, l2, cx, ty + 25, 0xFF2B2B2B, 1f, false);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button == 0 && hover == 0) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
            minecraft.setScreen(new CubosScreen(this));
            return true;
        }
        if (button == 0 && hover == 2) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
            minecraft.setScreen(new com.zxkstudio.missions.client.MissionsScreen(this));
            return true;
        }
        if (button == 0 && hover == 1) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
            Network.sendToServer(AdminPacket.stop());
            stopFlash = System.currentTimeMillis();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
