plugins {
    id("io.github.goooler.shadow") version "8.1.8"
}

dependencies {
    // Shaded, not compileOnly: the bootstrapper runs before XmasLegacy loads, so common must ship in this jar.
    implementation(project(":common"))
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks {
    shadowJar {
        archiveFileName.set("XmasEnchants.jar")
    }

    build {
        dependsOn(shadowJar)
    }

    val pluginVersion = project.version.toString()
    processResources {
        filesMatching("paper-plugin.yml") {
            expand(mapOf("version" to pluginVersion))
        }
    }
}
