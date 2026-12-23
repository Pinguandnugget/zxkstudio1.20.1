package com.zxkstudio.pozo;

/** Constantes del Pozo de los Deseos. Todo lo que quieras ajustar esta aqui. */
public final class Pozo {
    /** Deseos (dientes blancos) maximos por jugador, y con los que empieza. */
    public static final int MAX_TEETH = 3;

    /** Vidas con las que vuelve un jugador revivido. */
    public static final int REVIVE_LIVES = 2;

    /** Duracion de la animacion "revivir" del modelo: 16 s. Tiene que coincidir con el bbmodel. */
    public static final int RITUAL_TICKS = 320;

    /** Escala del modelo: 1 = 1 pixel de Blockbench por 1/16 de bloque. 0.5 deja el pozo en 3x3 bloques. */
    public static final float SCALE = 0.5f;

    /** Rayos reales (solo visuales, sin dano ni fuego) ademas de los rayos del modelo. */
    public static final boolean REAL_LIGHTNING = true;

    /** Distancia maxima (al cuadrado) a la que se puede pedir un deseo. */
    public static final double REACH_SQ = 10.0 * 10.0;

    /** Donde cae el orbe respecto al centro del pozo, en pixeles del modelo (hacia el norte). */
    public static final double LANDING_Z_PIXELS = 92.0;

    private Pozo() {}
}
