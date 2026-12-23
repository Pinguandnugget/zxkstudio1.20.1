package com.zxkstudio.pozo.client;

import com.zxkstudio.pozo.Pozo;
import com.zxkstudio.pozo.net.OpenPozoPacket;
import com.zxkstudio.pozo.net.PozoRevivePacket;
import com.zxkstudio.vidas.net.Network;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Paso 2: confirmar. Aceptar manda el deseo al servidor, cierra la GUI y empieza la animacion del pozo. */
public class PozoConfirmScreen extends Screen {
    private static final int W = 240, H = 190;

    private final Screen parent;
    private final OpenPozoPacket data;
    private final OpenPozoPacket.Dead target;
    private int left, top;

    public PozoConfirmScreen(Screen parent, OpenPozoPacket data, OpenPozoPacket.Dead target) {
        super(Component.literal("Confirmar"));
        this.parent = parent;
        this.data = data;
        this.target = target;
    }

    private boolean gold() {
        return data.gold() > 0;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        addRenderableWidget(Button.builder(Component.literal("✔ Aceptar").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), b -> accept())
                .bounds(left + 16, top + H - 34, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Volver"), b -> Minecraft.getInstance().setScreen(parent))
                .bounds(left + W - 116, top + H - 34, 100, 20).build());
    }

    private void accept() {
        Network.sendToServer(new PozoRevivePacket(data.pos(), target.id()));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_ACTIVATE, 1.2f, 1f));
        Minecraft.getInstance().setScreen(null); // se cierra la GUI y el servidor lanza la animacion del pozo
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        PozoUi.frame(g, left, top, left + W, top + H);
        PozoUi.sparkles(g, left + 4, top + 4, left + W - 4, top + H - 4);

        g.drawCenteredString(font, Component.literal("¿Revivir a este jugador?"), left + W / 2, top + 12, PozoUi.GOLD);

        // cabeza grande con halo que late
        int cx = left + W / 2, cy = top + 62;
        float pulse = 0.5f + 0.5f * (float) Math.sin(Util.getMillis() / 350.0);
        for (int r = 4; r >= 1; r--) {
            int a = Math.round((18 + 22 * pulse) / r);
            g.fill(cx - 24 - r * 2, cy - 24 - r * 2, cx + 24 + r * 2, cy + 24 + r * 2, TeethHud.withAlpha(PozoUi.GOLD, a / 255f * 4f));
        }
        g.fill(cx - 26, cy - 26, cx + 26, cy + 26, PozoUi.GOLD_DARK);
        PozoUi.head(g, target.id(), target.name(), cx - 24, cy - 24, 48);
        g.renderOutline(cx - 26, cy - 26, 52, 52, PozoUi.GOLD);

        g.pose().pushPose();
        g.pose().translate(cx, top + 96, 0);
        g.pose().scale(1.4f, 1.4f, 1f);
        g.drawCenteredString(font, Component.literal(target.name()).withStyle(ChatFormatting.BOLD), 0, 0, 0xFFFFFFFF);
        g.pose().popPose();
        g.drawCenteredString(font, "☠ caído hace " + PozoUi.ago(target.since()), cx, top + 112, 0xFF999999);

        // coste
        if (gold()) {
            g.drawCenteredString(font, Component.literal("Se usará 1 Diente de Oro").withStyle(ChatFormatting.GOLD), cx, top + 128, 0xFFFFFFFF);
            g.drawCenteredString(font, Component.literal("Tus deseos no se gastan").withStyle(ChatFormatting.GRAY), cx, top + 140, 0xFFFFFFFF);
        } else {
            g.drawCenteredString(font, Component.literal("Gastará 1 deseo").withStyle(ChatFormatting.YELLOW), cx, top + 126, 0xFFFFFFFF);
            int rowW = Pozo.MAX_TEETH * (TeethHud.W + 3);
            PozoUi.teethRow(g, cx - rowW / 2 - 18, top + 138, 1, data.teeth(), Pozo.MAX_TEETH, 3);
            g.drawString(font, "→", cx - rowW / 2 - 18 + rowW + 2, top + 140, 0xFFAAAAAA, false);
            PozoUi.teethRow(g, cx - rowW / 2 - 18 + rowW + 16, top + 138, 1, Math.max(0, data.teeth() - 1), Pozo.MAX_TEETH, 3);
        }
        g.drawCenteredString(font, Component.literal("Volverá con " + Pozo.REVIVE_LIVES + " vidas").withStyle(ChatFormatting.RED), cx, top + 154, 0xFFFFFFFF);

        super.render(g, mx, my, pt);
    }
}
