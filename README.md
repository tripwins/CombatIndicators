# CombatIndicators

CombatIndicators is an embeddable Paper API library for private floating damage, enchant, and status indicators.

It is not a server plugin. Shade it into the plugin that uses it; never place the library JAR in the `plugins` directory.

It provides:

- automatic final-damage indicators for melee and projectile hits;
- native critical-hit feedback;
- viewer-only `TextDisplay` rendering;
- configurable position, motion, lifetime, scale, color, and visibility;
- custom enchant, dodge, parry, immunity, or status labels;
- deterministic priority selection when multiple effects trigger on one hit;
- region-thread-safe scheduling for Paper and Folia-compatible runtimes;
- no implementation-specific server dependencies.

## Requirements

- Java 21
- A Paper-compatible 1.21.x runtime
- A host plugin that owns the library lifecycle

## Build

```shell
./gradlew clean build
```

The shaded-library artifact is:

```text
api/build/libs/combat-indicators-api-1.1.0.jar
```

## Shade it into a plugin

Put the API JAR in the host plugin's `libs` directory:

```kotlin
dependencies {
    implementation(files("libs/combat-indicators-api-1.1.0.jar"))
}

tasks.shadowJar {
    relocate(
        "dev.combatindicators",
        "com.example.myplugin.libs.combatindicators"
    )
}
```

Relocation is recommended so two plugins can shade different library versions without class conflicts.

Do not add CombatIndicators to `depend`, `softdepend`, or `loadbefore`. It has no plugin descriptor and is never installed separately.

## Own the lifecycle

```java
public final class ExamplePlugin extends JavaPlugin {

    private CombatIndicators indicators;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        IndicatorSettings settings = IndicatorSettings.from(
                getConfig().getConfigurationSection("combat-indicators")
        );

        indicators = CombatIndicators.create(
                this,
                settings,
                player -> player.hasPermission("example.indicators")
        );
    }

    @Override
    public void onDisable() {
        if (indicators != null) {
            indicators.close();
        }
    }
}
```

The optional viewer predicate belongs to the host plugin. Use the two-argument `create` overload when every player should see indicators.

## Submit an enchant indicator

Submit candidates from a damage-event listener that runs before `MONITOR`:

```java
indicators.submit(
        damageEvent,
        IndicatorCandidate.enchant(
                Component.text("BLEED", NamedTextColor.DARK_RED, TextDecoration.BOLD),
                200
        )
);
```

The highest numeric priority wins. Equal priorities keep the first submission. When no custom candidate wins, the library renders the finalized damage amount.

Use `IndicatorCandidate.visibleWhenCancelled(...)` for dodge, parry, or immunity feedback attached to a cancelled event.

## Display directly

```java
indicators.display(new IndicatorDisplay(
        viewer,
        target,
        Component.text("STUNNED", NamedTextColor.YELLOW, TextDecoration.BOLD)
));
```

The library dispatches entity access through the host plugin's Paper/Folia schedulers.

The `example-plugin` module is a complete minimal host plugin. Its Shadow task
relocates and embeds the library into one normal plugin JAR.

## Reload settings

```java
reloadConfig();
indicators.updateSettings(IndicatorSettings.from(
        getConfig().getConfigurationSection("combat-indicators")
));
```

Example host configuration:

```yaml
combat-indicators:
  enabled: true
  automatic-damage:
    enabled: true
    minimum-damage: 0.0
    color: "#FF5555"
    bold: true
    critical-suffix: "!"
  custom-indicators:
    enabled: true
  render:
    view-range: 32.0
    lifetime-ticks: 12
    follow-period-ticks: 4
    height: 1.0
    depth: 0.5
    rise: 0.6
    spread: 0.6
    scale: 1.0
    see-through: false
    shadow: true
