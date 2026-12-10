plugins {
    // Downloads the JDK the toolchain asks for, if this machine doesn't have it
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "functional-validation"
