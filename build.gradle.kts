plugins {
    java
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

group = "com.isolatedhunter"
version = "1.0.0"
description = "Homes, teleports and quality-of-life tweaks for survival servers"

// Minecraft 26.3 (Paper). Find newer builds at https://papermc.io/downloads/paper
val minecraftVersion = "26.3"
val paperApiVersion = "26.3.build.262-stable"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperApiVersion")
}

java {
    // Minecraft 26.x requires Java 25
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.compilerArgs.add("-Xlint:deprecation")
        options.release.set(25)
    }

    processResources {
        val props = mapOf("version" to project.version, "description" to project.description)
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") { expand(props) }
    }

    // `./gradlew runServer` starts a local Paper test server with this plugin installed
    runServer {
        minecraftVersion(minecraftVersion)
    }
}
