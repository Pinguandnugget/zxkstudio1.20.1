package com.zxkstudio.missions;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

/** Maquina de informes: guarda si esta procesando (para la animacion) y las recompensas pendientes de entregar. */
public class MissionMachineBlockEntity extends BlockEntity {
    /** Duracion de la animacion "procesando" (4 s). */
    public static final int PROCESS_TICKS = 80;
    /** A los 3,4 s la pantalla muestra "OK": ahi se entrega la recompensa. */
    public static final int DELIVER_TICKS = 68;

    /** Tick de juego en que empezo a procesar (-1 = en reposo). */
    public long startTick = -1;
    public UUID player;
    public ListTag rewards = new ListTag();

    public MissionMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModItems.MACHINE_BE.get(), pos, state);
    }

    public boolean busy(long now) {
        return startTick >= 0 && now - startTick < PROCESS_TICKS + 20;
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putLong("Start", startTick);
        if (player != null) t.putUUID("Player", player);
        t.put("Rewards", rewards);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        startTick = t.contains("Start") ? t.getLong("Start") : -1;
        player = t.hasUUID("Player") ? t.getUUID("Player") : null;
        rewards = t.getList("Rewards", Tag.TAG_COMPOUND);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag t = new CompoundTag();
        t.putLong("Start", startTick);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1.0, 0.0, 1.0).expandTowards(0, 1.6, 0);
    }
}
