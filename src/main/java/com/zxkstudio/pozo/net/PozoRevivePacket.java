package com.zxkstudio.pozo.net;

import com.mojang.authlib.GameProfile;
import com.zxkstudio.pozo.Pozo;
import com.zxkstudio.pozo.PozoBlockEntity;
import com.zxkstudio.pozo.PozoDead;
import com.zxkstudio.pozo.PozoRegistry;
import com.zxkstudio.pozo.TeethManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Cliente -> servidor: "revivir a este caido". El servidor vuelve a validar TODO (distancia, baneo, coste). */
public record PozoRevivePacket(BlockPos pos, UUID target) {
    public static void encode(PozoRevivePacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUUID(msg.target);
    }

    public static PozoRevivePacket decode(FriendlyByteBuf buf) {
        return new PozoRevivePacket(buf.readBlockPos(), buf.readUUID());
    }

    public static void handle(PozoRevivePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        ServerPlayer player = c.getSender();
        c.enqueueWork(() -> {
            if (player != null) run(player, msg);
        });
        c.setPacketHandled(true);
    }

    private static void run(ServerPlayer player, PozoRevivePacket msg) {
        var level = player.serverLevel();
        BlockPos pos = msg.pos();
        if (!level.isLoaded(pos)) return;
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > Pozo.REACH_SQ) {
            fail(player, "pozo.lejos");
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof PozoBlockEntity be)) return;
        if (be.isBusy()) {
            fail(player, "pozo.ocupado");
            return;
        }
        var server = player.getServer();
        GameProfile target = PozoDead.find(server, msg.target());
        if (target == null || PozoBlockEntity.isReviving(msg.target())) {
            fail(player, "pozo.no_caido");
            return;
        }

        // coste: un diente de oro si lo llevas (no gasta deseo); si no, un deseo
        int goldSlot = -1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(PozoRegistry.DIENTE_ORO.get())) {
                goldSlot = i;
                break;
            }
        }
        boolean gold = goldSlot >= 0;
        if (!gold && TeethManager.get(server, player.getUUID()) <= 0) {
            fail(player, "pozo.sin_deseos");
            return;
        }
        if (gold) {
            player.getInventory().getItem(goldSlot).shrink(1);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        } else {
            TeethManager.set(server, player.getUUID(), TeethManager.get(server, player.getUUID()) - 1);
        }
        be.begin(player, target.getId(), target.getName(), gold);
    }

    private static void fail(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
    }
}
