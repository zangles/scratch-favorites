plugins {
    id("org.jetbrains.kotlin.jvm") version "2.5.0"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "io.github.zangles.scratchfavorites"
version = "1.0.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // Use a local IDE when platformPath is set; otherwise download PhpStorm platformVersion.
        val platformPath = providers.gradleProperty("platformPath").orNull
        if (platformPath != null) {
            local(platformPath)
        } else {
            create("PS", providers.gradleProperty("platformVersion").get())
        }
    }
}

// The 2026.3 platform runs on Java 25.
kotlin {
    jvmToolchain(25)
}

intellijPlatform {
    instrumentCode = false
    buildSearchableOptions = false
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "263"
            untilBuild = provider { null }
        }
        changeNotes = """
            <ul>
                <li>Initial release: global favorites list for scratch files, shared across projects.</li>
            </ul>
        """.trimIndent()
    }
}
