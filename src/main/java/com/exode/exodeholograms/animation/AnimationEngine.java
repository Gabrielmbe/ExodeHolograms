package com.exode.exodeholograms.animation;

import com.exode.exodeholograms.ExodeHolograms;
import com.exode.exodeholograms.hologram.Hologram;
import com.exode.exodeholograms.hologram.HologramManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Motor de animación global: UNA sola tarea para todos los hologramas.
 *
 * El servidor solo envía un "paso" de transformación cada N ticks y el
 * cliente interpola el movimiento entre pasos (interpolación nativa de las
 * Display Entities), por lo que la animación es fluida a 60+ FPS sin
 * costo por tick para el servidor. Los hologramas sin jugadores cerca
 * se omiten por completo.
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
        int period = Math.max(2, plugin.getConfig().getInt("update-period-ticks", 10));
        boolean particles = plugin.getConfig().getBoolean("particles", true);
        double dist = Math.max(8.0, plugin.getConfig().getDouble("view-distance", 48));
        double distSq = dist * dist;

        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            time += period;
            for (Hologram h : manager.all()) {
                Location base = h.getBase();
                World w = base.getWorld();
                if (w == null) continue;

                boolean hasViewer = false;
                for (Player p : w.getPlayers()) {
                    if (p.getWorld().equals(w) && p.getLocation().distanceSquared(base) <= distSq) {
                        hasViewer = true;
                        break;
                    }
                }
                if (!hasViewer) continue; // sin espectadores: costo cero

                h.tick(time, period, particles);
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
