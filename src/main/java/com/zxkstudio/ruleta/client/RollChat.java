package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.ChatFormatting;

import java.util.ArrayList;
import java.util.List;

/** El mensaje que sale en el chat cuando termina la tirada (y la vista previa del panel de admin). */
public final class RollChat {
    private static final String SEP = "━━━━━━━━━━━━━━━━━━";

    private RollChat() {}

    public static boolean isEmpty(String title, String text) {
        return (title == null || title.isBlank()) && (text == null || text.isBlank());
    }

    /** Separador, titulo en negrita con el color del cubo y el texto (\n o \\n = salto de linea). */
    public static List<Component> lines(RuletaColor color, String title, String text) {
        List<Component> out = new ArrayList<>();
        if (isEmpty(title, text)) return out;
        out.add(Component.literal(SEP).withStyle(ChatFormatting.DARK_GRAY));
        if (title != null && !title.isBlank()) {
            MutableComponent t = Component.literal("✦ " + title.strip() + " ✦")
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(color.rgb)).withBold(true));
            out.add(t);
        }
        if (text != null && !text.isBlank()) {
            for (String line : text.replace("\\n", "\n").split("\n")) {
                if (!line.isBlank()) out.add(Component.literal(line.strip()).withStyle(ChatFormatting.WHITE));
            }
        }
        out.add(Component.literal(SEP).withStyle(ChatFormatting.DARK_GRAY));
        return out;
    }
}
