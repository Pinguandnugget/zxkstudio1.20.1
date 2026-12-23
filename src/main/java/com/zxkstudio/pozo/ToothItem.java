package com.zxkstudio.pozo;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Diente blanco: clic derecho para recuperar un deseo (hasta el maximo). */
public class ToothItem extends Item {
    public ToothItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        MinecraftServer server = level.getServer();
        if (server == null) return InteractionResultHolder.fail(stack);
        int have = TeethManager.get(server, player.getUUID());
        if (have >= Pozo.MAX_TEETH) {
            player.displayClientMessage(Component.translatable("pozo.deseos.lleno").withStyle(ChatFormatting.YELLOW), true);
            return InteractionResultHolder.fail(stack);
        }
        TeethManager.set(server, player.getUUID(), have + 1);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.6f);
        player.displayClientMessage(Component.translatable("pozo.deseos.recuperado").withStyle(ChatFormatting.GOLD), true);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.vidas.diente.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
