// audio : encodage et décodage Opus des notes vocales (docs/spec/notes-vocales.md § Codec), pour Android et le bureau. Un module
// à part : `core` reste pur et commun (wasm compris) et ne peut pas dépendre d'une bibliothèque JVM ; `ui` n'a pas de partie JVM
// partagée. Cible JVM seule : Android la consomme comme une bibliothèque Java ordinaire (Concentus est du Java pur).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(21)
    jvm()
    sourceSets {
        jvmMain.dependencies {
            api(project(":core"))
            api(libs.kotlinx.coroutines.core)
            implementation(libs.concentus)
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
