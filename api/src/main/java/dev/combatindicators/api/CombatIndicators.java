 package dev.combatindicators.api;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.plugin.Plugin;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

/**
 * Embeddable indicator engine owned by a host plugin.
 *
 * <p>Create one instance during the host plugin's enable lifecycle and close it
 * during disable. The engine registers its listener under the host plugin and
 * does not require a separate plugin installation.
 */
public final class CombatIndicators implements CombatIndicatorApi {

    private final IndicatorRenderer renderer;
    private final DamageIndicatorListener listener;
    private final Predicate<Player> viewerFilter;
    private final ThreadLocal<Map<EntityDamageByEntityEvent, IndicatorCandidate>> candidates =
            ThreadLocal.withInitial(IdentityHashMap::new);
    private final AtomicBoolean closed = new AtomicBoolean();

    private CombatIndicators(
            Plugin plugin,
            IndicatorSettings settings,
            Predicate<Player> viewerFilter
    ) {
        Objects.requireNonNull(plugin, "plugin");
        this.viewerFilter = Objects.requireNonNull(viewerFilter, "viewerFilter");
        this.renderer = new IndicatorRenderer(plugin, Objects.requireNonNull(settings, "settings"));
        this.listener = new DamageIndicatorListener(this);
        Bukkit.getPluginManager().registerEvents(listener, plugin);
    }

    /**
     * Creates an engine that displays indicators to every viewer.
     *
     * @param plugin host plugin that owns listeners and scheduled tasks
     * @param settings initial settings
     * @return registered indicator engine
     */
    public static CombatIndicators create(Plugin plugin, IndicatorSettings settings) {
        return create(plugin, settings, ignored -> true);
    }

    /**
     * Creates an engine with a host-owned viewer predicate.
     *
     * @param plugin host plugin that owns listeners and scheduled tasks
     * @param settings initial settings
     * @param viewerFilter predicate evaluated before an indicator is shown
     * @return registered indicator engine
     */
    public static CombatIndicators create(
            Plugin plugin,
            IndicatorSettings settings,
            Predicate<Player> viewerFilter
    ) {
        return new CombatIndicators(plugin, settings, viewerFilter);
    }

    @Override
    public void submit(EntityDamageByEntityEvent event, IndicatorCandidate candidate) {
        ensureOpen();
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(candidate, "candidate");
        candidates.get().merge(event, candidate, CombatIndicators::higherPriority);
    }

    @Override
    public void display(IndicatorDisplay display) {
        ensureOpen();
        Objects.requireNonNull(display, "display");
        renderer.displaySafely(display, viewerFilter);
    }

    @Override
    public void updateSettings(IndicatorSettings settings) {
        ensureOpen();
        renderer.updateSettings(Objects.requireNonNull(settings, "settings"));
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }

        HandlerList.unregisterAll(listener);
        candidates.remove();
        renderer.close();
    }

    Optional<IndicatorCandidate> take(EntityDamageByEntityEvent event) {
        Map<EntityDamageByEntityEvent, IndicatorCandidate> context = candidates.get();
        IndicatorCandidate candidate = context.remove(event);
        if (context.isEmpty()) {
            candidates.remove();
        }
        return Optional.ofNullable(candidate);
    }

    IndicatorSettings settings() {
        return renderer.settings();
    }

    boolean canView(Player viewer) {
        return viewerFilter.test(viewer);
    }

    void displayFromDamageEvent(Player viewer, org.bukkit.entity.LivingEntity target,
                                net.kyori.adventure.text.Component text) {
        renderer.displayFromDamageEvent(viewer, target, text);
    }

    private void ensureOpen() {
        if (closed.get()) {
            throw new IllegalStateException("CombatIndicators has already been closed");
        }
    }

    private static IndicatorCandidate higherPriority(
            IndicatorCandidate current,
            IndicatorCandidate proposed
    ) {
        return proposed.priority() > current.priority() ? proposed : current;
    }
}
