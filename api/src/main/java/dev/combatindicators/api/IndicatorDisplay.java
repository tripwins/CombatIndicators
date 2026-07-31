package dev.combatindicators.api;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Objects;

/**
 * A direct viewer-only indicator request.
 *
 * @param viewer player who should see the indicator
 * @param target living entity the indicator follows
 * @param text rendered Adventure component
 */
public record IndicatorDisplay(Player viewer, LivingEntity target, Component text) {

    /**
     * Validates the immutable display request.
     */
    public IndicatorDisplay {
        viewer = Objects.requireNonNull(viewer, "viewer");
        target = Objects.requireNonNull(target, "target");
        text = Objects.requireNonNull(text, "text");
    }
}
