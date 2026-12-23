package com.zxkstudio.pozo;

import com.zxkstudio.vidas.Vidas;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class PozoRegistry {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Vidas.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Vidas.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Vidas.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Vidas.MODID);

    public static final RegistryObject<PozoBlock> POZO = BLOCKS.register("pozo_deseos", PozoBlock::new);
    public static final RegistryObject<PozoPartBlock> PARTE = BLOCKS.register("pozo_parte", PozoPartBlock::new);

    public static final RegistryObject<Item> POZO_ITEM = ITEMS.register("pozo_deseos",
            () -> new BlockItem(POZO.get(), new Item.Properties()));
    public static final RegistryObject<Item> DIENTE = ITEMS.register("diente", ToothItem::new);
    public static final RegistryObject<Item> DIENTE_ORO = ITEMS.register("diente_de_oro", GoldToothItem::new);

    public static final RegistryObject<BlockEntityType<PozoBlockEntity>> BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "pozo_deseos", () -> BlockEntityType.Builder.of(PozoBlockEntity::new, POZO.get()).build(null));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("pozo", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.vidas.pozo"))
            .icon(() -> DIENTE_ORO.get().getDefaultInstance())
            .displayItems((params, out) -> {
                out.accept(POZO_ITEM.get());
                out.accept(DIENTE.get());
                out.accept(DIENTE_ORO.get());
            })
            .build());

    private PozoRegistry() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        TABS.register(bus);
    }
}
