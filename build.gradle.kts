// Validation functions that return a kotlin-result Result, and the errors they return
import org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.dokka)
    alias(libs.plugins.kover)
}

group = "io.dfox"
version = "0.1.0-SNAPSHOT"

kotlin {
    jvmToolchain(21)
    // A library's public API should be chosen, so everything public says so, with its type
    explicitApi()
    compilerOptions {
        // The return-value checker only warns, so a dropped Result would otherwise still build
        allWarningsAsErrors = true
        freeCompilerArgs.add("-Xreturn-value-checker=full")
    }
    // Keeps a dump of the public API in api/, so a change to it shows up in review, and check fails
    // until the dump is updated with ./gradlew updateKotlinAbi
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
}

// The typed collect functions, one for each number of checks, and their tests
val generateCollectOverloads = tasks.register<GenerateCollectOverloads>("generateCollectOverloads") {
    maxChecks = 20
    mainDirectory = layout.buildDirectory.dir("generated/collect/main")
    testDirectory = layout.buildDirectory.dir("generated/collect/test")
}

kotlin.sourceSets {
    main {
        kotlin.srcDir(generateCollectOverloads.flatMap { it.mainDirectory })
    }
    test {
        kotlin.srcDir(generateCollectOverloads.flatMap { it.testDirectory })
    }
}

dependencies {
    // Every check's signature exposes Result, so users get kotlin-result with the library
    api(libs.kotlin.result)

    testImplementation(kotlin("test"))
    testImplementation(libs.konsist)
    // Gradle runs JUnit 5 through its launcher, which it no longer brings itself
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

kover {
    reports {
        verify {
            // A library this small and pure can test every line, and nearly every branch
            rule("Line coverage") {
                minBound(100)
            }
            rule("Branch coverage") {
                minBound(95, kotlinx.kover.gradle.plugin.dsl.CoverageUnit.BRANCH)
            }
        }
    }
}

dokka {
    moduleName = "functional-validation"
    // A KDoc link that doesn't resolve fails, as a compiler warning does
    dokkaPublications.configureEach {
        failOnWarning = true
    }
    dokkaSourceSets.configureEach {
        // The module's page says what it is and what's in each package
        includes.from("module.md")
        documentedVisibilities(VisibilityModifier.Public, VisibilityModifier.Protected)
        // Every declaration is documented, so one without KDoc fails the API docs
        reportUndocumented = true
        // Dokka leaves out what's under build/generated, which is where the typed collect functions are
        suppressGeneratedFiles = false
        sourceLink {
            localDirectory = layout.projectDirectory.dir("src")
            remoteUrl("https://github.com/dfox/functional-validation/tree/main/src")
            remoteLineSuffix = "#L"
        }
    }
}

// Dokka's link goes through IntelliJ's own server, which only works with the project open there,
// so serveDocs is the way to the site
tasks.named("logLinkDokkaGeneratePublicationHtml") {
    enabled = false
}

// The site's pages load their navigation with fetch, which a browser refuses for a page opened from
// a file, so the site is served, with the web server the JDK comes with
tasks.register<JavaExec>("serveDocs") {
    description = "Builds the API docs and serves them on http://localhost:8000"
    group = "documentation"
    dependsOn(tasks.named("dokkaGenerate"))
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(21) }
    mainModule = "jdk.httpserver"
    val site = layout.buildDirectory.dir("dokka/html")
    argumentProviders.add(CommandLineArgumentProvider { listOf("-d", site.get().asFile.absolutePath, "-p", "8000") })
}
