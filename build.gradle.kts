import net.ltgt.gradle.errorprone.errorprone

plugins {
    java
    application

    id("org.openjfx.javafxplugin") version "0.1.0"
    id("net.ltgt.errorprone") version "5.2.0"
    id("com.diffplug.spotless") version "8.12.0"
}

group = "com.nikipo"
// The version of the app, used everywhere. docs/releasing.md explains when to raise which part.
version = "1.0.0"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

application {
    mainClass.set("com.nikipo.widgetoverlay.Main")
}

javafx {
    // Not every version exists for Linux on ARM.
    version = "21.0.11"
    modules = listOf("javafx.controls", "javafx.fxml")
}

// ============================
// Dependencies
// ============================

val javacvVersion = "1.5.12"
val ffmpegVersion = "7.1.1-$javacvVersion"

/** The native libraries of this computer only. All platforms together would add several hundred megabytes. */
val nativePlatform = run {
    val system = System.getProperty("os.name").lowercase()
    val arm = System.getProperty("os.arch") in listOf("aarch64", "arm64")
    when {
        "windows" in system -> "windows-x86_64"
        "mac" in system -> if (arm) "macosx-arm64" else "macosx-x86_64"
        else -> if (arm) "linux-arm64" else "linux-x86_64"
    }
}

dependencies {
    // Video. The app only uses the FFmpeg part of JavaCV, so its other libraries are left out.
    implementation("org.bytedeco:javacv:$javacvVersion") { isTransitive = false }
    implementation("org.bytedeco:javacpp:$javacvVersion")
    implementation("org.bytedeco:ffmpeg:$ffmpegVersion")
    runtimeOnly("org.bytedeco:javacpp:$javacvVersion:$nativePlatform")
    // With the x264 and x265 encoders. They are GPL, like this project.
    runtimeOnly("org.bytedeco:ffmpeg:$ffmpegVersion:$nativePlatform-gpl")

    // Project files and telemetry logs
    implementation("com.fasterxml.jackson.core:jackson-databind:2.23.1")
    implementation("org.apache.commons:commons-csv:1.14.1")

    // Logging
    implementation("org.slf4j:slf4j-api:2.0.20")
    runtimeOnly("ch.qos.logback:logback-classic:1.6.10")

    // Tests and code checks
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("com.tngtech.archunit:archunit:1.5.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    errorprone("com.google.errorprone:error_prone_core:2.54.0")
}

// ============================
// Build and checks
// ============================

tasks.processResources {
    val values = mapOf("version" to version)
    inputs.properties(values)
    filesMatching("version.properties") { expand(values) }
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-Xmaxwarns", "1000"))
    // docs/code-checks.md explains why these are off.
    options.errorprone {
        disable("ReferenceEquality", "OperatorPrecedence", "MissingSummary", "ImmutableEnumChecker")
        option("UnusedMethod:ExemptingMethodAnnotations", "javafx.fxml.FXML")
    }
}

tasks.test {
    useJUnitPlatform()
    // The published widgets are tested too.
    inputs.dir("widgets")
}

spotless {
    java {
        eclipse("4.35").configFile("config/formatter.properties")
        removeUnusedImports()
    }
}

// ============================
// Installers
// ============================

/** What the app needs from Java and JavaFX. Everything else is left out of the installer. */
val javaModules = listOf(
    "java.desktop", "java.logging", "java.naming", "java.prefs", "java.sql", "java.xml", "jdk.unsupported",
    // Encryption that GitHub requires. Without it, looking for updates fails in the installed app only.
    "jdk.crypto.ec",
    "javafx.controls", "javafx.fxml",
)

val installerFiles = tasks.register<Sync>("installerFiles") {
    description = "Collects the libraries for the installer."
    into(layout.buildDirectory.dir("installer-files"))
    val isJavaFx = { name: String -> name.startsWith("javafx-") }
    into("app") {
        from(tasks.jar, configurations.runtimeClasspath)
        exclude { isJavaFx(it.name) }
    }
    into("modules") {
        // Only the files with the native libraries; the others are empty.
        from(configurations.runtimeClasspath)
        include { isJavaFx(it.name) && it.name.count { char -> char == '-' } > 2 }
    }
}

tasks.register<Exec>("installer") {
    group = "distribution"
    description = "Builds the installer for this operating system: deb, exe or dmg."
    dependsOn(installerFiles)

    val files = layout.buildDirectory.dir("installer-files").get().asFile
    val target = layout.buildDirectory.dir("installer").get().asFile
    val assets = file("src/packaging")
    val launcher = javaToolchains.launcherFor(java.toolchain)
    val windows = nativePlatform.startsWith("windows")
    val mac = nativePlatform.startsWith("macosx")
    // "-PinstallerType=app-image" builds a folder that runs without being installed.
    val type = providers.gradleProperty("installerType").getOrElse(if (windows) "exe" else if (mac) "dmg" else "deb")

    inputs.dir(files)
    inputs.dir(assets)
    outputs.dir(target)
    doFirst { target.deleteRecursively() }

    executable = launcher.get().metadata.installationPath.file("bin/jpackage").asFile.path
    args(
        "--type", type,
        "--dest", target,
        "--name", if (windows || mac) "Widget Overlay" else "widget-overlay",
        "--app-version", version,
        "--vendor", "nikipo",
        "--description", "Shows ArduPilot telemetry on flight videos",
        "--icon", assets.resolve(if (windows) "icon.ico" else if (mac) "icon.icns" else "icon.png"),
        "--input", files.resolve("app"),
        "--main-jar", tasks.jar.get().archiveFileName.get(),
        "--main-class", application.mainClass.get(),
        "--module-path", files.resolve("modules"),
        "--add-modules", javaModules.joinToString(","),
    )
    if (type != "app-image") {
        val arm = nativePlatform.endsWith("arm64")
        args("--license-file", file("LICENSE"))
        when {
            // With the same id, a newer version replaces the installed one. Never change it.
            windows -> args("--win-upgrade-uuid", "e1c05d4f-5865-4eb3-9bac-397386f30cc1", "--win-per-user-install",
                "--win-dir-chooser", "--win-menu", "--win-shortcut-prompt")
            mac -> args("--mac-package-identifier", "com.nikipo.widgetoverlay")
            // jpackage does not notice the libraries that JavaFX and FFmpeg load later, so they are listed here.
            else -> args("--linux-shortcut", "--linux-app-category", "video", "--linux-menu-group", "AudioVideo;Video",
                "--linux-package-deps", "libgtk-3-0, libgl1, libxxf86vm1, libxtst6, libpulse0, libdrm2, libxcb-shm0"
                    // FFmpeg for ARM does not bring these.
                    + if (arm) ", libva2, libva-drm2" else "",
                "--resource-dir", assets.resolve("linux"))
        }
        // jpackage names the files differently on each system. Inside, the .deb still says amd64, as Debian requires.
        val system = if (mac) (if (arm) "mac-apple-silicon" else "mac-intel") else if (arm) "arm64" else "x64"
        val name = "Widget-Overlay-$version-$system"
        doLast {
            val made = target.listFiles()!!.single()
            val named = target.resolve("$name.${made.extension}")
            if (!made.renameTo(named)) throw GradleException("Cannot rename $made to $named")
        }
    }
}
