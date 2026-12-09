dependencies {
    val velocityVersion = "3.5.0-SNAPSHOT"
    compileOnly("com.velocitypowered:velocity-api:$velocityVersion")
    // Generates velocity-plugin.json from @Plugin.
    annotationProcessor("com.velocitypowered:velocity-api:$velocityVersion")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks.jar {
    archiveFileName.set("PackLayer.jar")
}
