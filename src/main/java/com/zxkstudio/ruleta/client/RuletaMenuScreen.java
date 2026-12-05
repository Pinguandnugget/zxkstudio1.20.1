package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.EnumMap;
import java.util.Map;

/**
 * Menu para elegir el cubo. Aqui los cubos solo aparecen (destello blanco) y giran tranquilos;
 * la tirada completa es un overlay ({@link RollOverlay}) en el centro de la pantalla: el menu se cierra y el jugador sigue jugando.
 */
public class RuletaMenuScreen extends Screen {
    private static final int CARD_W = 100, CARD_H = 128, GAP = 10, COLS = 4, APPEAR = 14;

    private static final class Card {
        final RuletaColor color;
        float yaw;
        int ticks;
        int x, y;
        Button button;
        Card(RuletaColor c) { this.color = c; this.yaw = c.ordinal() * 40f; this.ticks = -c.ordinal() * 3; }
    }

    private final Map<RuletaColor, Card> cards = new EnumMap<>(RuletaColor.class);
    private int age;

    public RuletaMenuScreen() {
        super(Component.translatable("ruleta.zxkstudio.title"));
        for (RuletaColor c : RuletaColor.values()) cards.put(c, new Card(c));
    }

    @Override
    protected void init() {
        RuletaColor[] all = RuletaColor.values();
        int rows = (all.length + COLS - 1) / COLS;
        int totalW = COLS * CARD_W + (COLS - 1) * GAP;
        int totalH = rows * CARD_H + (rows - 1) * GAP;
        int x0 = (width - totalW) / 2;
        int y0 = Math.max(34, (height - totalH) / 2 + 8);
        for (int i = 0; i < all.length; i++) {
            Card card = cards.get(all[i]);
            card.x = x0 + (i % COLS) * (CARD_W + GAP);
            card.y = y0 + (i / COLS) * (CARD_H + GAP);
            card.button = addRenderableWidget(Button.builder(Component.translatable("ruleta.zxkstudio.roll"),
                    b -> roll(card)).bounds(card.x + 8, card.y + CARD_H - 26, CARD_W - 16, 20).build());
            card.button.active = card.ticks >= APPEAR;
        }
    }

    /** El menu se retira y la animacion del cubo se ejecuta en el centro de la pantalla. */
    private void roll(Card card) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        minecraft.setScreen(null);                           // el menu se cierra y el jugador sigue jugando
        if (!RollOverlay.start(card.color) && minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.translatable("ruleta.zxkstudio.busy"), true);
        }
    }

    @Override
    public void tick() {
        age++;
        for (Card c : cards.values()) {
            c.ticks++;
            if (c.ticks < 0) continue;
            if (c.ticks == 0) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f + c.color.ordinal() * 0.05f));
            }
            c.yaw += c.ticks < APPEAR ? 4f : 1.2f;
            if (c.button != null) c.button.active = c.ticks >= APPEAR;
        }
    }

    private static float easeOutBack(float x) {
        float c1 = 1.70158f, c3 = c1 + 1f, t = x - 1f;
        return 1f + c3 * t * t * t + c1 * t * t;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 14, 0xFFE6B422);
        for (Card c : cards.values()) renderCard(g, c, pt);
        super.render(g, mouseX, mouseY, pt);
    }

    private void renderCard(GuiGraphics g, Card c, float pt) {
        int x = c.x, y = c.y;
        float t = c.ticks + pt;
        boolean visible = c.ticks >= 0 || (c.ticks == -1 && pt > 0.5f);
        g.fill(x - 1, y - 1, x + CARD_W + 1, y + CARD_H + 1, c.color.argb(visible ? 150 : 40));
        g.fill(x, y, x + CARD_W, y + CARD_H, ((visible ? 0xE0 : 0x60) << 24) | 0x0C0B14);
        if (!visible) return;

        float cx = x + CARD_W / 2f, cy = y + 50;
        float scale = 1f, alpha = 1f, glow = 0f, whiteCore = 0f, bob = 0f;
        if (t < APPEAR) {                                            // destello blanco -> cubo
            float p = Math.max(0f, Math.min(1f, t / APPEAR));
            scale = Math.max(0.05f, easeOutBack(p));
            alpha = Math.min(1f, p * 2.5f);
            glow = (1f - p) * (1f - p);
            whiteCore = (1f - p) * 0.8f;
        } else {
            bob = (float) Math.sin((age + pt) * 0.08f + c.color.ordinal()) * 2.5f;
        }
        float cyy = cy + bob;
        if (glow > 0f) CubeRenderer.glow(g, cx, cyy, 64f * Math.max(0.6f, scale), 1f, 1f, 1f, glow * 0.55f);
        else CubeRenderer.glow(g, cx, cyy, 46f, c.color.r() / 255f, c.color.g() / 255f, c.color.b() / 255f, 0.16f);

        CubeRenderer.draw(g, cx, cyy, 29f * scale, c.yaw + 1.2f * pt, 22f, c.color, 0f, alpha, 0f);

        if (whiteCore > 0f) CubeRenderer.glow(g, cx, cyy, 52f * Math.max(0.6f, scale), 1f, 1f, 1f, whiteCore);
        g.drawCenteredString(font, c.color.displayName(), x + CARD_W / 2, y + 96, c.color.argb());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
