package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import com.zxkstudio.ruleta.RuletaConfig;
import com.zxkstudio.vidas.net.AdminPacket;
import com.zxkstudio.vidas.net.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Titulo y texto de un cubo. Eso es lo que sale en el chat de los jugadores cuando termina la animacion
 * (con el timbre). Guardar lo deja en el servidor; Probar lo lanza solo al admin; Lanzar a todos lo lanza a todos.
 */
public class CuboEditScreen extends Screen {
    private final Screen parent;
    private final RuletaColor color;
    private EditBox titleBox, textBox;
    private AdminUi.FlatButton save, test, all;
    private String titleVal = "", textVal = "";
    private int loadedVersion = -1;
    private boolean touched;
    private int px, py, pw, ph;
    private long statusUntil, confirmUntil;
    private String status = "";

    public CuboEditScreen(Screen parent, RuletaColor color) {
        super(color.displayName());
        this.parent = parent;
        this.color = color;
    }

    @Override
    protected void init() {
        pw = Math.min(width - 24, 440);
        ph = Math.min(height - 24, 258);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        int leftW = 104;
        int fx = px + 12 + leftW + 10, fw = pw - 24 - leftW - 10;

        if (loadedVersion < 0) {
            titleVal = AdminClientState.titles[color.ordinal()];
            textVal = AdminClientState.texts[color.ordinal()];
            loadedVersion = AdminClientState.version;
        }
        titleBox = new EditBox(font, fx, py + 66, fw, 18, Component.literal("Titulo"));
        titleBox.setMaxLength(RuletaConfig.MAX_TITLE);
        titleBox.setHint(Component.literal("Ej: Evento especial").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        titleBox.setValue(titleVal);
        titleBox.setResponder(s -> { titleVal = s; touched = true; });
        addRenderableWidget(titleBox);

        textBox = new EditBox(font, fx, py + 102, fw, 18, Component.literal("Texto"));
        textBox.setMaxLength(RuletaConfig.MAX_TEXT);
        textBox.setHint(Component.literal("Lo que leeran los jugadores (\\n = nueva linea)").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        textBox.setValue(textVal);
        textBox.setResponder(s -> { textVal = s; touched = true; });
        addRenderableWidget(textBox);

        int by = py + ph - 26, bw = (fw - 8) / 3;
        save = addRenderableWidget(new AdminUi.FlatButton(fx, by, bw, 18, Component.literal("Guardar"), b -> {
            send(AdminPacket.SAVE, false);
            flash("Guardado en el servidor");
        }, false));
        test = addRenderableWidget(new AdminUi.FlatButton(fx + bw + 4, by, bw, 18, Component.literal("Probar (yo)"), b -> {
            send(AdminPacket.ROLL, false);
            minecraft.setScreen(null);
        }, false));
        all = addRenderableWidget(new AdminUi.FlatButton(fx + 2 * (bw + 4), by, bw, 18, Component.literal("Lanzar a todos"), b -> {
            if (System.currentTimeMillis() < confirmUntil) {
                send(AdminPacket.ROLL, true);
                minecraft.setScreen(null);
            } else {
                confirmUntil = System.currentTimeMillis() + 3000;
            }
        }, true));
        addRenderableWidget(new AdminUi.FlatButton(px + 12, py + ph - 26, leftW, 18, Component.literal("◀ Volver"), b -> minecraft.setScreen(parent), false));
        setInitialFocus(titleBox);
    }

    private void send(int action, boolean everyone) {
        Network.sendToServer(new AdminPacket(action, color.ordinal(), titleVal, textVal, everyone));
    }

    private void flash(String s) {
        status = s;
        statusUntil = System.currentTimeMillis() + 2200;
    }

    @Override
    public void tick() {
        if (titleBox != null) titleBox.tick();
        if (textBox != null) textBox.tick();
        if (!touched && AdminClientState.version != loadedVersion) {         // llego la config del servidor
            loadedVersion = AdminClientState.version;
            titleBox.setValue(AdminClientState.titles[color.ordinal()]);
            textBox.setValue(AdminClientState.texts[color.ordinal()]);
            touched = false;
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = AdminUi.time() + pt;
        boolean busy = RollOverlay.isActive();
        test.active = !busy;
        all.active = !busy;
        all.setMessage(Component.literal(System.currentTimeMillis() < confirmUntil ? "¿Seguro? Clic" : "Lanzar a todos"));

        AdminUi.backdrop(g, width, height, t);
        AdminUi.panel(g, px, py, pw, ph);
        AdminUi.header(g, font, px + 4, py + 4, pw - 8, 40, "CUBO " + color.displayName().getString().toUpperCase(),
                "Titulo y texto que saldran en el chat al terminar la ruleta", px + 12, t);

        int leftW = 104;
        int lx = px + 12, ly = py + 52, lh = ph - 52 - 36;
        AdminUi.inset(g, lx, ly, leftW, lh, AdminUi.SLOT);
        AdminUi.cube(g, lx + leftW / 2f, ly + lh * 0.42f, Math.min(leftW, lh) * 0.30f, AdminUi.solid(color), t * 3f, -22f + (float) Math.sin(t * 0.06f) * 5f);
        g.fill(lx + 8, ly + lh - 24, lx + leftW - 8, ly + lh - 22, 0xFF000000);
        g.fill(lx + 8, ly + lh - 22, lx + leftW - 8, ly + lh - 20, color.argb());
        AdminUi.centered(g, font, color.displayName().getString().toUpperCase(), lx + leftW / 2 + 1, ly + lh - 15, 0xFF2B2B2B, 1f, false);
        AdminUi.centered(g, font, color.displayName().getString().toUpperCase(), lx + leftW / 2, ly + lh - 16, AdminUi.WHITE, 1f, false);

        int fx = px + 12 + leftW + 10, fw = pw - 24 - leftW - 10;
        AdminUi.text(g, font, "Titulo", fx, py + 54, AdminUi.TEXT_DARK, 1f, false);
        AdminUi.text(g, font, "Texto", fx, py + 90, AdminUi.TEXT_DARK, 1f, false);
        AdminUi.text(g, font, "Vista previa del chat", fx, py + 126, AdminUi.TEXT_DARK, 1f, false);

        int pvY = py + 137, pvH = ph - 137 - 36 - 2;
        AdminUi.inset(g, fx, pvY, fw, pvH, 0xFF1C1C1C);
        g.enableScissor(fx + 1, pvY + 1, fx + fw - 1, pvY + pvH - 1);
        List<Component> lines = RollChat.lines(color, titleVal, textVal);
        int yy = pvY + 4;
        if (lines.isEmpty()) {
            AdminUi.text(g, font, "Sin titulo ni texto: no se manda nada al chat", fx + 5, yy, 0xFF8A8A8A, 1f, false);
        }
        for (Component c : lines) {
            for (FormattedCharSequence seq : font.split(c, fw - 10)) {
                g.drawString(font, seq, fx + 5, yy, 0xFFFFFFFF, false);
                yy += 10;
            }
        }
        g.disableScissor();

        if (System.currentTimeMillis() < statusUntil) {
            AdminUi.text(g, font, status, fx + fw - font.width(status), py + 54, 0xFF000000, 1f, false);
        }
        super.render(g, mx, my, pt);
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
