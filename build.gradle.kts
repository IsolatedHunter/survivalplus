plugins {
    java
    id("xyz.jpenilla.run-paper") version "2.3.1"
}

group = "com.example"
version = "1.0.0-SNAPSHOT"
description = "A starter Paper plugin"

val paperVersion = "1.21.4-R0.1-SNAPSHOT"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperVersion")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(21)
    }

    processResources {
        val props = mapOf("version" to project.version, "description" to project.description)
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") { expand(props) }
    }

    // `./gradlew runServer` starts a local Paper test server with this plugin loaded
    runServer {
        minecraftVersion("1.21.4")
    }
}
