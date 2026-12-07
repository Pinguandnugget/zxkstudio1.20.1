package com.zxkstudio.missions.client;

import com.zxkstudio.missions.Mission;
import com.zxkstudio.missions.MissionAction;
import com.zxkstudio.missions.MissionType;
import com.zxkstudio.ruleta.client.AdminUi;
import com.zxkstudio.vidas.net.MissionAdminPacket;
import com.zxkstudio.vidas.net.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Editor de la mision de un dia: tipo -> accion -> objetivo / cantidad / lugar, vigencia y recompensa. */
public class MissionEditScreen extends Screen {
    private final Screen parent;
    private final int day;
    private final Mission m;
    private int px, py, pw, ph;
    private int yTarget, yAmount, yFields;
    private EditBox amount, x, y, z, radius, npc;
    private String status = "";

    public MissionEditScreen(Screen parent, int day, Mission m) {
        super(Component.literal("Editar mision"));
        this.parent = parent;
        this.day = day;
        this.m = m;
    }

    private MissionType.Pick pick() {
        return m.type == MissionType.ACTION ? m.action.pick : m.type.pick;
    }

    private boolean allowAny() {
        return m.type == MissionType.ACTION ? m.action.optional : (m.type.optional || m.type == MissionType.TALK_NPC);
    }

