package com.zxkstudio.vidas.ranks;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/** Rangos del servidor. MIEMBRO es el predeterminado. */
public enum Rank {
    ADMIN("ADMIN", "admin", 0xFF1A1A),     // rojo intenso
    MOD("MOD", "mod", 0x55FFFF),           // cian
    ROL("ROL", "rol", 0xFF55FF),           // rosa
    MIEMBRO("MIEMBRO", "miembro", 0xA8E063); // verde claro, estilo uva verde

    public final String label;
    public final String command;
    public final int color;

    Rank(String label, String command, int color) {
        this.label = label;
        this.command = command;
        this.color = color;
    }

    public Style style() {
        return Style.EMPTY.withColor(color);
    }

    /** Fuente propia con el perro del servidor (assets/vidas/font/rangos.json). */
    private static final ResourceLocation ICON_FONT = new ResourceLocation("vidas", "rangos");

    /** El perro tenido con el color del rango, seguido de un espacio. */
    private MutableComponent icon() {
        return Component.empty()
                .append(Component.literal("\uE000").withStyle(style().withFont(ICON_FONT)))
                .append(" ");
    }

    /** "(perro) [PREFIJO] nombre" con el color del rango. */
    public MutableComponent decorate(String playerName) {
        return Component.empty()
                .append(icon())
                .append(Component.literal("[" + label + "] ").withStyle(style()))
                .append(Component.literal(playerName).withStyle(style()));
    }

    /** Igual que decorate, pero con el prefijo en negrita (lista de jugadores / tab). */
    public MutableComponent decorateTab(String playerName) {
        return Component.empty()
                .append(icon())
                .append(Component.literal("[" + label + "] ").withStyle(style().withBold(true)))
                .append(Component.literal(playerName).withStyle(style()));
    }

    /** "[PREFIJO]" solo, para mensajes. */
    public MutableComponent tag() {
        return Component.literal("[" + label + "]").withStyle(style());
    }
}
