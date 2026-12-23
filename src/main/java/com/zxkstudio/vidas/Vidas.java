package com.zxkstudio.vidas;

import com.zxkstudio.vidas.net.Network;
import net.minecraftforge.fml.common.Mod;

@Mod(Vidas.MODID)
public class Vidas {
    public static final String MODID = "vidas";

    /** Vidas maximas (y vidas con las que empieza cada jugador). */
    public static final int MAX_LIVES = 4;

    /** Ticks entre quedarse sin vidas y el baneo (60 ticks = 3 segundos). */
    public static final int BAN_DELAY_TICKS = 60;

    /** Origen que se guarda en banned-players.json para poder reconocer nuestros baneos. */
    public static final String BAN_SOURCE = "Vidas";

    public Vidas() {
        Network.register();
        com.zxkstudio.missions.ModItems.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.zxkstudio.fogata.FogataRegistry.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        com.zxkstudio.pozo.PozoRegistry.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
    }
}
