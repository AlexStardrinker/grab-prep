import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin (no Android) so the matching rules can be unit-tested quickly on any JVM.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
    // Lets tests read the bundled recipe collection (app/src/main/assets/recipes.db).
    testImplementation(libs.sqlite.jdbc)
}

tasks.test {
    testLogging {
        showStandardStreams = true
    }
}
