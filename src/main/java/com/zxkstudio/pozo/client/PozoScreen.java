package com.zxkstudio.pozo.client;

import com.zxkstudio.pozo.Pozo;
import com.zxkstudio.pozo.net.OpenPozoPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Paso 1: lista de caidos. Click en uno -> pantalla de confirmacion. */
public class PozoScreen extends Screen {
    private static final int W = 300, H = 214;
    private static final int CARD_H = 30, CARD_GAP = 4;

    private final OpenPozoPacket data;
    private final List<OpenPozoPacket.Dead> shown = new ArrayList<>();
    private EditBox search;
    private int left, top;
    private int listX1, listY1, listX2, listY2;
    private float scroll;
    private int hovered = -1;

    public PozoScreen(OpenPozoPacket data) {
        super(Component.translatable("block.vidas.pozo_deseos"));
        this.data = data;
    }

    private boolean canPay() {
        return data.gold() > 0 || data.teeth() > 0;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        listX1 = left + 14;
        listX2 = left + W - 20;
        listY1 = top + 78;
        listY2 = top + H - 16;

        search = new EditBox(font, left + 14, top + 56, W - 28, 16, Component.literal("Buscar"));
        search.setHint(Component.literal("Buscar jugador...").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        search.setResponder(s -> refilter());
        addRenderableWidget(search);
        refilter();
    }

    private void refilter() {
        String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        shown.clear();
        for (OpenPozoPacket.Dead d : data.dead()) {
            if (q.isEmpty() || d.name().toLowerCase(Locale.ROOT).contains(q)) shown.add(d);
        }
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private int contentH() {
        return shown.size() * (CARD_H + CARD_GAP);
    }

    private float maxScroll() {
        return Math.max(0, contentH() - (listY2 - listY1));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        PozoUi.frame(g, left, top, left + W, top + H);
        PozoUi.sparkles(g, left + 4, top + 4, left + W - 4, top + H - 4);

        // ---- cabecera
        g.pose().pushPose();
        g.pose().translate(left + W / 2f, top + 12, 0);
        g.pose().scale(1.5f, 1.5f, 1f);
        g.drawCenteredString(font, Component.literal("✦ Pozo de los Deseos ✦"), 0, 0, PozoUi.GOLD);
        g.pose().popPose();
        g.drawCenteredString(font, Component.literal("Elige a quien quieres traer de vuelta").withStyle(net.minecraft.ChatFormatting.GRAY),
                left + W / 2, top + 28, 0xFFAAAAAA);

        // ---- dientes y diente de oro
        g.drawString(font, "Tus deseos", left + 14, top + 40, 0xFFDDDDDD, false);
        PozoUi.teethRow(g, left + 14 + font.width("Tus deseos") + 8, top + 36, 1, data.teeth(), Pozo.MAX_TEETH, 3);
        String gold = "Dientes de oro: " + data.gold();
        g.drawString(font, gold, left + W - 14 - font.width(gold), top + 40, data.gold() > 0 ? PozoUi.GOLD_LIGHT : 0xFF777777, false);

        // ---- lista
        g.fill(listX1 - 2, listY1 - 2, listX2 + 8, listY2 + 2, 0x55000000);
        hovered = -1;
        g.enableScissor(listX1, listY1, listX2, listY2);
        if (shown.isEmpty()) {
            Component none = Component.literal(data.dead().isEmpty() ? "Nadie ha caído... por ahora." : "Nadie coincide con la búsqueda.")
                    .withStyle(net.minecraft.ChatFormatting.DARK_GRAY);
            g.drawCenteredString(font, none, (listX1 + listX2) / 2, (listY1 + listY2) / 2 - 4, 0xFF777777);
        }
        for (int i = 0; i < shown.size(); i++) {
            int y = listY1 + i * (CARD_H + CARD_GAP) - (int) scroll;
            if (y + CARD_H < listY1 || y > listY2) continue;
            boolean over = mx >= listX1 && mx < listX2 && my >= Math.max(y, listY1) && my < Math.min(y + CARD_H, listY2);
            if (over) hovered = i;
            card(g, shown.get(i), listX1, y, listX2 - listX1, over);
        }
        g.disableScissor();

        // ---- barra de scroll
        if (maxScroll() > 0) {
            int trackH = listY2 - listY1;
            int barH = Math.max(14, (int) (trackH * (trackH / (float) contentH())));
            int barY = listY1 + (int) ((trackH - barH) * (scroll / maxScroll()));
            g.fill(listX2 + 3, listY1, listX2 + 6, listY2, 0x66000000);
            g.fill(listX2 + 3, barY, listX2 + 6, barY + barH, PozoUi.GOLD);
        }

        // ---- pie
        String foot = canPay() ? (data.gold() > 0 ? "Se usará 1 Diente de Oro: no gasta tus deseos" : "Revivir gasta 1 deseo")
                : "No tienes deseos ni dientes de oro";
        g.drawCenteredString(font, Component.literal(foot), left + W / 2, top + H - 12, canPay() ? 0xFF999999 : 0xFFFF6666);

        super.render(g, mx, my, pt);
    }

    private void card(GuiGraphics g, OpenPozoPacket.Dead d, int x, int y, int w, boolean over) {
        boolean ok = canPay();
        int bg = over && ok ? 0xCC3A2A0C : 0xCC22190B;
        g.fill(x, y, x + w, y + CARD_H, bg);
        g.renderOutline(x, y, w, CARD_H, over && ok ? PozoUi.GOLD : 0xFF4A3A18);
        if (over && ok) g.fill(x, y, x + 2, y + CARD_H, PozoUi.GOLD_LIGHT);
        PozoUi.head(g, d.id(), d.name(), x + 7, y + 5, 20);
        g.renderOutline(x + 6, y + 4, 22, 22, ok ? PozoUi.GOLD_DARK : 0xFF333333);
        g.drawString(font, Component.literal(d.name()).withStyle(net.minecraft.ChatFormatting.BOLD), x + 36, y + 6, ok ? 0xFFFFFFFF : 0xFF888888, true);
        g.drawString(font, "☠ caído hace " + PozoUi.ago(d.since()), x + 36, y + 18, 0xFF9A9A9A, false);
        if (over && ok) {
            String go = "Revivir ▸";
            g.drawString(font, go, x + w - 8 - font.width(go), y + 11, PozoUi.GOLD_LIGHT, true);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button == 0 && hovered >= 0 && hovered < shown.size()) {
            if (!canPay()) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1f));
                return true;
            }
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
            Minecraft.getInstance().setScreen(new PozoConfirmScreen(this, data, shown.get(hovered)));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Mth.clamp(scroll - (float) delta * 18f, 0, maxScroll());
        return true;
    }
}
