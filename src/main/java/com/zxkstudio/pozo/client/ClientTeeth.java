package com.zxkstudio.pozo.client;

import com.zxkstudio.pozo.Pozo;
import com.zxkstudio.pozo.net.SyncTeethPacket;
import net.minecraft.Util;
import net.minecraft.util.Mth;

/** Deseos en el cliente + estado de animacion de cada diente del HUD. */
public final class ClientTeeth {
    public static final int NONE = 0;
    public static final int LOSE = 1;
    public static final int GAIN = 2;

    /** -1 = todavia no sincronizado (no se dibuja nada). */
    public static int teeth = -1;
    public static final int[] type = new int[Pozo.MAX_TEETH];
    public static final long[] start = new long[Pozo.MAX_TEETH];
    public static final int[] sound = new int[Pozo.MAX_TEETH];

    private ClientTeeth() {}

    public static void apply(int newTeeth, int action, int other) {
        long now = Util.getMillis();
        newTeeth = Mth.clamp(newTeeth, 0, Pozo.MAX_TEETH);
        other = Mth.clamp(other, 0, Pozo.MAX_TEETH);
        if (action == SyncTeethPacket.SYNC) {
            for (int i = 0; i < Pozo.MAX_TEETH; i++) type[i] = NONE;
        } else if (action == SyncTeethPacket.LOSE) {
            for (int i = other - 1; i >= newTeeth; i--) {
                type[i] = LOSE;
                start[i] = now + (long) (other - 1 - i) * 250L;
                sound[i] = 0;
            }
        } else if (action == SyncTeethPacket.GAIN) {
            for (int i = other; i < newTeeth; i++) {
                type[i] = GAIN;
                start[i] = now + (long) (i - other) * 160L;
                sound[i] = 0;
            }
        }
        teeth = newTeeth;
    }

    public static void reset() {
        teeth = -1;
        for (int i = 0; i < Pozo.MAX_TEETH; i++) {
            type[i] = NONE;
            sound[i] = 0;
        }
    }
}
