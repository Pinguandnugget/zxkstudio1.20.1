package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import com.zxkstudio.ruleta.RuletaResultEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.common.MinecraftForge;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Menu de cubos. Cada cubo sigue la misma coreografia que la ruleta del video:
 * aparece con un destello blanco -> gira con desenfoque -> frena -> sus sectores se llenan del color
 * elegido -> se encoge -> se agranda con un estallido blanco y desaparece -> Momento Revil.
 */
public class RuletaMenuScreen extends Screen {
    private static final int CARD_W = 100, CARD_H = 128, GAP = 10, COLS = 4;
    private static final int APPEAR = 14, SPIN = 70, FILL = 34, HOLD = 16, SHRINK = 10, BURST = 14;

    private enum Phase { APPEAR, IDLE, SPIN, FILL, HOLD, SHRINK, BURST }

    private static final class Card {
        final RuletaColor color;
        float yaw, speed = 1.2f, fill;
        Phase phase = Phase.APPEAR;
        int ticks;
        Button button;
        int x, y;
        Card(RuletaColor c) { this.color = c; this.yaw = c.ordinal() * 40f; this.ticks = -c.ordinal() * 3; }
    }

    private final Map<RuletaColor, Card> cards = new EnumMap<>(RuletaColor.class);
    private Card active;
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
                    b -> startRoll(card)).bounds(card.x + 8, card.y + CARD_H - 26, CARD_W - 16, 20).build());
            card.button.active = false;
        }
    }

    private void startRoll(Card card) {
        if (active != null || card.phase != Phase.IDLE) return;
        active = card;
        card.phase = Phase.SPIN;
        card.ticks = 0;
        card.fill = 0f;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    private void sound(net.minecraft.sounds.SoundEvent s, float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch));
    }

    @Override
    public void tick() {
        age++;
        for (Card c : cards.values()) {
            c.ticks++;
            if (c.ticks < 0) continue;
            switch (c.phase) {
                case APPEAR -> {
                    c.yaw += 4f;
                    if (c.ticks == 0) sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f + c.color.ordinal() * 0.05f);
                    if (c.ticks >= APPEAR) { c.phase = Phase.IDLE; c.ticks = 0; c.speed = 1.2f; }
                }
                case IDLE -> c.yaw += c.speed;
                case SPIN -> {
                    float p = Math.min(1f, c.ticks / (float) SPIN);
                    c.speed = 5f + 46f * (1f - p) * (1f - p);
                    c.yaw += c.speed;
                    if (c.ticks % 5 == 0 && p < 1f) sound(SoundEvents.NOTE_BLOCK_HAT.value(), 0.7f + p * 0.9f);
                    if (c.ticks >= SPIN) { c.phase = Phase.FILL; c.ticks = 0; }
                }
                case FILL -> {
                    c.yaw += 5f;
                    float before = c.fill;
                    c.fill = Math.min(8f, c.ticks / 4f);
                    if ((int) before != (int) c.fill) sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f + c.fill * 0.08f);
                    if (c.ticks >= FILL) { c.phase = Phase.HOLD; c.ticks = 0; c.fill = 8f; }
                }
                case HOLD -> {
                    c.yaw += 3f;
                    if (c.ticks >= HOLD) { c.phase = Phase.SHRINK; c.ticks = 0; }
                }
                case SHRINK -> {
                    c.yaw += 9f;
                    if (c.ticks >= SHRINK) { c.phase = Phase.BURST; c.ticks = 0; sound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.0f); }
                }
                case BURST -> {
                    c.yaw += 12f;
                    if (c.ticks >= BURST) {
                        MinecraftForge.EVENT_BUS.post(new RuletaResultEvent(c.color));
                        minecraft.setScreen(new RevilMomentScreen(this, c.color));
                        return;
                    }
                }
            }
            if (c.button != null) c.button.active = active == null && c.phase == Phase.IDLE;
        }
    }

    /** Lo llama RevilMomentScreen al cerrarse: los cubos vuelven a aparecer con su destello. */
    void resetAfterReveal() {
        active = null;
        for (Card c : cards.values()) {
            c.phase = Phase.APPEAR; c.fill = 0f; c.speed = 1.2f; c.ticks = -c.color.ordinal() * 2;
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
        boolean busy = c.phase != Phase.IDLE && c.phase != Phase.APPEAR;
        int panelAlpha = visible ? 0xE0 : 0x60;
        int border = busy ? c.color.argb() : c.color.argb(visible ? 150 : 40);
        g.fill(x - 1, y - 1, x + CARD_W + 1, y + CARD_H + 1, border);
        g.fill(x, y, x + CARD_W, y + CARD_H, (panelAlpha << 24) | 0x0C0B14);
        if (!visible) return;

        float cx = x + CARD_W / 2f, cy = y + 50;
        float scale = 1f, alpha = 1f, glow = 0f, bob = 0f, blur = 0f, whiteCore = 0f;
        float fill = c.fill;
        switch (c.phase) {
            case APPEAR -> {
                float p = Math.max(0f, Math.min(1f, t / APPEAR));
                scale = Math.max(0.05f, easeOutBack(p));
                alpha = Math.min(1f, p * 2.5f);
                glow = (1f - p) * (1f - p);                 // destello blanco al aparecer
                whiteCore = (1f - p) * 0.8f;
            }
            case IDLE -> bob = (float) Math.sin((age + pt) * 0.08f + c.color.ordinal()) * 2.5f;
            case SPIN -> blur = Math.min(40f, c.speed * 0.9f);
            case FILL -> { blur = 6f; glow = 0.25f; }
            case HOLD -> {
                scale = 1f + 0.06f * (float) Math.sin(t * 1.4f);
                glow = 0.35f + 0.25f * (float) Math.sin(t * 1.4f);
            }
            case SHRINK -> {
                float p = Math.min(1f, t / SHRINK);
                scale = 1f - 0.45f * p * p * (3f - 2f * p);
                glow = 0.35f;
            }
            case BURST -> {
                float p = Math.min(1f, t / BURST);
                scale = 0.55f + 1.7f * p * p;
                alpha = 1f - p * p;
                glow = p;                                     // estallido blanco que se lo come todo
                whiteCore = p;
            }
        }
        float half = 29f * scale;
        float yaw = c.yaw + c.speed * pt;
        float cyy = cy + bob;

        if (glow > 0f) CubeRenderer.glow(g, cx, cyy, 64f * Math.max(0.6f, scale), 1f, 1f, 1f, glow * 0.55f);
        else if (c.phase == Phase.IDLE) CubeRenderer.glow(g, cx, cyy, 46f, c.color.r() / 255f, c.color.g() / 255f, c.color.b() / 255f, 0.16f);

        CubeRenderer.draw(g, cx, cyy, half, yaw, 22f, c.color, fill, alpha, blur);

        if (whiteCore > 0f) CubeRenderer.glow(g, cx, cyy, 52f * Math.max(0.6f, scale), 1f, 1f, 1f, whiteCore);

        // destellos alrededor mientras se rellena
        if (c.phase == Phase.FILL || c.phase == Phase.HOLD || c.phase == Phase.SHRINK) {
            Random r = new Random(c.color.ordinal() * 97L);
            for (int i = 0; i < 9; i++) {
                float ang = r.nextFloat() * 6.2832f, rad = 26f + r.nextFloat() * 22f, ph = r.nextFloat() * 6.2832f;
                float tw = 0.5f + 0.5f * (float) Math.sin((age + pt) * 0.35f + ph);
                CubeRenderer.spark(g, cx + (float) Math.cos(ang) * rad, cyy + (float) Math.sin(ang) * rad,
                        4f + 5f * tw, 1f, 0.95f, 0.8f, tw);
            }
        }

        int nameColor = c.phase == Phase.BURST ? 0xFFFFFFFF : c.color.argb();
        g.drawCenteredString(font, c.color.displayName(), x + CARD_W / 2, y + 96, nameColor);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return active == null;
    }
}
