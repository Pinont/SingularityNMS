plugins {
    java
    `maven-publish`
    id("com.gradleup.shadow") version "9.2.2"
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.21"
}

group = "io.github.pinont"
version = "0.1.0-SNAPSHOT"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withSourcesJar()
    withJavadocJar()
}

// MC 26.1+: servers are fully unobfuscated — Mojang-mapped output IS the production artifact.
// (reobfJar no longer exists for 26.x dev bundles and must not be wired into assemble.)
paperweight.reobfArtifactConfiguration = io.papermc.paperweight.userdev.ReobfArtifactConfiguration.MOJANG_PRODUCTION

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

// GitHub Packages: coordinates io.github.pinont:singularitynms:<version>
// CI supplies GITHUB_ACTOR/GITHUB_TOKEN; local runs fall back to -PgithubActor/-PgithubToken
// or a ~/.gradle/gradle.properties entry.
publishing {
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/Pinont/SingularityNMS")
            credentials {
                username = System.getenv("GITHUB_ACTOR") ?: findProperty("githubActor")?.toString()
                password = System.getenv("GITHUB_TOKEN") ?: findProperty("githubToken")?.toString()
            }
        }
    }
    publications {
        create<MavenPublication>("maven") {
            from(components["java"]) // main + sources + javadoc jars (withSourcesJar/withJavadocJar above)
            groupId = project.group.toString()
            artifactId = "singularitynms"
            version = project.version.toString()
        }
    }
}

dependencies {
    // Dev bundle includes paper-api AND mojang-mapped internals — do NOT add paper-api separately.
    paperweight.paperDevBundle("26.2.build.+")

    // Tests run against the real Mojang-mapped server classes from the dev bundle.
    // NOTE: MockBukkit ships no craftbukkit internals and its mojang-mapped classes would
    // clash with the dev bundle's server jar — this is why the suites below are pure-unit.
    // (Re-evaluated 2026-02-06; see commit message.)
    testImplementation(platform("org.junit:junit-bom:5.14.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Probe only — see MockBukkitProbeTest. Disabled by default so test runs stay
    // classpath-clean (MockBukkit's mapped classes conflict with the dev bundle).
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v26.2:4.116.1")
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
    // Forward optional opt-in flags from the CLI into the test JVM:
    //   -Dsingularitynms.headless.enabled=true  -> headless NMS round-trip suite
    //   -Dsingularitynms.mockbukkit.probe=true  -> MockBukkit incompatibility probe
    systemProperty("singularitynms.headless.enabled", System.getProperty("singularitynms.headless.enabled") ?: "false")
    systemProperty("singularitynms.mockbukkit.probe", System.getProperty("singularitynms.mockbukkit.probe") ?: "false")
}
