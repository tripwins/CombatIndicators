package dev.combatindicators.api;

import net.kyori.adventure.text.Component;

import java.util.Objects;

/**
 * A custom label proposed for one damage event.
 *
 * @param text rendered Adventure component
 * @param priority selection priority; larger values win
 * @param showWhenCancelled whether the label may render for a cancelled event
 */
public record IndicatorCandidate(Component text, int priority, boolean showWhenCancelled) {

    /**
     * Validates the immutable candidate.
     */
    public IndicatorCandidate {
        text = Objects.requireNonNull(text, "text");
    }

    /**
     * Creates a normal enchant or status candidate.
     *
     * @param text rendered text
     * @param priority selection priority
     * @return candidate hidden when the damage event is cancelled
     */
    public static IndicatorCandidate enchant(Component text, int priority) {
        return new IndicatorCandidate(text, priority, false);
    }

    /**
     * Creates a candidate suitable for dodge, parry, or immunity feedback.
     *
     * @param text rendered text
     * @param priority selection priority
     * @return candidate that remains eligible when the event is cancelled
     */
    public static IndicatorCandidate visibleWhenCancelled(Component text, int priority) {
        return new IndicatorCandidate(text, priority, true);
    }
}
