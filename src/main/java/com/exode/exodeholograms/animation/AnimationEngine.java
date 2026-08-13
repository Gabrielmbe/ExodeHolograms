package com.exode.exodeholograms.animation;

import com.exode.exodeholograms.ExodeHolograms;
import com.exode.exodeholograms.hologram.Hologram;
import com.exode.exodeholograms.hologram.HologramManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Motor de animación global: UNA sola tarea para todos los hologramas.
 *
 * El servidor solo envía un "paso" de transformación cada N ticks y el
 * cliente interpola el movimiento entre pasos (interpolación nativa de las
 * Display Entities), por lo que la animación es fluida a 60+ FPS sin
 * costo por tick para el servidor. Los hologramas sin jugadores cerca
 * se omiten por completo. La configuración se lee UNA vez al arrancar,
 * nunca dentro del bucle.
 */
public class AnimationEngine {

    private final ExodeHolograms plugin;
    private final HologramManager manager;
    private BukkitTask task;
    private long time = 0L;

    public AnimationEngine(ExodeHolograms plugin, HologramManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    public void start() {
        stop();
        FileConfiguration cfg = plugin.getConfig();
        int period = Math.max(2, cfg.getInt("performance.update-period-ticks",
                cfg.getInt("update-period-ticks", 10)));
        double dist = Math.max(8.0, cfg.getDouble("performance.view-distance",
                cfg.getDouble("view-distance", 48)));
        double distSq = dist * dist;
        AnimationSettings settings = new AnimationSettings(cfg);

        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            time += period;
            for (Hologram h : manager.all()) {
                Location base = h.getBase();
                World w = base.getWorld();
                if (w == null) continue;

                boolean hasViewer = false;
                for (Player p : w.getPlayers()) {
                    if (p.getLocation().distanceSquared(base) <= distSq) {
                        hasViewer = true;
                        break;
                    }
                }
                if (!hasViewer) continue; // sin espectadores: costo cero

                h.tick(time, period, settings);
            }
        }, period, period);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }
}
