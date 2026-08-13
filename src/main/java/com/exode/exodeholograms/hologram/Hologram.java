package com.exode.exodeholograms.hologram;

import com.exode.exodeholograms.animation.AnimationSettings;
import com.exode.exodeholograms.animation.AnimationType;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class Hologram {

    public static final String TAG = "exodeholograms";

    /** Duración de la onda expansiva del destello, en ticks de fase (~3-4 pasos). */
    private static final double SHOCKWAVE_TICKS = 35.0;

    private final String name;
    private Location base;
    private AnimationType type;
    private ItemStack coreItem;
    private final List<ItemStack> items = new ArrayList<>();
    private String text;
    private float viewRange = 1.0f;

    private ItemDisplay core;
    private final List<ItemDisplay> orbit = new ArrayList<>();
    private TextDisplay label;
    private BlockDisplay pedestal;
    private boolean coreGlowing = false;

    public Hologram(String name, Location base, AnimationType type, ItemStack coreItem) {
        this.name = name;
        this.base = base.clone();
        this.type = type;
        this.coreItem = coreItem.clone();
    }

    /* ------------------------------------------------------------------ */
    /* Ciclo de vida                                                       */
    /* ------------------------------------------------------------------ */

    public void spawn() {
        despawn();
        World w = base.getWorld();
        if (w == null || !w.isChunkLoaded(base.getBlockX() >> 4, base.getBlockZ() >> 4)) return;

        core = w.spawn(base, ItemDisplay.class, d -> {
            d.setItemStack(coreItem);
            prepare(d);
        });

        for (ItemStack it : items) {
            ItemDisplay d = w.spawn(base, ItemDisplay.class, e -> {
                e.setItemStack(it);
                prepare(e);
            });
            orbit.add(d);
        }

        if (text != null && !text.isEmpty()) {
            label = w.spawn(base.clone().add(0, 2.15, 0), TextDisplay.class, t -> {
                t.setText(ChatColor.translateAlternateColorCodes('&', text));
                t.setBillboard(Display.Billboard.CENTER);
                t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                t.setShadowed(false);
                t.setPersistent(false);
                t.setViewRange(viewRange);
                t.addScoreboardTag(TAG);
            });
        }
    }

    public void despawn() {
        if (core != null && core.isValid()) core.remove();
        core = null;
        coreGlowing = false;
        for (ItemDisplay d : orbit) {
            if (d != null && d.isValid()) d.remove();
        }
        orbit.clear();
        if (label != null && label.isValid()) label.remove();
        label = null;
        if (pedestal != null && pedestal.isValid()) pedestal.remove();
        pedestal = null;
    }

    public void respawn() {
        despawn();
        spawn();
    }

    private void prepare(Display d) {
        d.setBillboard(Display.Billboard.FIXED);
        d.setPersistent(false);
        d.setShadowStrength(0f);
        d.setBrightness(new Display.Brightness(15, 15));
        d.setViewRange(viewRange);
        d.setInterpolationDelay(0);
        d.addScoreboardTag(TAG);
    }

    /* ------------------------------------------------------------------ */
    /* Animación                                                           */
    /* ------------------------------------------------------------------ */

    public void tick(long time, int period, AnimationSettings s) {
        if (core == null || !core.isValid()) {
            spawn();
            if (core == null) return;
        }
        if (type != AnimationType.FUSION && pedestal != null) {
            if (pedestal.isValid()) pedestal.remove();
            pedestal = null;
        }
        switch (type) {
            case FUSION -> tickFusion(time, period, s);
            case ORBIT -> tickOrbit(time, period, s);
            case SPIN -> tickSpin(time, period, s);
            case FLOAT -> tickFloat(time, period, s);
            case PULSE -> tickPulse(time, period, s);
        }
    }

    private void apply(Display d, Vector3f translation, Quaternionf rotation, float scale, int period) {
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(period);
        d.setTransformation(new Transformation(translation, rotation, new Vector3f(scale, scale, scale), new Quaternionf()));
    }

    /* ------------------------------------------------------------------ */
    /* FUSION — ciclo cinematográfico por fases                            */
    /*                                                                     */
    /* 1. ACERCAMIENTO: órbita amplia que se va cerrando.                  */
    /* 2. CARGA: espiral acelerada, los ítems ascienden cargando energía.  */
    /* 3. FUSIÓN: colapso al centro + destello; el núcleo crece.           */
    /* 4. FUSIONADO: núcleo agrandado, giro majestuoso, halo de luz.       */
    /* 5. SEPARACIÓN: los ítems renacen del núcleo y recuperan su órbita.  */
    /*                                                                     */
    /* Toda la matemática es O(items) por paso; las partículas están       */
    /* acotadas por particles.density. Sin costo si no hay espectadores.   */
    /* ------------------------------------------------------------------ */

    private void tickFusion(long time, int period, AnimationSettings s) {
        final double cycle = s.fusionCycle();
        final double tt = time * s.speed;
        final double p = tt % cycle;
        final double stepLen = period * s.speed;
        final double prev = ((p - stepLen) % cycle + cycle) % cycle;

        final double A = s.phApproach;                 // fin de ACERCAMIENTO
        final double B = A + s.phCharge;               // fin de CARGA
        final double C = B + s.phFlash;                // fin de FUSIÓN
        final double D = C + s.phFused;                // fin de FUSIONADO

        final double R = s.fusionRadius;
        final double h = s.fusionHeight;
        final int n = orbit.size();

        double angle = orbitalAngle(p, A, B);

        double radius;
        double itemScale;
        double itemY;      // < 0 => balanceo individual en órbita
        double coreScale;
        double coreY;

        if (p < A) {                                   // 1) ACERCAMIENTO
            double u = easeInOut(p / A);
            radius = R * (1.0 - 0.40 * u);
            itemScale = s.fusionItemScale;
            itemY = -1;
            coreScale = s.fusionCoreScale * (1.0 + 0.04 * Math.sin(tt * 0.18));
            coreY = h + 0.06 * Math.sin(tt * 0.05);
        } else if (p < B) {                            // 2) CARGA
            double u = (p - A) / (B - A);
            radius = lerp(R * 0.60, R * 0.12, u * u);
            itemScale = s.fusionItemScale * (1.0 - 0.30 * u);
            itemY = h + 0.60 * u * u;
            double throb = (0.05 + 0.20 * u) * Math.sin(tt * (0.25 + 0.45 * u));
            coreScale = s.fusionCoreScale * (1.0 + throb);
            coreY = h;
        } else if (p < C) {                            // 3) FUSIÓN (destello)
            double u = (p - B) / (C - B);
            radius = R * 0.12 * (1.0 - u);
            itemScale = Math.max(0.03, s.fusionItemScale * 0.70 * (1.0 - u));
            itemY = lerp(h + 0.60, h, u);
            coreScale = lerp(s.fusionCoreScale, s.fusionFusedScale * 1.15, easeOut(u));
            coreY = h;
        } else if (p < D) {                            // 4) FUSIONADO
            double u = (p - C) / (D - C);
            radius = 0.0;
            itemScale = 0.03;
            itemY = h;
            double settle = 1.15 - 0.15 * Math.min(1.0, u * 4.0);
            coreScale = s.fusionFusedScale * settle * (1.0 + 0.03 * Math.sin(tt * 0.12));
            coreY = h + 0.10 * Math.sin(tt * 0.06);
        } else {                                       // 5) SEPARACIÓN
            double u = (p - D) / (cycle - D);
            double e = easeOut(u);
            radius = R * e;
            itemScale = lerp(0.05, s.fusionItemScale, e);
            itemY = -1;
            coreScale = lerp(s.fusionFusedScale, s.fusionCoreScale, e);
            coreY = h;
        }

        Quaternionf coreRot = new Quaternionf()
                .rotateY((float) (angle * 0.55))
                .rotateZ((float) (0.08 * Math.sin(tt * 0.05)));
        apply(core, new Vector3f(0f, (float) coreY, 0f), coreRot, (float) coreScale, period);

        for (int i = 0; i < n; i++) {
            ItemDisplay d = orbit.get(i);
            if (d == null || !d.isValid()) continue;
            double a = angle + (Math.PI * 2 * i) / Math.max(1, n);
            float x = (float) (Math.cos(a) * radius);
            float z = (float) (Math.sin(a) * radius);
            double y = (itemY < 0)
                    ? h + 0.20 * Math.sin(a * 2 + tt * 0.04)
                    : itemY + (radius > 0.01 ? 0.05 * Math.sin(a * 3) : 0.0);
            apply(d, new Vector3f(x, (float) y, z), new Quaternionf().rotateY((float) -a), (float) itemScale, period);
        }

        if (!core.isValid()) return;

        /* Pedestal: BlockDisplay girando muy lento bajo la escena. Ancla el
           holograma al mundo con aspecto de altar. Se crea perezosamente y
           se reutiliza; una sola transformación por paso. */
        if (s.fusionPedestal) {
            if (pedestal == null || !pedestal.isValid()) {
                World w = base.getWorld();
                if (w != null) {
                    pedestal = w.spawn(base, BlockDisplay.class, d -> {
                        d.setBlock(s.fusionPedestalBlock.createBlockData());
                        prepare(d);
                    });
                }
            }
            if (pedestal != null && pedestal.isValid()) {
                float sc = (float) s.fusionPedestalScale;
                Quaternionf rot = new Quaternionf().rotateY((float) (tt * 0.012));
                // El modelo del bloque nace en la esquina: compensamos para que
                // gire sobre su propio centro, apoyado sobre la base.
                Vector3f half = rot.transform(new Vector3f(0.5f * sc, 0.5f * sc, 0.5f * sc), new Vector3f());
                Vector3f tr = new Vector3f(0f, 0.5f * sc + 0.02f, 0f).sub(half);
                pedestal.setInterpolationDelay(0);
                pedestal.setInterpolationDuration(period);
                pedestal.setTransformation(new Transformation(tr, rot, new Vector3f(sc, sc, sc), new Quaternionf()));
            }
        } else if (pedestal != null) {
            if (pedestal.isValid()) pedestal.remove();
            pedestal = null;
        }

        /* Glow del núcleo durante FUSIONADO: contorno brillante visible a
           distancia. Solo se toca la entidad cuando el estado cambia. */
        boolean shouldGlow = s.fusionGlow && p >= C && p < D;
        if (shouldGlow != coreGlowing) {
            if (shouldGlow) core.setGlowColorOverride(s.fusionGlowColor);
            core.setGlowing(shouldGlow);
            coreGlowing = shouldGlow;
        }

        World w = core.getWorld();
        Location center = base.clone().add(0, h + 0.15, 0);

        /* Partículas: solo en momentos clave, acotadas por density. */
        if (s.particles && s.particleDensity > 0) {
            double m = s.particleDensity;

            if (p >= A && p < B) {                     // carga: energía creciente
                double u = (p - A) / (B - A);
                w.spawnParticle(Particle.ENCHANT, center, (int) Math.ceil((3 + 9 * u) * m), 0.35, 0.35, 0.35, 0.8);
                if (u > 0.5) w.spawnParticle(Particle.PORTAL, center, (int) Math.ceil(4 * m), 0.2, 0.2, 0.2, 0.3);
            }
            if (s.fusionFlash && crossed(prev, p, B)) { // instante de la fusión
                w.spawnParticle(Particle.FLASH, center, 1);
                w.spawnParticle(Particle.END_ROD, center, (int) Math.ceil(24 * m), 0.1, 0.1, 0.1, 0.35);
            }
            /* Onda expansiva: anillo horizontal a ras de suelo que se expande
               durante ~3-4 pasos desde el instante de la fusión. Marca la
               zona en el piso — el plano cinemático clásico. */
            if (s.fusionShockwave && p >= B && p < B + SHOCKWAVE_TICKS) {
                double u = (p - B) / SHOCKWAVE_TICKS;
                double r = lerp(0.3, s.fusionShockRadius, easeOut(u));
                int pts = (int) Math.ceil(Math.max(8, r * 9) * Math.min(1.5, m));
                for (int k = 0; k < pts; k++) {
                    double ka = (Math.PI * 2 * k) / pts;
                    w.spawnParticle(Particle.END_ROD,
                            base.clone().add(Math.cos(ka) * r, 0.10, Math.sin(ka) * r),
                            1, 0.02, 0.01, 0.02, 0.0);
                }
            }
            if (s.fusionHalo && p >= C && p < D && (time / period) % 2 == 0) { // halo del fusionado
                double ringR = 0.55 * s.fusionFusedScale;
                double ra = tt * 0.05;
                for (int k = 0; k < 6; k++) {
                    double ka = ra + (Math.PI * 2 * k) / 6;
                    w.spawnParticle(Particle.END_ROD,
                            base.clone().add(Math.cos(ka) * ringR, h + 0.15 + 0.10 * Math.sin(tt * 0.08 + k), Math.sin(ka) * ringR),
                            1, 0, 0, 0, 0);
                }
            }
            if (crossed(prev, p, D)) {                 // renacimiento de los ítems
                w.spawnParticle(Particle.PORTAL, center, (int) Math.ceil(14 * m), 0.3, 0.3, 0.3, 0.5);
            }
        }

        /* Sonido sincronizado con las fases: loop suave con pitch ascendente
           durante la CARGA, golpe de poder en el destello de la FUSIÓN y
           campanilla cristalina al empezar la SEPARACIÓN. Como máximo un
           playSound por paso en la carga: costo despreciable. */
        if (s.fusionSounds && s.fusionSoundVolume > 0) {
            float vol = (float) s.fusionSoundVolume;

            if (p >= A && p < B) {                     // CARGA
                double u = (p - A) / (B - A);
                w.playSound(center, Sound.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.AMBIENT,
                        0.45f * vol, (float) (0.6 + 0.9 * u));
            }
            if (crossed(prev, p, B)) {                 // FUSIÓN (destello)
                w.playSound(center, Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.AMBIENT, 0.9f * vol, 1.35f);
                w.playSound(center, Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.AMBIENT, 0.7f * vol, 1.2f);
            }
            if (crossed(prev, p, D)) {                 // SEPARACIÓN
                w.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.AMBIENT, 0.9f * vol, 1.0f);
            }
        }
    }

    /**
     * Ángulo orbital continuo: velocidad constante en el acercamiento,
     * aceleración progresiva hasta 3.5x durante la carga y velocidad alta
     * sostenida después. Evita saltos visuales entre fases.
     */
    private static double orbitalAngle(double p, double A, double B) {
        final double w0 = 0.10;
        if (p <= A) return w0 * p;
        double angle = w0 * A;
        double lc = B - A;
        double x = Math.min(p, B) - A;
        angle += w0 * (x + 2.5 * x * x / (2 * lc));
        if (p <= B) return angle;
        return angle + w0 * 3.5 * (p - B);
    }

    private static boolean crossed(double prev, double p, double mark) {
        if (prev <= p) return prev < mark && p >= mark;
        return prev < mark || p >= mark; // hubo reinicio de ciclo
    }

    private static double lerp(double a, double b, double u) {
        return a + (b - a) * u;
    }

    private static double easeOut(double u) {
        return 1.0 - (1.0 - u) * (1.0 - u);
    }

    private static double easeInOut(double u) {
        return u < 0.5 ? 2 * u * u : 1 - Math.pow(-2 * u + 2, 2) / 2;
    }

    /* ------------------------------------------------------------------ */
    /* Resto de animaciones                                                */
    /* ------------------------------------------------------------------ */

    private void tickOrbit(long time, int period, AnimationSettings s) {
        double tt = time * s.speed;
        apply(core, new Vector3f(0f, 1.0f, 0f), new Quaternionf().rotateY((float) (tt * 0.05)), 1.0f, period);
        int n = orbit.size();
        for (int i = 0; i < n; i++) {
            ItemDisplay d = orbit.get(i);
            if (d == null || !d.isValid()) continue;
            double a = tt * 0.08 + (Math.PI * 2 * i) / Math.max(1, n);
            apply(d,
                    new Vector3f((float) (Math.cos(a) * s.orbitRadius), (float) (1.0 + 0.15 * Math.sin(a * 2)), (float) (Math.sin(a) * s.orbitRadius)),
                    new Quaternionf().rotateY((float) -a),
                    (float) s.orbitItemScale, period);
        }
    }

    private void tickSpin(long time, int period, AnimationSettings s) {
        double tt = time * s.speed;
        Quaternionf q = new Quaternionf()
                .rotateY((float) (tt * 0.12))
                .rotateX((float) (0.35 * Math.sin(tt * 0.03)));
        apply(core, new Vector3f(0f, 1.1f, 0f), q, 1.1f, period);
        int n = orbit.size();
        for (int i = 0; i < n; i++) {
            ItemDisplay d = orbit.get(i);
            if (d == null || !d.isValid()) continue;
            double a = (Math.PI * 2 * i) / Math.max(1, n);
            apply(d,
                    new Vector3f((float) (Math.cos(a) * 0.9), 0.6f, (float) (Math.sin(a) * 0.9)),
                    new Quaternionf().rotateY((float) (tt * 0.15)),
                    0.5f, period);
        }
    }

    private void tickFloat(long time, int period, AnimationSettings s) {
        double tt = time * s.speed;
        float y = (float) (1.0 + 0.18 * Math.sin(tt * 0.04));
        apply(core, new Vector3f(0f, y, 0f), new Quaternionf().rotateY((float) (tt * 0.03)), 1.0f, period);
        int n = orbit.size();
        for (int i = 0; i < n; i++) {
            ItemDisplay d = orbit.get(i);
            if (d == null || !d.isValid()) continue;
            double a = (Math.PI * 2 * i) / Math.max(1, n);
            float oy = (float) (0.8 + 0.25 * Math.sin(tt * 0.04 + i));
            apply(d,
                    new Vector3f((float) (Math.cos(a) * 1.0), oy, (float) (Math.sin(a) * 1.0)),
                    new Quaternionf().rotateY((float) (tt * 0.03)),
                    0.55f, period);
        }
    }

    private void tickPulse(long time, int period, AnimationSettings s) {
        double tt = time * s.speed;
        float sc = (float) (0.85 + s.pulseAmplitude * (0.5 + 0.5 * Math.sin(tt * 0.06)));
        apply(core, new Vector3f(0f, 1.0f, 0f), new Quaternionf().rotateY((float) (tt * 0.04)), sc, period);
        int n = orbit.size();
        for (int i = 0; i < n; i++) {
            ItemDisplay d = orbit.get(i);
            if (d == null || !d.isValid()) continue;
            double a = tt * 0.05 + (Math.PI * 2 * i) / Math.max(1, n);
            apply(d,
                    new Vector3f((float) (Math.cos(a) * 1.2), 1.0f, (float) (Math.sin(a) * 1.2)),
                    new Quaternionf().rotateY((float) -a),
                    0.45f + 0.25f * (sc - 0.85f), period);
        }
        if (s.particles && s.particleDensity > 0 && sc > 0.85f + 0.85f * s.pulseAmplitude && core.isValid()) {
            core.getWorld().spawnParticle(Particle.PORTAL, base.clone().add(0, 1.2, 0),
                    (int) Math.ceil(10 * s.particleDensity), 0.3, 0.3, 0.3, 0.4);
        }
    }

    /* ------------------------------------------------------------------ */
    /* Getters / setters                                                   */
    /* ------------------------------------------------------------------ */

    public String getName() { return name; }

    public Location getBase() { return base.clone(); }

    public void moveTo(Location loc) { this.base = loc.clone(); }

    public AnimationType getType() { return type; }

    public void setType(AnimationType type) { this.type = type; }

    public ItemStack getCoreItem() { return coreItem.clone(); }

    public void setCoreItem(ItemStack item) { this.coreItem = item.clone(); }

    public List<ItemStack> getItems() { return items; }

    public void addItem(ItemStack item) { items.add(item.clone()); }

    public void clearItems() { items.clear(); }

    public String getText() { return text; }

    public void setText(String text) { this.text = text; }

    public void setViewRange(float viewRange) { this.viewRange = viewRange; }
}
