package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import com.zxkstudio.ruleta.RuletaResultEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.common.MinecraftForge;

import java.util.EnumMap;
import java.util.Map;

/**
 * Menu con un cubo giratorio por cada color. Al pulsar "Tirar" el cubo gira rapido, frena,
 * se rellena de su color y se lanza la animacion del Momento Revil.
 */
public class RuletaMenuScreen extends Screen {
    private static final int CARD_W = 96, CARD_H = 124, GAP = 10, COLS = 4;
    private static final int SPIN_TICKS = 70, FILL_TICKS = 20, HOLD_TICKS = 14;

    private enum Phase { IDLE, SPIN, FILL, HOLD }

    private static final class Card {
        final RuletaColor color;
        float yaw, speed = 1.2f, fill;
        float pitch = 22f;
        Phase phase = Phase.IDLE;
        int ticks;
        Button button;
        Card(RuletaColor c, float yaw) { this.color = c; this.yaw = yaw; }
    }

    private final Map<RuletaColor, Card> cards = new EnumMap<>(RuletaColor.class);
    private Card active;

    public RuletaMenuScreen() {
        super(Component.translatable("ruleta.zxkstudio.title"));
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
            RuletaColor col = all[i];
            Card card = cards.computeIfAbsent(col, c -> new Card(c, c.ordinal() * 40f));
            int x = x0 + (i % COLS) * (CARD_W + GAP);
            int y = y0 + (i / COLS) * (CARD_H + GAP);
            card.button = addRenderableWidget(Button.builder(Component.translatable("ruleta.zxkstudio.roll"),
                    b -> startRoll(card)).bounds(x + 8, y + CARD_H - 26, CARD_W - 16, 20).build());
            card.button.active = active == null;
            layout.put(card, new int[]{x, y});
        }
    }

    private final Map<Card, int[]> layout = new java.util.IdentityHashMap<>();

    private void startRoll(Card card) {
        if (active != null) return;
        active = card;
        card.phase = Phase.SPIN;
        card.ticks = 0;
        card.fill = 0f;
        for (Card c : cards.values()) c.button.active = false;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    @Override
    public void tick() {
        for (Card c : cards.values()) {
            if (c.phase == Phase.IDLE) {
                c.yaw += c.speed;
                continue;
            }
            c.ticks++;
            switch (c.phase) {
                case SPIN -> {
                    float p = Math.min(1f, c.ticks / (float) SPIN_TICKS);
                    c.speed = 5f + 45f * (1f - p) * (1f - p);          // frena con ease-out
                    c.yaw += c.speed;
                    if (c.ticks % 6 == 0 && p < 1f) {
                        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.get(), 0.8f + p * 0.8f));
                    }
                    if (c.ticks >= SPIN_TICKS) { c.phase = Phase.FILL; c.ticks = 0; }
                }
                case FILL -> {
                    c.speed = 5f;
                    c.yaw += c.speed;
                    c.fill = Math.min(1f, c.ticks / (float) FILL_TICKS);
                    if (c.ticks >= FILL_TICKS) {
                        c.phase = Phase.HOLD; c.ticks = 0;
                        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f));
                    }
                }
                case HOLD -> {
                    c.yaw += 8f;
                    if (c.ticks >= HOLD_TICKS) {
                        MinecraftForge.EVENT_BUS.post(new RuletaResultEvent(c.color));
                        minecraft.setScreen(new RevilMomentScreen(this, c.color));
                    }
                }
                default -> { }
            }
        }
    }

    /** Lo llama RevilMomentScreen al cerrarse: deja todos los cubos listos para otra tirada. */
    void resetAfterReveal() {
        active = null;
        for (Card c : cards.values()) {
            c.phase = Phase.IDLE; c.fill = 0f; c.speed = 1.2f; c.ticks = 0;
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
        for (Card c : cards.values()) {
            int[] pos = layout.get(c);
            if (pos == null) continue;
            int x = pos[0], y = pos[1];
            boolean busy = c.phase != Phase.IDLE;
            int border = busy ? c.color.argb() : c.color.argb(140);
            g.fill(x - 1, y - 1, x + CARD_W + 1, y + CARD_H + 1, border);
            g.fill(x, y, x + CARD_W, y + CARD_H, 0xE0101018);
            float flash = c.phase == Phase.HOLD ? 0.5f + 0.5f * (float) Math.sin((c.ticks + pt) * 1.2f) : 0f;
            if (flash > 0) g.fill(x, y, x + CARD_W, y + CARD_H, c.color.argb((int) (flash * 70)));
            float yaw = c.yaw + c.speed * pt;
            CubeRenderer.draw(g, x + CARD_W / 2f, y + 46, 27, yaw, c.pitch, c.color, c.fill);
            g.drawCenteredString(font, c.color.displayName(), x + CARD_W / 2, y + 90, c.color.argb());
        }
        super.render(g, mouseX, mouseY, pt);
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
