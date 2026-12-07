package com.zxkstudio.missions;

import com.zxkstudio.vidas.Vidas;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Vidas.MODID);
    public static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, Vidas.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Vidas.MODID);

    public static final RegistryObject<Item> REPORT = ITEMS.register("informe_mision", MissionReportItem::new);
    public static final RegistryObject<MissionBoxBlock> BOX = BLOCKS.register("buzon_misiones", MissionBoxBlock::new);
    public static final RegistryObject<Item> BOX_ITEM = ITEMS.register("buzon_misiones",
            () -> new BlockItem(BOX.get(), new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("misiones", () -> CreativeModeTab.builder()
            .title(Component.literal("Misiones"))
            .icon(() -> new ItemStack(REPORT.get()))
            .displayItems((p, out) -> {
                out.accept(BOX_ITEM.get());
                out.accept(REPORT.get());
            })
            .build());

    private ModItems() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
    }
}
