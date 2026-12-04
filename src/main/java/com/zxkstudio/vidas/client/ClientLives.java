package com.zxkstudio.vidas.client;

import com.zxkstudio.vidas.Vidas;
import com.zxkstudio.vidas.net.SyncLivesPacket;
import net.minecraft.Util;
import net.minecraft.util.Mth;

/** Estado de vidas en el cliente + estado de animacion de cada corazon. */
public final class ClientLives {
    public static final int NONE = 0;
    public static final int BREAK = 1;
    public static final int GAIN = 2;

    /** -1 = todavia no sincronizado (no se dibuja nada). */
    public static int lives = -1;

    public static final int[] type = new int[Vidas.MAX_LIVES];
    public static final long[] start = new long[Vidas.MAX_LIVES];
    public static final int[] sound = new int[Vidas.MAX_LIVES];

    private ClientLives() {}

    public static void apply(int newLives, int action, int other) {
        long now = Util.getMillis();
        newLives = Mth.clamp(newLives, 0, Vidas.MAX_LIVES);
        other = Mth.clamp(other, 0, Vidas.MAX_LIVES);

        if (action == SyncLivesPacket.SYNC) {
            for (int i = 0; i < Vidas.MAX_LIVES; i++) type[i] = NONE;
        } else if (action == SyncLivesPacket.LOSE) {
            // el corazon de mas a la derecha se rompe primero
            for (int i = other - 1; i >= newLives; i--) {
                type[i] = BREAK;
                start[i] = now + (long) (other - 1 - i) * 220L;
                sound[i] = 0;
            }
        } else if (action == SyncLivesPacket.GAIN) {
            for (int i = other; i < newLives; i++) {
                type[i] = GAIN;
                start[i] = now + (long) (i - other) * 140L;
                sound[i] = 0;
            }
        }
        lives = newLives;
    }

    public static void reset() {
        lives = -1;
        for (int i = 0; i < Vidas.MAX_LIVES; i++) {
            type[i] = NONE;
            sound[i] = 0;
        }
    }
}
