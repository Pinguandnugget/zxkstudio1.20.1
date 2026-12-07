package com.zxkstudio.missions.client;

import com.zxkstudio.missions.MissionType;
import com.zxkstudio.ruleta.client.AdminUi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Selector con buscador y cuadricula de iconos: items, bloques o mobs (con su huevo de spawn). */
public class PickerScreen extends Screen {
    private record Entry(String id, String name, ItemStack icon) {}

    private static final int CELL = 20;

    private final Screen parent;
    private final MissionType.Pick kind;
    private final boolean allowAny;
    private final Consumer<String> onPick;
    private final List<Entry> all = new ArrayList<>();
    private List<Entry> shown = new ArrayList<>();
    private EditBox search;
    private int px, py, pw, ph, gx, gy, gw, gh, cols, rows, scroll;

    public PickerScreen(Screen parent, MissionType.Pick kind, boolean allowAny, Consumer<String> onPick) {
        super(Component.literal("Elegir"));
        this.parent = parent;
        this.kind = kind;
        this.allowAny = allowAny;
        this.onPick = onPick;
        build();
    }

    private void build() {
        switch (kind) {
            case ITEM -> {
                for (Item it : BuiltInRegistries.ITEM) {
                    if (it == Items.AIR) continue;
                    ItemStack s = new ItemStack(it);
                    all.add(new Entry(BuiltInRegistries.ITEM.getKey(it).toString(), s.getHoverName().getString(), s));
                }
            }
            case BLOCK -> {
                for (var b : BuiltInRegistries.BLOCK) {
                    Item it = b.asItem();
                    if (it == Items.AIR) continue;
                    all.add(new Entry(BuiltInRegistries.BLOCK.getKey(b).toString(), b.getName().getString(), new ItemStack(it)));
                }
            }
            default -> {
                for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
                    if (t == EntityType.PLAYER) continue;
                    SpawnEggItem egg = SpawnEggItem.byId(t);
                    ItemStack icon = egg != null ? new ItemStack(egg) : new ItemStack(Items.NAME_TAG);
                    all.add(new Entry(BuiltInRegistries.ENTITY_TYPE.getKey(t).toString(), t.getDescription().getString(), icon));
                }
            }
        }
        all.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        shown = all;
    }

    @Override
    protected void init() {
        pw = Math.min(width - 24, 380);
        ph = Math.min(height - 24, 250);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        gx = px + 12;
        gy = py + 78;
        gw = pw - 24;
        gh = ph - 78 - 34;
        cols = Math.max(1, gw / CELL);
        rows = Math.max(1, gh / CELL);
        String prev = search == null ? "" : search.getValue();
        search = new EditBox(font, px + 14, py + 54, pw - 28 - (allowAny ? 92 : 0), 16, Component.literal("Buscar"));
        search.setMaxLength(60);
        search.setValue(prev);
        search.setResponder(s -> filter());
        addRenderableWidget(search);
        setInitialFocus(search);
        if (allowAny) {
            addRenderableWidget(new AdminUi.FlatButton(px + pw - 12 - 86, py + 52, 86, 18, Component.literal("Cualquiera"), b -> pick(""), false));
        }
        addRenderableWidget(new AdminUi.FlatButton(px + pw - 82, py + ph - 26, 70, 18, Component.literal("Volver"), b -> onClose(), false));
        filter();
    }

    private void filter() {
        String q = search.getValue().toLowerCase(Locale.ROOT).trim();
        if (q.isEmpty()) shown = all;
        else {
            List<Entry> r = new ArrayList<>();
            for (Entry e : all) if (e.name().toLowerCase(Locale.ROOT).contains(q) || e.id().contains(q)) r.add(e);
            shown = r;
        }
        scroll = 0;
    }

    private void pick(String id) {
        onPick.accept(id);
        minecraft.setScreen(parent);
    }

    private int maxScroll() {
        return Math.max(0, (shown.size() + cols - 1) / cols - rows);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = AdminUi.time() + pt;
        AdminUi.backdrop(g, width, height, t);
        AdminUi.panel(g, px, py, pw, ph);
        String title = kind == MissionType.Pick.ITEM ? "ELEGIR ITEM" : kind == MissionType.Pick.BLOCK ? "ELEGIR BLOQUE" : "ELEGIR MOB";
        AdminUi.header(g, font, px + 4, py + 4, pw - 8, 40, title, shown.size() + " resultados", px + 14, t);
        AdminUi.inset(g, gx - 2, gy - 2, gw + 4, rows * CELL + 4, AdminUi.SLOT);
        Entry hov = null;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int i = (r + scroll) * cols + c;
                if (i >= shown.size()) break;
                int x = gx + c * CELL, y = gy + r * CELL;
                boolean h = mx >= x && mx < x + CELL && my >= y && my < y + CELL;
                if (h) {
                    g.fill(x, y, x + CELL, y + CELL, 0x80FFFFFF);
                    hov = shown.get(i);
                }
                g.renderItem(shown.get(i).icon(), x + 2, y + 2);
            }
        }
        int tot = (shown.size() + cols - 1) / cols;
        if (tot > rows) {                                                  // barra de desplazamiento
            int bh = rows * CELL, th = Math.max(10, bh * rows / tot), ty = gy + (bh - th) * scroll / Math.max(1, maxScroll());
            g.fill(gx + gw + 1, gy, gx + gw + 3, gy + bh, AdminUi.SLOT_DARK);
            g.fill(gx + gw + 1, ty, gx + gw + 3, ty + th, AdminUi.WHITE);
        }
        super.render(g, mx, my, pt);
        if (hov != null) {
            g.renderComponentTooltip(font, List.of(Component.literal(hov.name()), Component.literal(hov.id()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY)), mx, my);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double d) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(d)));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button == 0 && mx >= gx && mx < gx + cols * CELL && my >= gy && my < gy + rows * CELL) {
            int i = ((int) (my - gy) / CELL + scroll) * cols + (int) (mx - gx) / CELL;
            if (i >= 0 && i < shown.size()) {
                pick(shown.get(i).id());
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
