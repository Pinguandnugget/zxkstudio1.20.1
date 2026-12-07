package com.zxkstudio.missions.client;

import com.zxkstudio.missions.Mission;
import com.zxkstudio.missions.MissionType;
import com.zxkstudio.ruleta.client.AdminUi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;

/** Recompensa de la mision: lista de items con cantidad. Edita la misma Mission que le pasa la pantalla de edicion. */
public class RewardScreen extends Screen {
    private static final int ROW = 22;
    private final Screen parent;
    private final Mission m;
    private int px, py, pw, ph, ly, rows, scroll;

    public RewardScreen(Screen parent, Mission m) {
        super(Component.literal("Recompensa"));
        this.parent = parent;
        this.m = m;
    }

    @Override
    protected void init() {
        pw = Math.min(width - 24, 380);
        ph = Math.min(height - 24, 250);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        ly = py + 50;
        rows = Math.max(1, (ph - 50 - 38) / ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, m.rewards.size() - rows)));
        for (int r = 0; r < rows; r++) {
            int i = r + scroll;
            if (i >= m.rewards.size()) break;
            int y = ly + r * ROW;
            int bx = px + pw - 12 - 18;
            addRenderableWidget(new AdminUi.FlatButton(bx, y, 18, 18, Component.literal("x"), b -> { m.rewards.remove(i); rebuildWidgets(); }, false));
            addRenderableWidget(new AdminUi.FlatButton(bx - 22, y, 18, 18, Component.literal("+"), b -> change(i, hasShiftDown() ? 10 : 1), false));
            addRenderableWidget(new AdminUi.FlatButton(bx - 22 - 44, y, 18, 18, Component.literal("-"), b -> change(i, hasShiftDown() ? -10 : -1), false));
        }
        addRenderableWidget(new AdminUi.FlatButton(px + 12, py + ph - 26, 110, 18, Component.literal("Añadir item"), b -> add(), true));
        addRenderableWidget(new AdminUi.FlatButton(px + pw - 82, py + ph - 26, 70, 18, Component.literal("Listo"), b -> onClose(), false));
    }

    private void change(int i, int d) {
        Mission.Reward r = m.rewards.get(i);
        m.rewards.set(i, new Mission.Reward(r.item(), Math.max(1, Math.min(6400, r.count() + d))));
    }

    private void add() {
        if (m.rewards.size() >= Mission.MAX_REWARDS) return;
        minecraft.setScreen(new PickerScreen(this, MissionType.Pick.ITEM, false, id -> {
            if (!id.isEmpty()) m.rewards.add(new Mission.Reward(id, 1));
        }));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = AdminUi.time() + pt;
        AdminUi.backdrop(g, width, height, t);
        AdminUi.panel(g, px, py, pw, ph);
        AdminUi.header(g, font, px + 4, py + 4, pw - 8, 40, "RECOMPENSA", "Se entrega al canjear el Informe  ·  Shift = de 10 en 10", px + 14, t);
        if (m.rewards.isEmpty()) {
            AdminUi.centered(g, font, "Sin recompensa: pulsa \"Añadir item\"", px + pw / 2, ly + 20, AdminUi.TEXT_DARK, 1f, false);
        }
        for (int r = 0; r < rows; r++) {
            int i = r + scroll;
            if (i >= m.rewards.size()) break;
            Mission.Reward rw = m.rewards.get(i);
            int y = ly + r * ROW;
            AdminUi.inset(g, px + 12, y, pw - 24, 20, AdminUi.SLOT);
            Item it = BuiltInRegistries.ITEM.get(new ResourceLocation(rw.item()));
            ItemStack st = new ItemStack(it);
            g.renderItem(st, px + 15, y + 2);
            AdminUi.text(g, font, st.getHoverName().getString(), px + 36, y + 6, AdminUi.WHITE, 1f, true);
            AdminUi.centered(g, font, "x" + rw.count(), px + pw - 12 - 18 - 22 - 22, y + 6, AdminUi.WHITE, 1f, true);
        }
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double d) {
        int max = Math.max(0, m.rewards.size() - rows);
        int ns = Math.max(0, Math.min(max, scroll - (int) Math.signum(d)));
        if (ns != scroll) { scroll = ns; rebuildWidgets(); }
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
