package com.exode.exodeholograms.hologram;

import com.exode.exodeholograms.ExodeHolograms;
import com.exode.exodeholograms.animation.AnimationType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class HologramManager {

    private final ExodeHolograms plugin;
    private final Map<String, Hologram> holograms = new LinkedHashMap<>();
    private final File file;

    public HologramManager(ExodeHolograms plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "holograms.yml");
    }

    public Hologram create(String name, Location loc, AnimationType type) {
        Hologram h = new Hologram(name, loc, type, new ItemStack(Material.ENCHANTED_BOOK));
        h.setViewRange(viewRange());

        // Ítems de demostración para que el efecto luzca desde el primer segundo.
        h.addItem(new ItemStack(Material.DIAMOND_SWORD));
        h.addItem(new ItemStack(Material.GOLDEN_APPLE));
        h.addItem(new ItemStack(Material.AMETHYST_SHARD));
        h.addItem(new ItemStack(Material.NETHERITE_INGOT));

        holograms.put(name.toLowerCase(Locale.ROOT), h);
        h.spawn();
        save();
        return h;
    }

    public boolean delete(String name) {
        Hologram h = holograms.remove(name.toLowerCase(Locale.ROOT));
        if (h == null) return false;
        h.despawn();
        save();
        return true;
    }

    public Hologram get(String name) {
        return holograms.get(name.toLowerCase(Locale.ROOT));
    }

    public Collection<Hologram> all() {
        return holograms.values();
    }

    public void load() {
        despawnAll();
        holograms.clear();
        sweepOrphans();

        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = cfg.getConfigurationSection("holograms");
        if (root == null) return;

        float vr = viewRange();
        for (String key : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(key);
            if (s == null) continue;
            World w = Bukkit.getWorld(s.getString("world", ""));
            if (w == null) {
                plugin.getLogger().warning("Mundo no encontrado para el holograma '" + key + "', se omite.");
                continue;
            }
            Location loc = new Location(w, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"));
            AnimationType type = AnimationType.from(s.getString("type", "FUSION"));
            if (type == null) type = AnimationType.FUSION;

            ItemStack coreItem = s.getItemStack("core");
            if (coreItem == null) coreItem = new ItemStack(Material.ENCHANTED_BOOK);

            Hologram h = new Hologram(key, loc, type, coreItem);
            h.setViewRange(vr);
            h.setText(s.getString("text", null));
            for (Object o : s.getList("items", new ArrayList<>())) {
                if (o instanceof ItemStack it) h.addItem(it);
            }

            holograms.put(key.toLowerCase(Locale.ROOT), h);
            h.spawn();
        }
        plugin.getLogger().info("Cargados " + holograms.size() + " hologramas.");
    }

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Hologram h : holograms.values()) {
            ConfigurationSection s = cfg.createSection("holograms." + h.getName());
            Location l = h.getBase();
            s.set("world", l.getWorld() == null ? "world" : l.getWorld().getName());
            s.set("x", l.getX());
            s.set("y", l.getY());
            s.set("z", l.getZ());
            s.set("type", h.getType().name());
            s.set("text", h.getText());
            s.set("core", h.getCoreItem());
            s.set("items", h.getItems());
        }
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar holograms.yml: " + e.getMessage());
        }
    }

    public void despawnAll() {
        for (Hologram h : holograms.values()) h.despawn();
    }

    /** Elimina Display entities huérfanas con nuestra etiqueta (restos de cierres inesperados). */
    private void sweepOrphans() {
        for (World w : Bukkit.getWorlds()) {
            for (Display d : w.getEntitiesByClass(Display.class)) {
                if (d.getScoreboardTags().contains(Hologram.TAG)) d.remove();
            }
        }
    }

    private float viewRange() {
        double d = plugin.getConfig().getDouble("performance.view-distance",
                plugin.getConfig().getDouble("view-distance", 48));
        return (float) (d / 64.0);
    }
}
