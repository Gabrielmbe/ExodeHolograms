package com.exode.exodeholograms.animation;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Ajustes de animación leídos de config.yml una sola vez al arrancar el
 * motor (y en cada /exodeholograms reload). Inmutables durante el ciclo
 * de vida del motor: cero lecturas de YAML por tick.
 */
public class AnimationSettings {

    /* Global */
    public final double speed;
    public final boolean particles;
    public final double particleDensity;

    /* FUSION */
    public final double fusionRadius;
    public final double fusionHeight;
    public final double fusionItemScale;
    public final double fusionCoreScale;
    public final double fusionFusedScale;
    public final boolean fusionFlash;
    public final boolean fusionHalo;
    public final int phApproach;
    public final int phCharge;
    public final int phFlash;
    public final int phFused;
    public final int phSeparate;

    /* FUSION — sonido y glow */
    public final boolean fusionSounds;
    public final double fusionSoundVolume;
    public final boolean fusionGlow;
    public final Color fusionGlowColor;

    /* FUSION — onda expansiva y pedestal */
    public final boolean fusionShockwave;
    public final double fusionShockRadius;
    public final boolean fusionPedestal;
    public final Material fusionPedestalBlock;
    public final double fusionPedestalScale;

    /* ORBIT / PULSE */
    public final double orbitRadius;
    public final double orbitItemScale;
    public final double pulseAmplitude;

    public AnimationSettings(FileConfiguration c) {
        this.speed = clamp(c.getDouble("animations.speed", 1.0), 0.1, 4.0);
        this.particles = c.isConfigurationSection("particles")
                ? c.getBoolean("particles.enabled", true)
                : c.getBoolean("particles", true); // compatibilidad con config antigua
        this.particleDensity = clamp(c.getDouble("particles.density", 1.0), 0.0, 3.0);

        this.fusionRadius = clamp(c.getDouble("animations.fusion.orbit-radius", 1.35), 0.4, 4.0);
        this.fusionHeight = clamp(c.getDouble("animations.fusion.height", 1.0), 0.2, 3.0);
        this.fusionItemScale = clamp(c.getDouble("animations.fusion.item-scale", 0.55), 0.1, 2.0);
        this.fusionCoreScale = clamp(c.getDouble("animations.fusion.core-scale", 1.0), 0.2, 3.0);
        this.fusionFusedScale = clamp(c.getDouble("animations.fusion.fused-scale", 1.8), 0.5, 4.0);
        this.fusionFlash = c.getBoolean("animations.fusion.flash-burst", true);
        this.fusionHalo = c.getBoolean("animations.fusion.halo-ring", true);
        this.phApproach = seconds(c, "animations.fusion.phases.approach", 4.0);
        this.phCharge = seconds(c, "animations.fusion.phases.charge", 3.0);
        this.phFlash = seconds(c, "animations.fusion.phases.flash", 0.6);
        this.phFused = seconds(c, "animations.fusion.phases.fused", 4.0);
        this.phSeparate = seconds(c, "animations.fusion.phases.separation", 2.0);

        this.fusionSounds = c.getBoolean("animations.fusion.sounds.enabled", true);
        this.fusionSoundVolume = clamp(c.getDouble("animations.fusion.sounds.volume", 1.0), 0.0, 2.0);
        this.fusionGlow = c.getBoolean("animations.fusion.glow.enabled", true);
        this.fusionGlowColor = parseColor(c.getString("animations.fusion.glow.color", "#8A2BE2"));

        this.fusionShockwave = c.getBoolean("animations.fusion.shockwave.enabled", true);
        this.fusionShockRadius = clamp(c.getDouble("animations.fusion.shockwave.radius", 2.5), 0.5, 6.0);
        this.fusionPedestal = c.getBoolean("animations.fusion.pedestal.enabled", true);
        this.fusionPedestalBlock = parseBlock(c.getString("animations.fusion.pedestal.block", "ENCHANTING_TABLE"));
        this.fusionPedestalScale = clamp(c.getDouble("animations.fusion.pedestal.scale", 0.9), 0.3, 2.0);

        this.orbitRadius = clamp(c.getDouble("animations.orbit.radius", 1.1), 0.4, 4.0);
        this.orbitItemScale = clamp(c.getDouble("animations.orbit.item-scale", 0.55), 0.1, 2.0);
        this.pulseAmplitude = clamp(c.getDouble("animations.pulse.amplitude", 0.35), 0.05, 1.5);
    }

    /** Duración total del ciclo FUSION, en ticks. */
    public int fusionCycle() {
        return phApproach + phCharge + phFlash + phFused + phSeparate;
    }

    private static int seconds(FileConfiguration c, String path, double def) {
        double s = clamp(c.getDouble(path, def), 0.2, 30.0);
        return (int) Math.round(s * 20.0);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    /** Color hexadecimal tipo "#RRGGBB"; violeta encantamiento si es inválido. */
    private static Color parseColor(String hex) {
        try {
            String s = hex == null ? "" : hex.trim().replace("#", "");
            return Color.fromRGB(Integer.parseInt(s, 16));
        } catch (Exception e) {
            return Color.fromRGB(0x8A2BE2);
        }
    }

    /** Material de bloque para el pedestal; mesa de encantamientos si es inválido. */
    private static Material parseBlock(String name) {
        try {
            Material m = Material.valueOf(name.trim().toUpperCase().replace(' ', '_'));
            if (m.isBlock()) return m;
        } catch (Exception ignored) {
        }
        return Material.ENCHANTING_TABLE;
    }
}
