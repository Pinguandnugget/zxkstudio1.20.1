package com.zxkstudio.pozo;

import com.mojang.authlib.GameProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Cerebro del pozo. En el servidor lleva el ritual de revivir (320 ticks = los 16 s de la animacion "revivir");
 * en el cliente solo guarda cuando empezo la animacion para que el renderer la dibuje.
 */
public class PozoBlockEntity extends BlockEntity {
    // ---- solo cliente ----
    /** Tick de juego en el que empezo la animacion "revivir" (-1 = ninguna). */
    public long animStart = -1;

    // ---- servidor ----
    private boolean active;
    private int tick;
    private UUID target;
    private String targetName = "";
    private String reviverName = "";
    private UUID reviverId;
    private boolean needsResync;
    /** Caidos que ya tienen un ritual en marcha (evita cobrar dos veces por el mismo). */
    private static final Set<UUID> IN_PROGRESS = new HashSet<>();

    public static boolean isReviving(UUID id) {
        return IN_PROGRESS.contains(id);
    }
    private boolean usedGold;
    private boolean prevRaining, prevThundering;
    private boolean weatherSaved;
    private final Set<UUID>[] pushed = newPushSets();

    @SuppressWarnings("unchecked")
    private static Set<UUID>[] newPushSets() {
        return new Set[]{new HashSet<UUID>(), new HashSet<UUID>()};
    }

    // Rayos reales: coinciden con rayo1..11 del modelo (3.6, 4.3, 4.9, 5.4, 5.9, 6.3, 6.7, 7.0, 7.3, 7.6, 8.5 s)
    private static final int[] BOLTS = {72, 86, 98, 108, 118, 126, 134, 140, 146, 152, 170};
    private static final int EXPLOSION = 166;
    private static final int[] WAVE_START = {169, 180};
    private static final int WAVE_TICKS = 20;
    private static final double WAVE_RADIUS = 15.0;
    private static final int REVIVE_TICK = 264;
    private static final int WEATHER_RESTORE = 300;

    public PozoBlockEntity(BlockPos pos, BlockState state) {
        super(PozoRegistry.BLOCK_ENTITY.get(), pos, state);
    }

