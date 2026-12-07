package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import net.minecraft.client.Minecraft;

import java.util.Arrays;

/** Copia en el cliente del titulo/texto de cada cubo (la manda el servidor al abrir el panel o al guardar). */
public final class AdminClientState {
    public static final int N = RuletaColor.values().length;
    public static String[] titles = new String[N];
    public static String[] texts = new String[N];
    /** Sube cada vez que llega una config nueva, para que las pantallas sepan que deben refrescarse. */
    public static int version = 0;

    static {
        Arrays.fill(titles, "");
        Arrays.fill(texts, "");
    }

    private AdminClientState() {}

    public static void apply(String[] t, String[] x) {
        for (int i = 0; i < N && i < t.length; i++) {
            titles[i] = t[i];
            texts[i] = x[i];
        }
        version++;
    }

    /** Solo para decidir si se muestra el panel; el servidor vuelve a comprobarlo en cada accion. */
    public static boolean isAdmin() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && (mc.player.hasPermissions(2) || mc.isLocalServer());
    }
}
