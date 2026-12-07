package com.zxkstudio.missions.client;

import com.zxkstudio.missions.Mission;
import com.zxkstudio.ruleta.client.AdminUi;
import com.zxkstudio.vidas.net.MissionAdminPacket;
import com.zxkstudio.vidas.net.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Misiones por dia: navegar los dias, poner el dia actual, crear / editar / borrar la mision de cada dia. */
public class MissionsScreen extends Screen {
    private final Screen parent;
    private int px, py, pw, ph, viewDay = -1, seen = -1;
    private int stripY, cardY, cardH;
    private boolean confirmDelete;

    public MissionsScreen(Screen parent) {
        super(Component.literal("Misiones"));
        this.parent = parent;
        Network.sendToServer(new MissionAdminPacket(MissionAdminPacket.REQUEST, 1, null));
    }

    @Override
    protected void init() {
        pw = Math.min(width - 24, 400);
        ph = Math.min(height - 24, 250);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        if (viewDay < 0) viewDay = MissionsClientState.day;
        seen = MissionsClientState.version;
        int cx = px + 12, cw = pw - 24;
        int navY = py + 50;
        addRenderableWidget(new AdminUi.FlatButton(cx, navY, 22, 18, Component.literal("<"), b -> go(viewDay - 1), false));
        addRenderableWidget(new AdminUi.FlatButton(cx + cw - 22, navY, 22, 18, Component.literal(">"), b -> go(viewDay + 1), false));
        stripY = navY + 24;
        cardY = stripY + 22;
        cardH = ph - (cardY - py) - 34;

        Mission m = MissionsClientState.missions.get(viewDay);
        int by = py + ph - 26, x = cx;
        addRenderableWidget(new AdminUi.FlatButton(x, by, 80, 18, Component.literal(m == null ? "Crear mision" : "Editar mision"),
                b -> minecraft.setScreen(new MissionEditScreen(this, viewDay, m == null ? new Mission() : m.copy())), true));
        x += 84;
        if (m != null) {
            addRenderableWidget(new AdminUi.FlatButton(x, by, 62, 18, Component.literal(confirmDelete ? "¿Seguro?" : "Borrar"), b -> {
                if (!confirmDelete) { confirmDelete = true; rebuildWidgets(); return; }
                confirmDelete = false;
                Network.sendToServer(new MissionAdminPacket(MissionAdminPacket.DELETE, viewDay, null));
            }, false));
            x += 66;
        }
        boolean today = viewDay == MissionsClientState.day;
        var setBtn = new AdminUi.FlatButton(x, by, 100, 18, Component.literal(today ? "Es el dia actual" : "Poner como actual"),
                b -> Network.sendToServer(new MissionAdminPacket(MissionAdminPacket.SET_DAY, viewDay, null)), false);
        setBtn.active = !today;
        addRenderableWidget(setBtn);
        addRenderableWidget(new AdminUi.FlatButton(px + pw - 82, by, 70, 18, Component.literal("Volver"), b -> onClose(), false));
    }

    private void go(int d) {
        viewDay = Math.max(1, Math.min(365, d));
        confirmDelete = false;
        rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (seen != MissionsClientState.version) {
            if (viewDay < 0) viewDay = MissionsClientState.day;
            rebuildWidgets();
        }
        float t = AdminUi.time() + pt;
        AdminUi.backdrop(g, width, height, t);
        AdminUi.panel(g, px, py, pw, ph);
        AdminUi.header(g, font, px + 4, py + 4, pw - 8, 40, "MISIONES", "Dia actual: " + MissionsClientState.day, px + 14, t);

        int cx = px + 12, cw = pw - 24;
        String tag = viewDay == MissionsClientState.day ? "HOY" : viewDay < MissionsClientState.day ? "PASADO" : "FUTURO";
        AdminUi.centered(g, font, "DIA " + viewDay + "  ·  " + tag, px + pw / 2, py + 54, AdminUi.TEXT_DARK, 1.25f, false);

        // tira de dias alrededor del seleccionado
        int n = 9, chipW = (cw - (n - 1) * 2) / n, first = Math.max(1, viewDay - n / 2);
        for (int i = 0; i < n; i++) {
            int d = first + i, x = cx + i * (chipW + 2);
            boolean sel = d == viewDay, has = MissionsClientState.missions.containsKey(d), cur = d == MissionsClientState.day;
            AdminUi.inset(g, x, stripY, chipW, 18, sel ? AdminUi.DARK : AdminUi.SLOT);
            if (cur) AdminUi.outline(g, x, stripY, chipW, 18, AdminUi.WHITE);
            AdminUi.centered(g, font, "" + d, x + chipW / 2, stripY + 5, sel ? AdminUi.WHITE : 0xFF2B2B2B, 1f, false);
            if (has) g.fill(x + chipW / 2 - 2, stripY + 14, x + chipW / 2 + 2, stripY + 16, sel ? AdminUi.WHITE : AdminUi.DARK);
        }

        AdminUi.inset(g, cx, cardY, cw, cardH, AdminUi.SLOT);
        Mission m = MissionsClientState.missions.get(viewDay);
        int ty = cardY + 8;
        if (m == null) {
            AdminUi.centered(g, font, "Sin mision para este dia", px + pw / 2, cardY + cardH / 2 - 8, AdminUi.WHITE, 1.1f, true);
        } else {
            AdminUi.text(g, font, font.plainSubstrByWidth(m.describe().getString(), (int) ((cw - 16) / 1.15f)), cx + 8, ty, AdminUi.WHITE, 1.15f, true);
            ty += 16;
            AdminUi.text(g, font, m.persistent ? "Vigencia: sigue vigente los dias siguientes" : "Vigencia: solo ese dia", cx + 8, ty, 0xFF2B2B2B, 1f, false);
            ty += 14;
            AdminUi.text(g, font, "Recompensa:", cx + 8, ty, 0xFF2B2B2B, 1f, false);
            ty += 12;
            int ix = cx + 8;
            for (Mission.Reward r : m.rewards) {
                if (ix + 36 > cx + cw - 8) { ix = cx + 8; ty += 20; }
                if (ty + 18 > cardY + cardH) break;
                var it = BuiltInRegistries.ITEM.get(new ResourceLocation(r.item()));
                ItemStack st = new ItemStack(it, 1);
                g.renderItem(st, ix, ty);
                AdminUi.text(g, font, "x" + r.count(), ix + 17, ty + 8, AdminUi.WHITE, 0.8f, true);
                ix += 17 + (int) (font.width("x" + r.count()) * 0.8f) + 6;
            }
        }
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button == 0 && my >= stripY && my < stripY + 18) {
            int cw = pw - 24, n = 9, chipW = (cw - (n - 1) * 2) / n, first = Math.max(1, viewDay - n / 2);
            int i = (int) ((mx - (px + 12)) / (chipW + 2));
            if (mx >= px + 12 && i >= 0 && i < n) { go(first + i); return true; }
        }
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
