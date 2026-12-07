package com.zxkstudio.missions;

import com.zxkstudio.vidas.Vidas;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Engancha los eventos de Forge a las misiones. Todo se comprueba solo en el servidor. */
@Mod.EventBusSubscriber(modid = Vidas.MODID)
public final class MissionEvents {
    private MissionEvents() {}

    /** Objeto que habia en la ranura del encantamiento (sin encantar) la ultima vez. */
    private static final Map<UUID, Item> ENCH_PREV = new HashMap<>();

    private static String id(Item i) {
        return BuiltInRegistries.ITEM.getKey(i).toString();
    }

    private static String id(Entity e) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p) {
            MissionManager.progress(p, MissionType.KILL_MOB, null, id(e.getEntity()), 1);
        }
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            ItemStack s = e.getCrafting();
            MissionManager.progress(p, MissionType.CRAFT_ITEM, null, id(s.getItem()), s.getCount());
        }
    }

    @SubscribeEvent
    public static void onUse(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            MissionManager.progress(p, MissionType.CONSUME_ITEM, null, id(e.getItem().getItem()), 1);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer p) {
            String b = BuiltInRegistries.BLOCK.getKey(e.getState().getBlock()).toString();
            MissionManager.progress(p, MissionType.ACTION, MissionAction.BREAK_BLOCK, b, 1);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            String b = BuiltInRegistries.BLOCK.getKey(e.getPlacedBlock().getBlock()).toString();
            MissionManager.progress(p, MissionType.ACTION, MissionAction.PLACE_BLOCK, b, 1);
        }
    }

    @SubscribeEvent
    public static void onFish(ItemFishedEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) MissionManager.progress(p, MissionType.ACTION, MissionAction.FISH, "", 1);
    }

    @SubscribeEvent
    public static void onBreed(BabyEntitySpawnEvent e) {
        if (e.getCausedByPlayer() instanceof ServerPlayer p) {
            MissionManager.progress(p, MissionType.ACTION, MissionAction.BREED, id(e.getParentA()), 1);
        }
    }

    @SubscribeEvent
    public static void onTalk(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        MinecraftServerHolder.talk(p, e.getTarget());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;

        // Encantar: el objeto de la ranura pasa de "sin encantar" a encantado.
        if (p.containerMenu instanceof EnchantmentMenu menu) {
            ItemStack s = menu.getSlot(0).getItem();
            Item prev = ENCH_PREV.get(p.getUUID());
            boolean enchanted = !s.isEmpty() && (s.isEnchanted() || s.is(Items.ENCHANTED_BOOK));
            if (prev != null && enchanted) {
                MissionManager.progress(p, MissionType.ENCHANT_ITEM, null, id(prev), 1);
                ENCH_PREV.remove(p.getUUID());
            } else if (!s.isEmpty() && !enchanted) ENCH_PREV.put(p.getUUID(), s.getItem());
            else if (s.isEmpty()) ENCH_PREV.remove(p.getUUID());
        } else if (!ENCH_PREV.isEmpty()) {
            ENCH_PREV.remove(p.getUUID());
        }

        // Ir a un lugar: se comprueba una vez por segundo.
        if (p.tickCount % 20 == 0) MinecraftServerHolder.reach(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        ENCH_PREV.remove(e.getEntity().getUUID());
    }

    /** Auxiliares que necesitan el servidor / datos. */
    static final class MinecraftServerHolder {
        private MinecraftServerHolder() {}

        static void talk(ServerPlayer p, Entity target) {
            var server = p.getServer();
            if (server == null) return;
            MissionsData data = MissionsData.get(server);
            String tid = id(target);
            String name = target.getName().getString();
            for (var en : data.missions().entrySet()) {
                Mission m = en.getValue();
                if (m.type != MissionType.TALK_NPC || !data.isActive(en.getKey(), m)) continue;
                boolean ok = !m.npc.isEmpty() ? name.equalsIgnoreCase(m.npc) : (m.target.isEmpty() || m.target.equals(tid));
                if (ok) MissionManager.progress(p, MissionType.TALK_NPC, null, tid, 1);
            }
        }

        static void reach(ServerPlayer p) {
            var server = p.getServer();
            if (server == null) return;
            MissionsData data = MissionsData.get(server);
            String dim = p.level().dimension().location().toString();
            for (var en : data.missions().entrySet()) {
                Mission m = en.getValue();
                if (m.type != MissionType.REACH_LOCATION || !data.isActive(en.getKey(), m) || !m.dim.equals(dim)) continue;
                double dx = p.getX() - (m.x + 0.5), dy = p.getY() - m.y, dz = p.getZ() - (m.z + 0.5);
                if (dx * dx + dy * dy + dz * dz <= (double) m.radius * m.radius) {
                    MissionManager.progress(p, MissionType.REACH_LOCATION, null, "", 1);
                }
            }
        }
    }
}
