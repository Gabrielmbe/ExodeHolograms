package com.exode.exodeholograms.hologram;

import com.exode.exodeholograms.animation.AnimationType;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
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
        for (ItemDisplay d : orbit) {
            if (d != null && d.isValid()) d.remove();
        }
        orbit.clear();
        if (label != null && label.isValid()) label.remove();
        label = null;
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

    public void tick(long time, int period, boolean particlesEnabled) {
        if (core == null || !core.isValid()) {
            spawn();
            if (core == null) return;
        }
        switch (type) {
            case FUSION -> tickFusion(time, period, particlesEnabled);
            case ORBIT -> tickOrbit(time, period);
            case SPIN -> tickSpin(time, period);
            case FLOAT -> tickFloat(time, period);
            case PULSE -> tickPulse(time, period, particlesEnabled);
        }
    }

    private void apply(Display d, Vector3f translation, Quaternionf rotation, float scale, int period) {
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(period);
        d.setTransformation(new Transformation(translation, rotation, new Vector3f(scale, scale, scale), new Quaternionf()));
    }

    /** Ítems que orbitan y se fusionan visualmente con el núcleo (radio oscilante). */
    private void tickFusion(long t, int period, boolean fx) {
        double cycle = 0.5 + 0.5 * Math.sin(t * 0.035); // 0..1
        float radius = (float) (0.18 + 1.1 * cycle);
        float coreScale = (float) (0.9 + 0.35 * (1.0 - cycle));

        apply(core,
                new Vector3f(0f, (float) (1.0 + 0.08 * Math.sin(t * 0.05)), 0f),
                new Quaternionf().rotateY((float) (t * 0.06)),
                coreScale, period);

        int n = orbit.size();
        for (int i = 0; i < n; i++) {
            ItemDisplay d = orbit.get(i);
            if (d == null || !d.isValid()) continue;
            double a = t * 0.09 + (Math.PI * 2 * i) / Math.max(1, n);
            float x = (float) (Math.cos(a) * radius);
            float z = (float) (Math.sin(a) * radius);
            float y = (float) (1.0 + 0.22 * Math.sin(a * 2 + t * 0.04));
            float s = 0.35f + 0.3f * (radius / 1.28f);
            apply(d, new Vector3f(x, y, z), new Quaternionf().rotateY((float) -a), s, period);
        }

        if (fx && radius < 0.4f && core.isValid()) {
            World w = core.getWorld();
            w.spawnParticle(Particle.ENCHANT, base.clone().add(0, 1.2, 0), 12, 0.3, 0.3, 0.3, 0.6);
            w.spawnParticle(Particle.END_ROD, base.clone().add(0, 1.1, 0), 2, 0.05, 0.05, 0.05, 0.02);
        }
    }

    private void tickOrbit(long t, int period) {
        apply(core, new Vector3f(0f, 1.0f, 0f), new Quaternionf().rotateY((float) (t * 0.05)), 1.0f, period);
        int n = orbit.size();
        for (int i = 0; i < n; i++) {
            ItemDisplay d = orbit.get(i);
            if (d == null || !d.isValid()) continue;
            double a = t * 0.08 + (Math.PI * 2 * i) / Math.max(1, n);
            apply(d,
                    new Vector3f((float) (Math.cos(a) * 1.1), (float) (1.0 + 0.15 * Math.sin(a * 2)), (float) (Math.sin(a) * 1.1)),
                    new Quaternionf().rotateY((float) -a),
                    0.55f, period);
        }
    }

    private void tickSpin(long t, int period) {
        Quaternionf q = new Quaternionf()
                .rotateY((float) (t * 0.12))
                .rotateX((float) (0.35 * Math.sin(t * 0.03)));
        apply(core, new Vector3f(0f, 1.1f, 0f), q, 1.1f, period);
        int n = orbit.size();
        for (int i = 0; i < n; i++) {
            ItemDisplay d = orbit.get(i);
            if (d == null || !d.isValid()) continue;
            double a = (Math.PI * 2 * i) / Math.max(1, n);
            apply(d,
                    new Vector3f((float) (Math.cos(a) * 0.9), 0.6f, (float) (Math.sin(a) * 0.9)),
                    new Quaternionf().rotateY((float) (t * 0.15)),
                    0.5f, period);
        }
    }

    private void tickFloat(long t, int period) {
        float y = (float) (1.0 + 0.18 * Math.sin(t * 0.04));
        apply(core, new Vector3f(0f, y, 0f), new Quaternionf().rotateY((float) (t * 0.03)), 1.0f, period);
        int n = orbit.size();
        for (int i = 0; i < n; i++) {
            ItemDisplay d = orbit.get(i);
            if (d == null || !d.isValid()) continue;
            double a = (Math.PI * 2 * i) / Math.max(1, n);
            float oy = (float) (0.8 + 0.25 * Math.sin(t * 0.04 + i));
            apply(d,
                    new Vector3f((float) (Math.cos(a) * 1.0), oy, (float) (Math.sin(a) * 1.0)),
                    new Quaternionf().rotateY((float) (t * 0.03)),
                    0.55f, period);
        }
    }

    private void tickPulse(long t, int period, boolean fx) {
        float s = (float) (0.85 + 0.35 * (0.5 + 0.5 * Math.sin(t * 0.06)));
        apply(core, new Vector3f(0f, 1.0f, 0f), new Quaternionf().rotateY((float) (t * 0.04)), s, period);
        int n = orbit.size();
        for (int i = 0; i < n; i++) {
            ItemDisplay d = orbit.get(i);
            if (d == null || !d.isValid()) continue;
            double a = t * 0.05 + (Math.PI * 2 * i) / Math.max(1, n);
            apply(d,
                    new Vector3f((float) (Math.cos(a) * 1.2), 1.0f, (float) (Math.sin(a) * 1.2)),
                    new Quaternionf().rotateY((float) -a),
                    0.45f + 0.25f * (s - 0.85f), period);
        }
        if (fx && s > 1.15f && core.isValid()) {
            core.getWorld().spawnParticle(Particle.PORTAL, base.clone().add(0, 1.2, 0), 10, 0.3, 0.3, 0.3, 0.4);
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
