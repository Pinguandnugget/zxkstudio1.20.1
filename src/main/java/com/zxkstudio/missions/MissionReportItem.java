package com.zxkstudio.missions;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

/** "Informe de mision": se entrega al completar la mision y es la llave para canjear la recompensa en el buzon. */
public class MissionReportItem extends Item {
    public MissionReportItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    public static ItemStack create(int day, UUID owner, String ownerName) {
        ItemStack s = new ItemStack(ModItems.REPORT.get());
        CompoundTag t = s.getOrCreateTag();
        t.putInt("Day", day);
        t.putUUID("Owner", owner);
        t.putString("OwnerName", ownerName);
        return s;
    }

    public static int day(ItemStack s) {
        return s.hasTag() ? s.getTag().getInt("Day") : 0;
    }

    public static UUID owner(ItemStack s) {
        return s.hasTag() && s.getTag().hasUUID("Owner") ? s.getTag().getUUID("Owner") : null;
    }

    @Override
    public boolean isFoil(ItemStack s) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack s, Level level, List<Component> tip, net.minecraft.world.item.TooltipFlag flag) {
        if (s.hasTag() && s.getTag().contains("Day")) {
            tip.add(Component.literal("Dia " + day(s)).withStyle(ChatFormatting.GOLD));
            tip.add(Component.literal("De: " + s.getTag().getString("OwnerName")).withStyle(ChatFormatting.GRAY));
        }
        tip.add(Component.literal("Canjealo en un la Maquina de informes").withStyle(ChatFormatting.DARK_GRAY));
    }
}
