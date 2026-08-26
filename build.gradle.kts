plugins {
    java
    `maven-publish`
    id("com.gradleup.shadow") version "9.2.2"
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.21"
}

group = "com.github.pinont"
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

// GitHub Packages: coordinates com.github.pinont:singularitynms:<version>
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
}
