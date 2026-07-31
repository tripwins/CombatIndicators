package dev.combatindicators.api;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Formats automatic damage components without locale-sensitive output.
 */
final class DamageText {

    private DamageText() {
    }

    static Component create(IndicatorSettings settings, double damage, boolean critical) {
        String suffix = critical ? settings.criticalSuffix() : "";
        Component text = Component.text(
                "-" + oneDecimal(damage) + suffix,
                settings.damageColor()
        ).decoration(TextDecoration.ITALIC, false);

        return settings.damageBold()
                ? text.decoration(TextDecoration.BOLD, true)
                : text.decoration(TextDecoration.BOLD, false);
    }

    static String oneDecimal(double damage) {
        double finiteDamage = Double.isFinite(damage) ? Math.max(0.0D, damage) : 0.0D;
        long tenths = Math.round(finiteDamage * 10.0D);
        return (tenths / 10L) + "." + Math.abs(tenths % 10L);
    }
}
