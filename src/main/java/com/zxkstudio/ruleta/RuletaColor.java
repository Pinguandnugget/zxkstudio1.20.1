package com.zxkstudio.ruleta;

import net.minecraft.network.chat.Component;

/**
 * Los 8 colores de la antigua ruleta. Cada uno tiene su propio cubo con su color de animacion.
 * Cambia el orden o los valores libremente; el menu se arma solo a partir de este enum.
 */
public enum RuletaColor {
    ROJO(0xE02B2B),
    NARANJA(0xFF8A1F),
    AMARILLO(0xFFD61F),
    VERDE(0x2EDB3F),
    CIAN(0x1FD9E8),
    AZUL(0x2D4FE8),
    MORADO(0x9B30E0),
    ROSA(0xFF3FA8);

    public final int rgb;

    RuletaColor(int rgb) {
        this.rgb = rgb;
    }

    public int r() { return (rgb >> 16) & 0xFF; }
    public int g() { return (rgb >> 8) & 0xFF; }
    public int b() { return rgb & 0xFF; }

    /** Color opaco ARGB para usar en GuiGraphics. */
    public int argb() { return 0xFF000000 | rgb; }

    public int argb(int alpha) { return (alpha << 24) | rgb; }

    public Component displayName() {
        return Component.translatable("ruleta.zxkstudio.color." + name().toLowerCase());
    }
}
