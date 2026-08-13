package com.exode.exodeholograms;

import com.exode.exodeholograms.animation.AnimationEngine;
import com.exode.exodeholograms.command.ExodeCommand;
import com.exode.exodeholograms.hologram.HologramManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class ExodeHolograms extends JavaPlugin {

    private HologramManager manager;
    private AnimationEngine engine;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        manager = new HologramManager(this);
        manager.load();

        engine = new AnimationEngine(this, manager);
        engine.start();

        ExodeCommand command = new ExodeCommand(this);
        PluginCommand cmd = getCommand("exodeholograms");
        if (cmd != null) {
            cmd.setExecutor(command);
            cmd.setTabCompleter(command);
        }

        getLogger().info("ExodeHolograms habilitado. Hologramas cargados: " + manager.all().size());
    }

    @Override
    public void onDisable() {
        if (engine != null) engine.stop();
        if (manager != null) {
            manager.save();
            manager.despawnAll();
        }
        getLogger().info("ExodeHolograms deshabilitado.");
    }

    public HologramManager getManager() {
        return manager;
    }

    public void reloadAll() {
        reloadConfig();
        engine.stop();
        manager.save();
        manager.despawnAll();
        manager.load();
        engine.start();
    }
}
