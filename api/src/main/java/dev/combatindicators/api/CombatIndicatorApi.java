package dev.combatindicators.api;

import net.kyori.adventure.text.Component;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Lifecycle-owned API for damage-event candidates and direct floating indicators.
 */
public interface CombatIndicatorApi extends AutoCloseable {

    /**
     * Associates a candidate with an in-progress damage event.
     *
     * <p>This method must be called synchronously from a listener handling the
     * supplied event and before {@code EventPriority.MONITOR}. When multiple
     * candidates are submitted, the candidate with the highest priority wins.
     * Equal priorities keep the first submission.
     *
     * @param event damage event currently being handled
     * @param candidate proposed indicator
     */
    void submit(EntityDamageByEntityEvent event, IndicatorCandidate candidate);

    /**
     * Convenience overload for an ordinary custom indicator candidate.
     *
     * @param event damage event currently being handled
     * @param text indicator text
     * @param priority selection priority; larger values win
     */
    default void submit(EntityDamageByEntityEvent event, Component text, int priority) {
        submit(event, IndicatorCandidate.enchant(text, priority));
    }

    /**
     * Displays an indicator without an associated damage event.
     *
     * <p>The implementation dispatches entity access to the appropriate
     * scheduler, so callers may use this method from ordinary plugin code.
     *
     * @param display viewer, target, and text
     */
    void display(IndicatorDisplay display);

    /**
     * Atomically replaces the settings used for future indicators.
     *
     * @param settings validated immutable settings
     */
    void updateSettings(IndicatorSettings settings);

    /**
     * Unregisters the library listener and removes active indicators.
     */
    @Override
    void close();
}
