package com.zxkstudio.vidas.mina;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Posicion, temporizador y probabilidades de la mina, guardados en el mundo. */
public class MinaData extends SavedData {
    private static final String NAME = "zxk_mina_data";

    /**
     * porcentaje: parte de los bloques que ocupa cuando le toca salir.
     * aparicion: probabilidad (0-100) de que salga en un reabastecimiento.
     */
    public record Mineral(double porcentaje, double aparicion) {}

    /** Esquina mas baja de la mina (null = todavia no se creo). */
    @Nullable BlockPos esquina;
    String dimension = "minecraft:overworld";
    @Nullable BlockPos salida;
    @Nullable BlockPos contador;
    @Nullable UUID contadorId;
    int intervaloTicks = 20 * 60 * 20;
    int restanteTicks = intervaloTicks;
    double malaSuerte = 10;
    final Map<String, Mineral> minerales = new LinkedHashMap<>();

    public static MinaData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(MinaData::load, MinaData::nueva, NAME);
    }

    private static MinaData nueva() {
        MinaData d = new MinaData();
        d.minerales.put("minecraft:coal_ore", new Mineral(8, 90));
        d.minerales.put("minecraft:copper_ore", new Mineral(7, 85));
        d.minerales.put("minecraft:iron_ore", new Mineral(6, 100));
        d.minerales.put("minecraft:gold_ore", new Mineral(3.5, 90));
        d.minerales.put("minecraft:redstone_ore", new Mineral(3, 70));
        d.minerales.put("minecraft:lapis_ore", new Mineral(2.5, 65));
        d.minerales.put("minecraft:diamond_ore", new Mineral(1.2, 55));
        d.minerales.put("minecraft:emerald_ore", new Mineral(1.2, 50));
        d.minerales.put("minecraft:ancient_debris", new Mineral(0.3, 25));
        return d;
    }

    private static MinaData load(CompoundTag tag) {
        MinaData d = new MinaData();
        if (tag.contains("esquina")) d.esquina = NbtUtils.readBlockPos(tag.getCompound("esquina"));
        if (tag.contains("salida")) d.salida = NbtUtils.readBlockPos(tag.getCompound("salida"));
        if (tag.contains("contador")) d.contador = NbtUtils.readBlockPos(tag.getCompound("contador"));
        if (tag.hasUUID("contadorId")) d.contadorId = tag.getUUID("contadorId");
        d.dimension = tag.getString("dimension");
        d.intervaloTicks = tag.getInt("intervalo");
        d.restanteTicks = tag.getInt("restante");
        d.malaSuerte = tag.getDouble("malaSuerte");
        ListTag list = tag.getList("minerales", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            d.minerales.put(e.getString("bloque"), new Mineral(e.getDouble("porcentaje"), e.getDouble("aparicion")));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (esquina != null) tag.put("esquina", NbtUtils.writeBlockPos(esquina));
        if (salida != null) tag.put("salida", NbtUtils.writeBlockPos(salida));
        if (contador != null) tag.put("contador", NbtUtils.writeBlockPos(contador));
        if (contadorId != null) tag.putUUID("contadorId", contadorId);
        tag.putString("dimension", dimension);
        tag.putInt("intervalo", intervaloTicks);
        tag.putInt("restante", restanteTicks);
        tag.putDouble("malaSuerte", malaSuerte);
        ListTag list = new ListTag();
        minerales.forEach((bloque, m) -> {
            CompoundTag e = new CompoundTag();
            e.putString("bloque", bloque);
            e.putDouble("porcentaje", m.porcentaje());
            e.putDouble("aparicion", m.aparicion());
            list.add(e);
        });
        tag.put("minerales", list);
        return tag;
    }
}
