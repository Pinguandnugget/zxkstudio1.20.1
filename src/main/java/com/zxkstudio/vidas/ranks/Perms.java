package com.zxkstudio.vidas.ranks;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

/**
 * Que puede hacer cada rango SIN ser OP.
 *
 * - ADMIN: es OP real (ops.json), no pasa por aqui.
 * - MOD: set de comandos de moderacion (abajo).
 * - ROL: solo /tp a si mismo.
 * - MIEMBRO: nada especial.
 *
 * Cambiar permisos = editar check().
 */
public final class Perms {
    public enum Verdict { PASS, ELEVATE, DENY }

    /** PASS = no tocar (decide vanilla), ELEVATE = ejecutar con permisos de OP, DENY = bloquear con mensaje. */
    public record Result(Verdict verdict, String message) {
        static final Result PASS = new Result(Verdict.PASS, null);
        static final Result ELEVATE = new Result(Verdict.ELEVATE, null);

        static Result deny(String message) {
            return new Result(Verdict.DENY, message);
        }
    }

    private Perms() {}

    public static Result check(MinecraftServer server, Rank rank, String[] t) {
        String root = t[0].toLowerCase(Locale.ROOT);
        if (root.startsWith("minecraft:")) root = root.substring("minecraft:".length());

        if (rank == Rank.ROL) {
            // Solo /tp a si mismo: /tp <destino>  o  /tp <x> <y> <z>
            if (isTp(root)) {
                if (t.length == 2 || t.length == 4) return Result.ELEVATE;
                return Result.deny("Solo puedes teletransportarte a ti mismo (/tp <jugador> o /tp x y z).");
            }
            return Result.PASS;
        }

        if (rank == Rank.MOD) {
            if (isTp(root)) {
                // a si mismo: /tp <destino> | /tp x y z
                if (t.length == 2 || t.length == 4) return Result.ELEVATE;
                // traer a un jugador: /tp <jugador> <jugador> (solo nombres, nada de selectores)
                if (t.length == 3 && isPlainName(t[1]) && isPlainName(t[2])) {
                    if (rankOf(server, t[1]) == Rank.ADMIN) return Result.deny("No puedes mover a un admin.");
                    return Result.ELEVATE;
                }
                return Result.deny("Los mods pueden usar /tp <jugador>, /tp x y z o /tp <jugador> <jugador>.");
            }
            if (root.equals("gamemode")) {
                if (t.length == 2 && (t[1].equalsIgnoreCase("spectator") || t[1].equalsIgnoreCase("survival"))) {
                    return Result.ELEVATE;
                }
                return Result.deny("Los mods solo pueden usar /gamemode spectator o survival en si mismos.");
            }
            if (root.equals("kick")) {
                if (t.length < 2 || !isPlainName(t[1])) return Result.deny("Usa el nombre exacto: /kick <jugador> [motivo].");
                Rank target = rankOf(server, t[1]);
                if (target == Rank.ADMIN || target == Rank.MOD) return Result.deny("No puedes expulsar a otro staff.");
                return Result.ELEVATE;
            }
            if (root.equals("say")) {
                return Result.ELEVATE;
            }
            if (root.equals("vidas") && t.length >= 2) {
                String sub = t[1].toLowerCase(Locale.ROOT);
                if (sub.equals("estado") || sub.equals("dar")) return Result.ELEVATE;
                if (sub.equals("quitar")) return Result.deny("Los mods no pueden quitar vidas.");
            }
            return Result.PASS;
        }

        return Result.PASS;
    }

    private static boolean isTp(String root) {
        return root.equals("tp") || root.equals("teleport");
    }

    private static boolean isPlainName(String s) {
        return s.matches("[A-Za-z0-9_]{1,16}");
    }

    private static Rank rankOf(MinecraftServer server, String playerName) {
        ServerPlayer p = server.getPlayerList().getPlayerByName(playerName);
        return p == null ? Rank.MIEMBRO : RankManager.get(server, p.getUUID());
    }
}
