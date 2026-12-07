package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import com.zxkstudio.vidas.net.AdminPacket;
import com.zxkstudio.vidas.net.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Apartado "Cubos": todos los cubos de la ruleta. Al elegir uno se abre la edicion de su titulo y texto. */
public class CubosScreen extends Screen {
    private static final int COLS = 4;
    private final Screen parent;
    private int px, py, pw, ph, cw, ch, gx, gy;
    private int hover = -1;

    public CubosScreen(Screen parent) {
        super(Component.literal("Cubos"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        pw = Math.min(width - 24, 420);
        ph = Math.min(height - 24, 250);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        int rows = (RuletaColor.values().length + COLS - 1) / COLS;
        int gap = 6;
        gx = px + 12;
        gy = py + 52;
        cw = (pw - 24 - gap * (COLS - 1)) / COLS;
        ch = (ph - 52 - 36 - gap * (rows - 1)) / rows;
        addRenderableWidget(new AdminUi.FlatButton(px + 12, py + ph - 26, 80, 18, Component.literal("◀ Volver"), b -> minecraft.setScreen(parent), false));
        Network.sendToServer(AdminPacket.request());
    }

    private int cardX(int i) { return gx + (i % COLS) * (cw + 6); }

    private int cardY(int i) { return gy + (i / COLS) * (ch + 6); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = AdminUi.time() + pt;
        AdminUi.backdrop(g, width, height, t);
        AdminUi.panel(g, px, py, pw, ph);
        AdminUi.header(g, font, px + 4, py + 4, pw - 8, 40, "CUBOS", "Elige el cubo que quieres configurar", px + 12, t);

        hover = -1;
        RuletaColor[] all = RuletaColor.values();
        for (int i = 0; i < all.length; i++) {
            int x = cardX(i), y = cardY(i);
            if (mx >= x && mx < x + cw && my >= y && my < y + ch) hover = i;
        }
        for (int i = 0; i < all.length; i++) {
            RuletaColor c = all[i];
            boolean h = hover == i;
            int x = cardX(i), y = cardY(i) - (h ? 2 : 0);
            AdminUi.inset(g, x, y, cw, ch, h ? 0xFFA6A6A6 : AdminUi.SLOT);
            if (h) AdminUi.outline(g, x - 1, y - 1, cw + 2, ch + 2, AdminUi.WHITE);
            float half = Math.min(cw * 0.26f, ch * 0.27f) * (h ? 1.12f : 1f);
            AdminUi.cube(g, x + cw / 2f, y + ch * 0.40f, half, AdminUi.solid(c), t * (h ? 6f : 2.2f) + i * 40f, -22f);
            AdminUi.centered(g, font, c.displayName().getString().toUpperCase(), x + cw / 2 + 1, y + ch - 24, 0xFF2B2B2B, 1f, false);
            AdminUi.centered(g, font, c.displayName().getString().toUpperCase(), x + cw / 2, y + ch - 25, AdminUi.WHITE, 1f, false);
            String title = AdminClientState.titles[i];
            boolean set = title != null && !title.isBlank();
            String shown = set ? font.plainSubstrByWidth(title, cw - 8) : "sin mensaje";
            AdminUi.centered(g, font, shown, x + cw / 2, y + ch - 13, set ? 0xFF1C1C1C : 0xFF5A5A5A, 1f, false);
            if (set) g.fill(x + cw - 7, y + 3, x + cw - 3, y + 7, c.argb());
        }
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button == 0 && hover >= 0) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            minecraft.setScreen(new CuboEditScreen(this, RuletaColor.values()[hover]));
            return true;
        }
        return false;
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