    private static int num(EditBox b, int def) {
        try {
            return b == null || b.getValue().isEmpty() || b.getValue().equals("-") ? def : Integer.parseInt(b.getValue());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** Pasa lo escrito en los campos a la mision (antes de reconstruir o guardar). */
    private void sync() {
        if (amount != null) m.amount = Math.max(1, Math.min(100000, num(amount, 1)));
        if (x != null) {
            m.x = num(x, 0);
            m.y = num(y, 64);
            m.z = num(z, 0);
            m.radius = Math.max(1, Math.min(1000, num(radius, 10)));
        }
        if (npc != null) m.npc = npc.getValue();
    }

    private EditBox box(int bx, int by, int bw, String val, int max, boolean numeric, boolean neg) {
        EditBox e = new EditBox(font, bx, by, bw, 16, Component.empty());
        e.setMaxLength(max);
        if (numeric) e.setFilter(s -> neg ? s.matches("-?\\d*") : s.matches("\\d*"));
        e.setValue(val);
        addRenderableWidget(e);
        return e;
    }

    @Override
    protected void init() {
        amount = x = y = z = radius = npc = null;
        pw = Math.min(width - 24, 380);
        ph = Math.min(height - 24, 250);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        int cx = px + 12, cw = pw - 24, yy = py + 66;

        // fila de tipos (4 + 3)
        MissionType[] types = MissionType.values();
        int chipW = (cw - 9) / 4;
        for (int i = 0; i < types.length; i++) {
            MissionType t = types[i];
            addRenderableWidget(new AdminUi.FlatButton(cx + (i % 4) * (chipW + 3), yy + (i / 4) * 18, chipW, 16, Component.literal(t.label),
                    b -> { sync(); m.type = t; m.target = ""; rebuildWidgets(); }, m.type == t));
        }
        yy += 40;

        if (m.type == MissionType.ACTION) {
            MissionAction[] acts = MissionAction.values();
            int aw = (cw - 9) / 4;
            for (int i = 0; i < acts.length; i++) {
                MissionAction a = acts[i];
                addRenderableWidget(new AdminUi.FlatButton(cx + i * (aw + 3), yy, aw, 16, Component.literal(a.label),
                        b -> { sync(); m.action = a; m.target = ""; rebuildWidgets(); }, m.action == a));
            }
            yy += 20;
        }

        yTarget = yy;
        if (pick() != MissionType.Pick.NONE) {
            String what = pick() == MissionType.Pick.ITEM ? "item" : pick() == MissionType.Pick.BLOCK ? "bloque" : "mob";
            addRenderableWidget(new AdminUi.FlatButton(cx, yy, cw, 18,
                    Component.literal("Objetivo (" + what + "): " + (m.target.isEmpty() ? "Cualquiera" : nameOf(pick(), m.target))),
                    b -> { sync(); openPicker(); }, false));
            yy += 22;
        }

        if (m.type == MissionType.REACH_LOCATION) {
            yFields = yy;
            int bw = (cw - 9) / 4;
            x = box(cx, yy + 10, bw, "" + m.x, 9, true, true);
            y = box(cx + (bw + 3), yy + 10, bw, "" + m.y, 5, true, true);
            z = box(cx + 2 * (bw + 3), yy + 10, bw, "" + m.z, 9, true, true);
            radius = box(cx + 3 * (bw + 3), yy + 10, bw, "" + m.radius, 4, true, false);
            addRenderableWidget(new AdminUi.FlatButton(cx, yy + 30, 130, 16, Component.literal("Usar mi posicion"), b -> {
                var p = minecraft.player;
                if (p == null) return;
                m.x = p.blockPosition().getX();
                m.y = p.blockPosition().getY();
                m.z = p.blockPosition().getZ();
                m.dim = p.level().dimension().location().toString();
                sync2();
                rebuildWidgets();
            }, false));
            yy += 50;
        } else if (m.type == MissionType.TALK_NPC) {
            yFields = yy;
            npc = box(cx, yy + 10, cw, m.npc, 64, false, false);
            yy += 32;
        } else {
            yAmount = yy;
            amount = box(cx + 70, yy, 70, "" + m.amount, 6, true, false);
            yy += 22;
        }

        addRenderableWidget(new AdminUi.FlatButton(cx, py + ph - 50, cw, 18,
                Component.literal(m.persistent ? "Vigencia: sigue vigente los dias siguientes" : "Vigencia: solo da recompensa ese dia"),
                b -> { sync(); m.persistent = !m.persistent; rebuildWidgets(); }, false));
        addRenderableWidget(new AdminUi.FlatButton(cx, py + ph - 26, 120, 18,
                Component.literal("Recompensa (" + m.rewards.size() + ")"), b -> { sync(); minecraft.setScreen(new RewardScreen(this, m)); }, false));
        addRenderableWidget(new AdminUi.FlatButton(px + pw - 12 - 70 - 4 - 80, py + ph - 26, 80, 18, Component.literal("Guardar"), b -> save(), true));
        addRenderableWidget(new AdminUi.FlatButton(px + pw - 82, py + ph - 26, 70, 18, Component.literal("Cancelar"), b -> onClose(), false));
    }

    private void sync2() { /* los campos se recrean con los valores de m */ }

    private void openPicker() {
        minecraft.setScreen(new PickerScreen(this, pick(), allowAny(), id -> m.target = id));
    }

    private static String nameOf(MissionType.Pick k, String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return id;
        switch (k) {
            case ITEM: {
                var o = BuiltInRegistries.ITEM.getOptional(rl);
                return o.isPresent() ? new net.minecraft.world.item.ItemStack(o.get()).getHoverName().getString() : id;
            }
            case BLOCK: {
                var o = BuiltInRegistries.BLOCK.getOptional(rl);
                return o.isPresent() ? o.get().getName().getString() : id;
            }
            default: {
                var o = BuiltInRegistries.ENTITY_TYPE.getOptional(rl);
                return o.isPresent() ? o.get().getDescription().getString() : id;
            }
        }
    }

    private void save() {
        sync();
        if (pick() != MissionType.Pick.NONE && m.target.isEmpty() && !allowAny()) {
            status = "Elige un objetivo";
            return;
        }
        if (m.type == MissionType.TALK_NPC && m.target.isEmpty() && m.npc.isBlank()) {
            status = "Pon el nombre del NPC o elige un mob";
            return;
        }
        if (m.rewards.isEmpty()) {
            status = "Falta la recompensa";
            return;
        }
        Network.sendToServer(new MissionAdminPacket(MissionAdminPacket.SAVE, day, m.toTag()));
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = AdminUi.time() + pt;
        AdminUi.backdrop(g, width, height, t);
        AdminUi.panel(g, px, py, pw, ph);
        AdminUi.header(g, font, px + 4, py + 4, pw - 8, 40, "MISION DEL DIA " + day, "Tipo, objetivo, vigencia y recompensa", px + 14, t);
        AdminUi.text(g, font, "TIPO", px + 12, py + 54, AdminUi.TEXT_DARK, 1f, false);
        if (amount != null) AdminUi.text(g, font, "Cantidad", px + 12, yAmount + 4, AdminUi.TEXT_DARK, 1f, false);
        int cx = px + 12, bw = (pw - 24 - 9) / 4;
        if (x != null) {
            String[] l = {"X", "Y", "Z", "Radio"};
            for (int i = 0; i < 4; i++) AdminUi.text(g, font, l[i], cx + i * (bw + 3), yFields, AdminUi.TEXT_DARK, 1f, false);
            AdminUi.text(g, font, m.dim, cx + 138, yFields + 38, AdminUi.TEXT_MUTED, 1f, false);
        }
        if (npc != null) AdminUi.text(g, font, "Nombre del NPC (opcional si eliges un mob arriba)", cx, yFields, AdminUi.TEXT_DARK, 1f, false);
        if (!status.isEmpty()) AdminUi.text(g, font, status, px + 12, py + ph - 62, 0xFF000000, 1f, false);
        super.render(g, mx, my, pt);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
