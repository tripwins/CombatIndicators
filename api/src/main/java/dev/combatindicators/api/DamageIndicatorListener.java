package dev.combatindicators.api;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import java.util.Optional;

/**
 * Selects a custom candidate or renders the finalized automatic damage value.
 */
final class DamageIndicatorListener implements Listener {

    private final CombatIndicators indicators;

    DamageIndicatorListener(CombatIndicators indicators) {
        this.indicators = indicators;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDamage(EntityDamageByEntityEvent event) {
        Optional<IndicatorCandidate> submitted = indicators.take(event);
        if (!(event.getEntity() instanceof LivingEntity target)) {
            return;
        }

        Player viewer = resolveViewer(event);
        if (viewer == null
                || viewer.getUniqueId().equals(target.getUniqueId())
                || !indicators.canView(viewer)) {
            return;
        }

        IndicatorSettings settings = indicators.settings();
        if (!settings.enabled()) {
            return;
        }

        Optional<IndicatorCandidate> eligible = submitted.filter(candidate ->
                settings.customIndicatorsEnabled()
                        && (!event.isCancelled() || candidate.showWhenCancelled())
        );
        if (eligible.isPresent()) {
            indicators.displayFromDamageEvent(viewer, target, eligible.get().text());
            return;
        }

        if (event.isCancelled() || !settings.automaticDamageEnabled()) {
            return;
        }

        double damage = event.getFinalDamage();
        if (damage <= 0.0D) {
            damage = event.getDamage();
        }
        if (damage < settings.minimumDamage()) {
            return;
        }

        Component text = DamageText.create(settings, damage, event.isCritical());
        indicators.displayFromDamageEvent(viewer, target, text);
    }

    private static Player resolveViewer(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) {
            return player;
        }
        if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }
}
