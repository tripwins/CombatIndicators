plugins {
    java
    id("com.gradleup.shadow") version "8.3.5"
}
base {
    archivesName.set("CombatIndicatorsExample")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

dependencies {
    implementation(project(":api"))
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(21)
        options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
    }
    processResources {
        filteringCharset = "UTF-8"
        val properties = mapOf("version" to project.version.toString())
        inputs.properties(properties)
        filesMatching("plugin.yml") {
            expand(properties)
        }
    }
    jar {
        archiveClassifier.set("plain")
    }
    shadowJar {
        archiveClassifier.set("")
        relocate(
            "dev.combatindicators",
            "org.example.indicators.libs.combatindicators"
        )
    }
    build {
        dependsOn(shadowJar)
    }
}
