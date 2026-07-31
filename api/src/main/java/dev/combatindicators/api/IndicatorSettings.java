package dev.combatindicators.api;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.Objects;

/**
 * Validated immutable settings used by the indicator engine.
 *
 * @param enabled master switch
 * @param automaticDamageEnabled whether ordinary damage numbers are rendered
 * @param customIndicatorsEnabled whether submitted and direct labels are rendered
 * @param minimumDamage smallest automatic damage value to render
 * @param damageColor automatic damage-number color
 * @param damageBold whether automatic damage numbers are bold
 * @param criticalSuffix suffix appended to native critical hits
 * @param rendering shared display appearance and motion
 */
public record IndicatorSettings(
        boolean enabled,
        boolean automaticDamageEnabled,
        boolean customIndicatorsEnabled,
        double minimumDamage,
        TextColor damageColor,
        boolean damageBold,
        String criticalSuffix,
        Rendering rendering
) {

    /**
     * Validates an immutable settings value.
     */
    public IndicatorSettings {
        minimumDamage = Math.max(0.0D, minimumDamage);
        damageColor = Objects.requireNonNull(damageColor, "damageColor");
        criticalSuffix = Objects.requireNonNull(criticalSuffix, "criticalSuffix");
        rendering = Objects.requireNonNull(rendering, "rendering");
        if (criticalSuffix.length() > 16) {
            throw new IllegalArgumentException("criticalSuffix must be at most 16 characters");
        }
    }

    /**
     * Returns the designed default configuration.
     *
     * @return default settings
     */
    public static IndicatorSettings defaults() {
        return new IndicatorSettings(
                true,
                true,
                true,
                0.0D,
                TextColor.color(0xFF5555),
                true,
                "!",
                Rendering.defaults()
        );
    }

    /**
     * Reads and validates settings from a host plugin's configuration section.
     *
     * @param config indicator configuration section
     * @return validated settings snapshot
     */
    public static IndicatorSettings from(ConfigurationSection config) {
        Objects.requireNonNull(config, "config");

        int lifetime = clamp(config.getInt("render.lifetime-ticks", 12), 4, 200);
        int followPeriod = clamp(config.getInt("render.follow-period-ticks", 4), 1, 20);
        followPeriod = Math.min(followPeriod, lifetime);

        Rendering rendering = new Rendering(
                clamp(config.getDouble("render.view-range", 32.0D), 1.0F, 128.0F),
                lifetime,
                followPeriod,
                clamp(config.getDouble("render.height", 1.0D), 0.0F, 3.0F),
                clamp(config.getDouble("render.depth", 0.5D), 0.0F, 4.0F),
                clamp(config.getDouble("render.rise", 0.6D), 0.0F, 5.0F),
                clamp(config.getDouble("render.spread", 0.6D), 0.0F, 3.0F),
                clamp(config.getDouble("render.scale", 1.0D), 0.1F, 5.0F),
                config.getBoolean("render.see-through", false),
                config.getBoolean("render.shadow", true)
        );

        String suffix = config.getString("automatic-damage.critical-suffix", "!");
        if (suffix == null) {
            suffix = "!";
        }
        if (suffix.length() > 16) {
            suffix = suffix.substring(0, 16);
        }

        return new IndicatorSettings(
                config.getBoolean("enabled", true),
                config.getBoolean("automatic-damage.enabled", true),
                config.getBoolean("custom-indicators.enabled", true),
                config.getDouble("automatic-damage.minimum-damage", 0.0D),
                parseColor(config.getString("automatic-damage.color", "#FF5555")),
                config.getBoolean("automatic-damage.bold", true),
                suffix,
                rendering
        );
    }

    private static TextColor parseColor(String raw) {
        if (raw == null || raw.isBlank()) {
            return NamedTextColor.RED;
        }

        String value = raw.trim();
        if (value.startsWith("#")) {
            TextColor color = TextColor.fromHexString(value);
            return color == null ? NamedTextColor.RED : color;
        }

        NamedTextColor color = NamedTextColor.NAMES.value(value.toLowerCase(Locale.ROOT));
        return color == null ? NamedTextColor.RED : color;
    }

    private static float clamp(double value, float minimum, float maximum) {
        return (float) Math.max(minimum, Math.min(maximum, value));
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    /**
     * Shared TextDisplay appearance and motion.
     *
     * @param viewRange display view range in blocks
     * @param lifetimeTicks total indicator lifetime
     * @param followPeriodTicks ticks between target-follow updates
     * @param height minimum display height above the target's feet
     * @param depth offset toward the viewer
     * @param rise vertical movement over the lifetime
     * @param spread per-hit horizontal and vertical random spread
     * @param scale TextDisplay transformation scale
     * @param seeThrough whether text renders through geometry
     * @param shadow whether text has a shadow
     */
    public record Rendering(
            float viewRange,
            int lifetimeTicks,
            int followPeriodTicks,
            float height,
            float depth,
            float rise,
            float spread,
            float scale,
            boolean seeThrough,
            boolean shadow
    ) {

        /**
         * Validates display bounds.
         */
        public Rendering {
            if (viewRange < 1.0F || viewRange > 128.0F) {
                throw new IllegalArgumentException("viewRange must be between 1 and 128");
            }
            if (lifetimeTicks < 4 || lifetimeTicks > 200) {
                throw new IllegalArgumentException("lifetimeTicks must be between 4 and 200");
            }
            if (followPeriodTicks < 1 || followPeriodTicks > Math.min(20, lifetimeTicks)) {
                throw new IllegalArgumentException(
                        "followPeriodTicks must be between 1 and min(20, lifetimeTicks)"
                );
            }
            requireRange(height, 0.0F, 3.0F, "height");
            requireRange(depth, 0.0F, 4.0F, "depth");
            requireRange(rise, 0.0F, 5.0F, "rise");
            requireRange(spread, 0.0F, 3.0F, "spread");
            requireRange(scale, 0.1F, 5.0F, "scale");
        }

        /**
         * Returns the designed rendering defaults.
         *
         * @return default rendering settings
         */
        public static Rendering defaults() {
            return new Rendering(
                    32.0F,
                    12,
                    4,
                    1.0F,
                    0.5F,
                    0.6F,
                    0.6F,
                    1.0F,
                    false,
                    true
            );
        }

        private static void requireRange(float value, float minimum, float maximum, String name) {
            if (value < minimum || value > maximum) {
                throw new IllegalArgumentException(
                        name + " must be between " + minimum + " and " + maximum
                );
            }
        }
    }
}
