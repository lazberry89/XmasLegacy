@file:Suppress("VulnerableLibrariesLocal")

plugins {
    id("java-library")
    id("xyz.jpenilla.run-paper") version "3.0.2"
    id("io.github.goooler.shadow") version "8.1.8"
}

dependencies {
    implementation(project(":common"))
    implementation("redis.clients:jedis:8.0.2")
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    compileOnly("net.kyori:adventure-text-minimessage:4.18.0")
    compileOnly("net.kyori:adventure-api:4.18.0")
    implementation("net.kyori:adventure-text-serializer-legacy:4.18.0")
    compileOnly("org.geysermc.floodgate:api:2.2.5-SNAPSHOT")
    compileOnly("org.geysermc.geyser:api:2.4.2-SNAPSHOT")
    compileOnly("com.sk89q.worldedit:worldedit-bukkit:7.3.0")
    compileOnly("io.th0rgal:oraxen:1.213.0")
    compileOnly("com.frengor:ultimateadvancementapi:2.8.2")
    compileOnly("net.momirealms:custom-crops:3.6.45.1") { isTransitive = false }
    compileOnly("net.luckperms:api:5.5")
    compileOnly("com.github.retrooper:packetevents-spigot:2.12.0")
    compileOnly("io.github.toxicity188:bettermodel-bukkit-api:3.7.0")
    compileOnly("de.maxhenkel.voicechat:voicechat-api:2.6.0")
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    testImplementation("net.luckperms:api:5.5")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

// BetterModel's API is Java 25 bytecode: read it with the Java 25 compiler, but keep writing Java 21.
configurations.compileClasspath {
    attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
}

tasks {
    compileJava {
        javaCompiler = project.javaToolchains.compilerFor { languageVersion = JavaLanguageVersion.of(25) }
        options.release = 21
    }

    test {
        useJUnitPlatform()
    }

    runServer {
        minecraftVersion("1.21.11")
        jvmArgs("-Xms2G", "-Xmx2G")
    }

    shadowJar {
        archiveFileName.set("XmasLegacy.jar")
    }

    build {
        dependsOn(shadowJar)
    }
}