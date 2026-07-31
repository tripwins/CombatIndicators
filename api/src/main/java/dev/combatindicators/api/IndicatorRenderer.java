package dev.combatindicators.api;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

/**
 * Viewer-only TextDisplay renderer with entity-owned follow scheduling.
 */
final class IndicatorRenderer implements AutoCloseable {

    private final Plugin plugin;
    private final Set<TextDisplay> activeDisplays = ConcurrentHashMap.newKeySet();
    private volatile IndicatorSettings settings;
    private volatile boolean closed;

    IndicatorRenderer(Plugin plugin, IndicatorSettings settings) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    IndicatorSettings settings() {
        return settings;
    }

    void updateSettings(IndicatorSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    void displayFromDamageEvent(Player viewer, LivingEntity target, Component text) {
        IndicatorSettings snapshot = settings;
        if (closed || !snapshot.enabled() || !plugin.isEnabled()) {
            return;
        }

        Location viewerLocation = viewer.getLocation();
        UUID viewerWorld = viewerLocation.getWorld().getUID();
        scheduleSpawn(viewer, target, text, snapshot.rendering(), viewerLocation, viewerWorld);
    }

    void displaySafely(IndicatorDisplay display, Predicate<Player> viewerFilter) {
        IndicatorSettings snapshot = settings;
        if (closed
                || !snapshot.enabled()
                || !snapshot.customIndicatorsEnabled()
                || !plugin.isEnabled()) {
            return;
        }

        Player viewer = display.viewer();
        viewer.getScheduler().run(plugin, ignored -> {
            if (!viewer.isValid() || !viewerFilter.test(viewer)) {
                return;
            }

            Location viewerLocation = viewer.getLocation();
            UUID viewerWorld = viewerLocation.getWorld().getUID();
            scheduleSpawn(
                    viewer,
                    display.target(),
                    display.text(),
                    snapshot.rendering(),
                    viewerLocation,
                    viewerWorld
            );
        }, null);
    }

    @Override
    public void close() {
        closed = true;
        activeDisplays.forEach(this::remove);
    }

    private void scheduleSpawn(
            Player viewer,
            LivingEntity target,
            Component text,
            IndicatorSettings.Rendering rendering,
            Location viewerLocation,
            UUID viewerWorld
    ) {
        target.getScheduler().run(plugin, ignored -> {
            if (closed || !target.isValid()) {
                return;
            }

            World targetWorld = target.getWorld();
            if (!targetWorld.getUID().equals(viewerWorld)) {
                return;
            }
            spawn(viewer, target, text, rendering, viewerLocation);
        }, null);
    }

    private void spawn(
            Player viewer,
            LivingEntity target,
            Component text,
            IndicatorSettings.Rendering rendering,
            Location viewerLocation
    ) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double side = randomOffset(random, rendering.spread());
        double vertical = randomOffset(random, rendering.spread());
        Vector forward = horizontalDirection(target.getLocation(), viewerLocation);

        Location start = followTarget(target, rendering, forward, side, vertical, 0.0D);
        TextDisplay display = target.getWorld().spawn(start, TextDisplay.class, spawned -> {
            spawned.setVisibleByDefault(false);
            spawned.setBillboard(Display.Billboard.CENTER);
            spawned.setViewRange(rendering.viewRange());
            spawned.setSeeThrough(rendering.seeThrough());
            spawned.setShadowed(rendering.shadow());
            spawned.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            spawned.setPersistent(false);
            spawned.setTeleportDuration(rendering.followPeriodTicks());
            spawned.setTransformation(scale(rendering.scale()));
            spawned.text(text);
        });
        activeDisplays.add(display);

        viewer.getScheduler().run(plugin, ignored -> {
            if (viewer.isValid()) {
                viewer.showEntity(plugin, display);
            }
        }, null);

        int[] age = {0};
        target.getScheduler().runAtFixedRate(plugin, task -> {
            age[0] += rendering.followPeriodTicks();
            if (age[0] >= rendering.lifetimeTicks()) {
                remove(display);
                task.cancel();
                return;
            }

            double rise = rendering.rise()
                    * ((double) age[0] / rendering.lifetimeTicks());
            display.teleportAsync(followTarget(
                    target,
                    rendering,
                    forward,
                    side,
                    vertical,
                    rise
            ));
        }, () -> remove(display), rendering.followPeriodTicks(), rendering.followPeriodTicks());
    }

    private static Vector horizontalDirection(Location target, Location viewer) {
        Vector forward = viewer.toVector().subtract(target.toVector()).setY(0.0D);
        if (forward.lengthSquared() < 1.0E-6D) {
            return new Vector(0.0D, 0.0D, 1.0D);
        }
        return forward.normalize();
    }

    private static double randomOffset(ThreadLocalRandom random, float spread) {
        return spread <= 0.0F ? 0.0D : random.nextDouble(-spread, spread);
    }

    private void remove(TextDisplay display) {
        if (!activeDisplays.remove(display)) {
            return;
        }
        display.getScheduler().run(plugin, ignored -> display.remove(), null);
    }

    private static Location followTarget(
            LivingEntity target,
            IndicatorSettings.Rendering rendering,
            Vector forward,
            double side,
            double vertical,
            double rise
    ) {
        Location base = target.getLocation();
        Vector perpendicular = new Vector(-forward.getZ(), 0.0D, forward.getX());
        double offsetX = forward.getX() * rendering.depth() + perpendicular.getX() * side;
        double offsetZ = forward.getZ() * rendering.depth() + perpendicular.getZ() * side;
        double bodyHeight = Math.max(rendering.height(), target.getHeight() * 0.55D);

        return new Location(
                target.getWorld(),
                base.getX() + offsetX,
                base.getY() + bodyHeight + vertical + rise,
                base.getZ() + offsetZ
        );
    }

    private static Transformation scale(float scale) {
        return new Transformation(
                new Vector3f(),
                new Quaternionf(),
                new Vector3f(scale, scale, scale),
                new Quaternionf()
        );
    }
}
