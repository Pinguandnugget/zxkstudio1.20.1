package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** El mensaje que sale en el chat cuando termina la tirada (y la vista previa del panel de admin). */
public final class RollChat {
    private static final String SEP = "━━━━━━━━━━━━━━━━━━";

    private RollChat() {}

    public static boolean isEmpty(String title, String text) {
        return (title == null || title.isBlank()) && (text == null || text.isBlank());
    }

    /** Color "neon": el del cubo llevado al maximo brillo y un toque hacia el blanco, como un tubo encendido. */
    public static int neon(RuletaColor c) {
        int m = Math.max(c.r(), Math.max(c.g(), c.b()));
        float k = 255f / Math.max(1, m);
        int[] v = {Math.round(c.r() * k), Math.round(c.g() * k), Math.round(c.b() * k)};
        for (int i = 0; i < 3; i++) v[i] = Math.min(255, Math.round(v[i] + (255 - v[i]) * 0.18f));
        return (v[0] << 16) | (v[1] << 8) | v[2];
    }

    /**
     * Titulo SIEMPRE en MAYUSCULAS, en negrita y en neon del color del cubo; el texto en letra normal con el color
     * del cubo (\n o salto real = nueva linea). Los separadores van en una version oscura del mismo color.
     */
    public static List<Component> lines(RuletaColor color, String title, String text) {
        List<Component> out = new ArrayList<>();
        if (isEmpty(title, text)) return out;
        int dim = ((color.r() / 3) << 16) | ((color.g() / 3) << 8) | (color.b() / 3);
        Style sepStyle = Style.EMPTY.withColor(TextColor.fromRgb(Math.max(dim, 0x303030)));
        out.add(Component.literal(SEP).withStyle(sepStyle));
        if (title != null && !title.isBlank()) {
            out.add(Component.literal("\u2726 " + title.strip().toUpperCase(Locale.ROOT) + " \u2726")
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(neon(color))).withBold(true)));
        }
        if (text != null && !text.isBlank()) {
            Style body = Style.EMPTY.withColor(TextColor.fromRgb(color.rgb)).withBold(false);
            for (String line : text.replace("\\n", "\n").split("\n")) {
                if (!line.isBlank()) out.add(Component.literal(line.strip()).withStyle(body));
            }
        }
        out.add(Component.literal(SEP).withStyle(sepStyle));
        return out;
    }
}
