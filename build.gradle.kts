import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.5.0"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "io.github.zangles.scratchfavorites"
version = "1.0.1"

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
    compilerOptions {
        // Don't generate bridges for platform interface default methods
        // (Plugin Verifier reports them as deprecated/experimental API usages).
        jvmDefault.set(JvmDefaultMode.NO_COMPATIBILITY)
    }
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
                <li>1.0.1: Build cleanup, no more deprecated/experimental API warnings from Plugin Verifier.</li>
                <li>1.0.0: Initial release: global favorites list for scratch files, shared across projects.</li>
            </ul>
        """.trimIndent()
    }
}
