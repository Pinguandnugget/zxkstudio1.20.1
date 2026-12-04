package com.zxkstudio.ruleta;

import net.minecraftforge.eventbus.api.Event;

/**
 * Se publica en MinecraftForge.EVENT_BUS (solo cliente) cuando termina una tirada, justo antes del
 * Momento Revil. Suscribete aqui para dar el premio / enviar el paquete al servidor.
 */
public class RuletaResultEvent extends Event {
    private final RuletaColor color;

    public RuletaResultEvent(RuletaColor color) {
        this.color = color;
    }

    public RuletaColor getColor() {
        return color;
    }
}