    public boolean isBusy() {
        return active;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(8.0, 0.0, 8.0).expandTowards(0, 14.0, 0);
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == 1) {
            if (level != null && level.isClientSide) animStart = level.getGameTime();
            return true;
        }
        return super.triggerEvent(id, param);
    }

    // ------------------------------------------------------------------ persistencia

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (active && target != null) {
            tag.putBoolean("active", true);
            tag.putUUID("target", target);
            tag.putString("targetName", targetName);
            tag.putString("reviver", reviverName);
            if (reviverId != null) tag.putUUID("reviverId", reviverId);
            tag.putBoolean("gold", usedGold);
            tag.putBoolean("weatherSaved", weatherSaved);
            tag.putBoolean("prevRain", prevRaining);
            tag.putBoolean("prevThunder", prevThundering);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.getBoolean("active") && tag.hasUUID("target")) {
            active = true;
            tick = 0; // si el mundo se recarga a mitad, el ritual vuelve a empezar (no se cobra otra vez)
            target = tag.getUUID("target");
            targetName = tag.getString("targetName");
            reviverName = tag.getString("reviver");
            reviverId = tag.hasUUID("reviverId") ? tag.getUUID("reviverId") : null;
            needsResync = true;
            IN_PROGRESS.add(target);
            usedGold = tag.getBoolean("gold");
            weatherSaved = tag.getBoolean("weatherSaved");
            prevRaining = tag.getBoolean("prevRain");
            prevThundering = tag.getBoolean("prevThunder");
        }
    }

    // ------------------------------------------------------------------ ritual

    /** El coste ya esta cobrado. Empieza el ritual. */
    public void begin(ServerPlayer reviver, UUID targetId, String name, boolean gold) {
        if (!(level instanceof ServerLevel sl) || active) return;
        active = true;
        tick = 0;
        target = targetId;
        targetName = name;
        reviverName = reviver.getGameProfile().getName();
        reviverId = reviver.getUUID();
        IN_PROGRESS.add(targetId);
        usedGold = gold;
        weatherSaved = false;
        pushed[0].clear();
        pushed[1].clear();
        setChanged();

        // la animacion del modelo arranca ahora mismo en todos los clientes cercanos
        sl.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0);

        prevRaining = sl.getLevelData().isRaining();
        prevThundering = sl.getLevelData().isThundering();
        weatherSaved = true;
        sl.setWeatherParameters(0, 400, true, true);

        sound(sl, SoundEvents.BEACON_ACTIVATE, 2.0f, 0.6f);
        reviver.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
        reviver.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal("El pozo escucha tu deseo").withStyle(ChatFormatting.GRAY)));
        reviver.connection.send(new ClientboundSetTitleTextPacket(
                Component.literal("REVIVIR A " + name.toUpperCase()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
    }

    public void serverTick() {
        if (!active || !(level instanceof ServerLevel sl)) return;
        if (needsResync) { // el mundo se recargo a mitad del ritual: vuelve a lanzar la animacion en los clientes
            needsResync = false;
            sl.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0);
        }
        int t = tick++;
        Vec3 c = Vec3.atBottomCenterOf(worldPosition);

        // aura continua del pozo mientras dura el ritual
        if (t % 4 == 0) {
            double a = t * 0.35;
            for (int i = 0; i < 3; i++) {
                double ang = a + i * Math.PI * 2 / 3;
                double r = 2.2;
                sl.sendParticles(ParticleTypes.END_ROD, c.x + Math.cos(ang) * r, c.y + 0.3 + (t % 40) * 0.05, c.z + Math.sin(ang) * r,
                        1, 0, 0.05, 0, 0.0);
            }
        }
        if (t > 20 && t < EXPLOSION && t % 3 == 0) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y + 3.5, c.z, 6, 1.6, 1.2, 1.6, 0.05);
        }

        if (Pozo.REAL_LIGHTNING) {
            for (int i = 0; i < BOLTS.length; i++) {
                if (t == BOLTS[i]) strike(sl, c, i);
            }
        }

        if (t == EXPLOSION) explode(sl, c);
        for (int w = 0; w < WAVE_START.length; w++) {
            if (t >= WAVE_START[w] && t < WAVE_START[w] + WAVE_TICKS) wave(sl, c, w, t - WAVE_START[w]);
        }

        if (t == 210) sound(sl, SoundEvents.PLAYER_LEVELUP, 3.0f, 0.5f);
        Vec3 land = landing(sl);
        if (t >= 200 && t < REVIVE_TICK && t % 2 == 0) {
            double k = (t - 200) / 64.0;
            sl.sendParticles(ParticleTypes.END_ROD, land.x, land.y + 8 * (1 - k), land.z, 3, 0.15, 0.4, 0.15, 0.01);
        }
        if (t == 252) sl.playSound(null, BlockPos.containing(land), SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 2.5f, 1.2f);
        if (t == REVIVE_TICK) revive(sl, land);
        if (t == WEATHER_RESTORE) restoreWeather(sl);
        if (t >= Pozo.RITUAL_TICKS) {
            finish();
        }
    }

    private void strike(ServerLevel sl, Vec3 c, int index) {
        double ang = sl.random.nextDouble() * Math.PI * 2;
        double r = index == BOLTS.length - 1 ? 0.0 : 3.0 + sl.random.nextDouble() * 4.0;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
        if (bolt == null) return;
        bolt.moveTo(c.x + Math.cos(ang) * r, c.y, c.z + Math.sin(ang) * r);
        bolt.setVisualOnly(true);
        sl.addFreshEntity(bolt);
    }

    private void explode(ServerLevel sl, Vec3 c) {
        sl.sendParticles(ParticleTypes.FLASH, c.x, c.y + 2, c.z, 1, 0, 0, 0, 0);
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, c.x, c.y + 2, c.z, 160, 1.2, 1.5, 1.2, 0.6);
        sl.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 2, c.z, 80, 0.3, 0.3, 0.3, 0.5);
        sound(sl, SoundEvents.GENERIC_EXPLODE, 4.0f, 0.7f);
        sound(sl, SoundEvents.TOTEM_USE, 3.0f, 0.6f);
    }

    /** Onda expansiva: dibuja el anillo y empuja una vez a cada jugador cuando el anillo lo alcanza. */
    private void wave(ServerLevel sl, Vec3 c, int w, int age) {
        double radius = WAVE_RADIUS * (age + 1) / WAVE_TICKS;
        ParticleOptions p = w == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
        int n = 36;
        for (int i = 0; i < n; i++) {
            double ang = i * Math.PI * 2 / n;
            sl.sendParticles(p, c.x + Math.cos(ang) * radius, c.y + 0.4, c.z + Math.sin(ang) * radius, 1, 0, 0.1, 0, 0.02);
        }
        for (ServerPlayer pl : sl.players()) {
            if (pl.isSpectator() || pushed[w].contains(pl.getUUID())) continue;
            double dx = pl.getX() - c.x, dz = pl.getZ() - c.z;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > WAVE_RADIUS + 1 || Math.abs(pl.getY() - c.y) > 12) continue;
            if (d > radius + 1.0) continue;
            pushed[w].add(pl.getUUID());
            if (d < 0.01) { dx = 1; dz = 0; d = 1; }
            pl.setDeltaMovement(dx / d * 1.25, 0.55, dz / d * 1.25);
            pl.hurtMarked = true;
            pl.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, false, false));
        }
    }

    /** Donde cae el orbe: unos 3 bloques al norte del pozo, sobre el suelo. */
    private Vec3 landing(ServerLevel sl) {
        double x = worldPosition.getX() + 0.5;
        double z = worldPosition.getZ() + 0.5 - Pozo.LANDING_Z_PIXELS * Pozo.SCALE / 16.0;
        BlockPos lp = BlockPos.containing(x, worldPosition.getY(), z);
        double y = worldPosition.getY();
        if (sl.hasChunkAt(lp)) {
            int h = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, lp).getY();
            if (Math.abs(h - worldPosition.getY()) <= 3) y = h;
        }
        return new Vec3(x, y, z);
    }

    private void revive(ServerLevel sl, Vec3 land) {
        MinecraftServer server = sl.getServer();
        if (target == null) return;
        sl.sendParticles(ParticleTypes.FLASH, land.x, land.y + 1, land.z, 1, 0, 0, 0, 0);
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, land.x, land.y + 1, land.z, 120, 0.6, 1.0, 0.6, 0.5);
        sl.sendParticles(ParticleTypes.END_ROD, land.x, land.y, land.z, 60, 0.4, 0.1, 0.4, 0.25);
        sl.playSound(null, BlockPos.containing(land), SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 3.0f, 1.0f);

        GameProfile profile = new GameProfile(target, targetName);
        ReviveData.get(server).put(target, new ReviveData.Arrival(sl.dimension().location().toString(),
                land.x, land.y, land.z, reviverName));
        com.zxkstudio.vidas.LivesManager.set(server, profile, Pozo.REVIVE_LIVES);

        ServerPlayer online = server.getPlayerList().getPlayer(target);
        if (online != null) PozoEvents.arrive(online); // si justo estaba conectado, aparece ya

        String how = usedGold ? "utilizando un Diente de Oro" : "gastando un deseo";
        server.getPlayerList().broadcastSystemMessage(Component.literal("✦ ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(targetName).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" ha revivido por ").withStyle(ChatFormatting.GOLD))
                .append(Component.literal(reviverName).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" " + how + ".").withStyle(ChatFormatting.GOLD)), false);
    }

    private void finish() {
        if (target != null) IN_PROGRESS.remove(target);
        active = false;
        target = null;
        setChanged();
    }

    private void restoreWeather(ServerLevel sl) {
        if (!weatherSaved) return;
        weatherSaved = false;
        if (prevRaining) sl.setWeatherParameters(0, 6000, true, prevThundering);
        else sl.setWeatherParameters(6000, 0, false, false);
    }

    /** El pozo se rompio antes de revivir: se devuelve lo que se pago. */
    private void refund(ServerLevel sl) {
        MinecraftServer server = sl.getServer();
        if (usedGold) {
            net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(sl,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                    new net.minecraft.world.item.ItemStack(PozoRegistry.DIENTE_ORO.get()));
            sl.addFreshEntity(drop);
        } else if (reviverId != null) {
            TeethManager.set(server, reviverId, TeethManager.get(server, reviverId) + 1);
        }
    }

    private void sound(ServerLevel sl, SoundEvent e, float vol, float pitch) {
        sl.playSound(null, worldPosition, e, SoundSource.BLOCKS, vol, pitch);
    }

    @Override
    public void setRemoved() {
        if (active && level instanceof ServerLevel sl) {
            boolean wellGone = !(sl.getBlockState(worldPosition).getBlock() instanceof PozoBlock);
            if (wellGone) { // rompieron el pozo a mitad del ritual
                restoreWeather(sl);
                if (tick < REVIVE_TICK) refund(sl);
                finish();
            }
        }
        super.setRemoved();
    }
}
