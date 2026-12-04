package com.zxkstudio.ruleta.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zxkstudio.ruleta.RuletaColor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

import java.util.Random;

/**
 * Animacion "Momento Revil": craneo zombie con el cerebro al aire, boca que abre y cierra y lengua
 * ondulante (spritesheet de 16 frames). Paleta: verde oscuro + rojo (el morado original ahora es rojo).
 */
public class RevilMomentScreen extends Screen {
    private static final ResourceLocation SKULL = new ResourceLocation("zxkstudio", "textures/gui/revil/revil_skull.png");
    private static final int FRAME_W = 64, FRAME_H = 92, FRAMES = 16;
    private static final int DARK_GREEN = 0x0A4A14, BLOOD = 0x8A0010;
    private static final int TOTAL_TICKS = 110, GLITCH_TICKS = 14, FADE_TICKS = 12;

    private final RuletaMenuScreen parent;
    private final RuletaColor color;
    private int age;

    public RevilMomentScreen(RuletaMenuScreen parent, RuletaColor color) {
        super(Component.translatable("ruleta.zxkstudio.revil"));
        this.parent = parent;
        this.color = color;
    }

    @Override
    protected void init() {
        if (age == 0) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ZOMBIE_VILLAGER_CONVERTED, 0.7f));
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WITHER_SPAWN, 1.6f));
        }
    }

    @Override
    public void tick() {
        age++;
        if (age == 40 || age == 75) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ZOMBIE_AMBIENT, 0.6f));
        }
        if (age >= TOTAL_TICKS) onClose();
    }

    private static float easeOutBack(float x) {
        float c1 = 1.70158f, c3 = c1 + 1f;
        float t = x - 1f;
        return 1f + c3 * t * t * t + c1 * t * t;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = age + pt;
        // fondo: negro verdoso + pulso rojo con el "latido"
        g.fill(0, 0, width, height, 0xF0020804);
        g.fillGradient(0, 0, width, height / 2, 0x00000000, 0x66000000 | DARK_GREEN);
        g.fillGradient(0, height / 2, width, height, 0x66000000 | DARK_GREEN, 0x00000000);
        float beat = Math.max(0f, (float) Math.sin(t * 0.55f));
        g.fill(0, 0, width, height, ((int) (beat * beat * 46) << 24) | BLOOD);
        g.fillGradient(0, 0, width, 22, 0xAA000000 | BLOOD, 0x00000000);
        g.fillGradient(0, height - 22, width, height, 0x00000000, 0xAA000000 | BLOOD);

        // gotas de sangre cayendo (deterministas)
        Random rnd = new Random(1234);
        for (int i = 0; i < 42; i++) {
            int x = rnd.nextInt(width);
            float speed = 1.2f + rnd.nextFloat() * 2.6f;
            float y0 = rnd.nextFloat() * height;
            int y = (int) ((y0 + t * speed) % height);
            g.fill(x, y, x + 2, y + 6, 0xCC000000 | BLOOD | 0x300000);
            g.fill(x, y + 6, x + 2, y + 8, 0x88000000 | BLOOD);
        }

        // craneo
        float baseScale = Math.max(2f, Math.min(6f, height * 0.55f / FRAME_H));
        float p = Math.min(1f, t / 10f);
        float s = baseScale * easeOutBack(p);
        int frame = (int) (t * 0.5f) % FRAMES;
        float cx = width / 2f, cy = height / 2f + 6;
        float shake = 0f;
        if (t < GLITCH_TICKS) shake = 7f * (1f - t / GLITCH_TICKS);
        else shake = beat * 0.8f;
        Random gr = new Random(age * 31L);
        float ox = (gr.nextFloat() - 0.5f) * 2f * shake;
        float oy = (gr.nextFloat() - 0.5f) * shake;

        PoseStack ps = g.pose();
        if (t < GLITCH_TICKS + 6) {                       // aberracion cromatica de entrada
            skull(g, ps, cx + ox - 4, cy + oy, s, frame, 1f, 0.15f, 0.15f, 0.55f);
            skull(g, ps, cx + ox + 4, cy + oy, s, frame, 0.1f, 0.9f, 0.2f, 0.55f);
        }
        skull(g, ps, cx + ox, cy + oy, s, frame, 1f, 1f, 1f, 1f);

        // cubo del color que salio, flotando sobre la cabeza
        float cubeY = cy - FRAME_H * s / 2f - 18 + (float) Math.sin(t * 0.15f) * 3f;
        if (p >= 1f) CubeRenderer.draw(g, cx, cubeY, 18, t * 5f, 24f, color, 1f);

        // titulo
        float ts = 3f;
        ps.pushPose();
        ps.translate(cx, cy + FRAME_H * s / 2f + 10, 0);
        ps.scale(ts, ts, 1f);
        Component title = Component.translatable("ruleta.zxkstudio.revil");
        int tw = font.width(title);
        g.drawString(font, title, -tw / 2 + 1, 1, 0xFF000000 | DARK_GREEN, false);
        g.drawString(font, title, -tw / 2, 0, 0xFFE02B2B, false);
        ps.popPose();
        g.drawCenteredString(font, color.displayName(), (int) cx, (int) (cy + FRAME_H * s / 2f + 10 + 10 * ts), color.argb());

        // fundido final
        if (age > TOTAL_TICKS - FADE_TICKS) {
            float f = Math.min(1f, (t - (TOTAL_TICKS - FADE_TICKS)) / FADE_TICKS);
            g.fill(0, 0, width, height, ((int) (f * 255) << 24));
        }
    }

    private void skull(GuiGraphics g, PoseStack ps, float x, float y, float scale, int frame,
                       float r, float gg, float b, float a) {
        ps.pushPose();
        ps.translate(x, y, 0);
        ps.scale(scale, scale, 1f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(r, gg, b, a);
        g.blit(SKULL, -FRAME_W / 2, -FRAME_H / 2, 0, frame * FRAME_H, FRAME_W, FRAME_H, FRAME_W, FRAME_H * FRAMES);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
        ps.popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (age > 30) { onClose(); return true; }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void onClose() {
        parent.resetAfterReveal();
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
