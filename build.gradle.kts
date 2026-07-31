plugins {
    base
}

group = "dev.combatindicators"
version = "1.1.0"

allprojects {
    group = rootProject.group
    version = rootProject.version

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
    }
}

tasks.named("build") {
    dependsOn(":api:build")
    dependsOn(":example-plugin:build")
}
