package com.zxkstudio.ruleta;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Titulo y texto de cada cubo (lo que se manda al chat al terminar la animacion). Se guarda en el mundo. */
public class RuletaConfig extends SavedData {
    private static final String NAME = "zxkstudio_ruleta";
    public static final int MAX_TITLE = 64, MAX_TEXT = 300;

    private final String[] titles = new String[RuletaColor.values().length];
    private final String[] texts = new String[RuletaColor.values().length];

    public RuletaConfig() {
        java.util.Arrays.fill(titles, "");
        java.util.Arrays.fill(texts, "");
    }

    public static RuletaConfig get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(RuletaConfig::load, RuletaConfig::new, NAME);
    }

    public String title(int color) { return titles[color]; }

    public String text(int color) { return texts[color]; }

    public String[] titles() { return titles.clone(); }

    public String[] texts() { return texts.clone(); }

    public void set(int color, String title, String text) {
        titles[color] = clean(title, MAX_TITLE);
        texts[color] = clean(text, MAX_TEXT);
        setDirty();
    }

    /** Sin codigos de formato ni caracteres de control, recortado al maximo. */
    public static String clean(String s, int max) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch == '§' || ch < 32) continue;
            sb.append(ch);
        }
        String r = sb.toString().strip();
        return r.length() > max ? r.substring(0, max) : r;
    }

    public static RuletaConfig load(CompoundTag tag) {
        RuletaConfig cfg = new RuletaConfig();
        ListTag list = tag.getList("cubos", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            int c = e.getInt("color");
            if (c < 0 || c >= cfg.titles.length) continue;
            cfg.titles[c] = clean(e.getString("title"), MAX_TITLE);
            cfg.texts[c] = clean(e.getString("text"), MAX_TEXT);
        }
        return cfg;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (int i = 0; i < titles.length; i++) {
            CompoundTag e = new CompoundTag();
            e.putInt("color", i);
            e.putString("title", titles[i]);
            e.putString("text", texts[i]);
            list.add(e);
        }
        tag.put("cubos", list);
        return tag;
    }
}
