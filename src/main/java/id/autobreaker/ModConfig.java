package id.autobreaker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Pengaturan tersimpan. Status ON/OFF sengaja tidak disimpan (selalu mulai OFF). */
public class ModConfig {
    public enum Filter { WHITELIST, BLACKLIST }
    public enum Aim { CROSSHAIR, AREA }

    public Filter filter = Filter.WHITELIST;
    public Aim aim = Aim.CROSSHAIR;
    public double range = 4.0;
    public int intervalTicks = 4;
    public boolean hud = true;
    public Set<String> whitelist = new LinkedHashSet<>(List.of(
            "minecraft:short_grass", "minecraft:tall_grass", "minecraft:fern",
            "minecraft:large_fern", "minecraft:dead_bush", "minecraft:short_dry_grass",
            "minecraft:tall_dry_grass", "minecraft:bush", "minecraft:dandelion",
            "minecraft:poppy", "minecraft:seagrass", "minecraft:tall_seagrass"));
    public Set<String> blacklist = new LinkedHashSet<>(List.of(
            "minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel",
            "minecraft:spawner", "minecraft:bedrock"));

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Blacklist selalu menang, pada kedua mode. */
    public boolean allows(String id) {
        if (blacklist.contains(id)) return false;
        return filter == Filter.BLACKLIST || whitelist.contains(id);
    }

    /** Daftar yang sesuai mode aktif. */
    public Set<String> activeList() {
        return filter == Filter.WHITELIST ? whitelist : blacklist;
    }

    public void toggle(String id) {
        if (!activeList().remove(id)) activeList().add(id);
    }

    void sanitize() {
        ModConfig d = new ModConfig();
        if (filter == null) filter = d.filter;
        if (aim == null) aim = d.aim;
        if (whitelist == null) whitelist = d.whitelist;
        if (blacklist == null) blacklist = d.blacklist;
        range = Double.isFinite(range) ? Math.max(1.0, Math.min(4.5, range)) : d.range;
        intervalTicks = Math.max(1, Math.min(40, intervalTicks));
    }

    public static ModConfig load(Path file) {
        if (Files.exists(file)) {
            try {
                ModConfig c = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), ModConfig.class);
                if (c != null) {
                    c.sanitize();
                    return c;
                }
            } catch (IOException | RuntimeException e) {
                System.err.println("[autobreaker] Config rusak, dipakai default: " + e);
                try {
                    Files.copy(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                }
            }
        }
        ModConfig c = new ModConfig();
        c.save(file);
        return c;
    }

    public void save(Path file) {
        try {
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(this), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[autobreaker] Gagal menyimpan config: " + e);
        }
    }
}
