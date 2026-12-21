// Kairos 3 : réécriture Kotlin Multiplatform (voir docs/plan-v3-kotlin.md et
// docs/spec/architecture.md). Projet Gradle autonome, dans le sous-dossier
// kmp/ du dépôt pendant la transition.
rootProject.name = "kairos"

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

include(":core", ":data", ":ui", ":audio", ":androidApp", ":desktopApp", ":webApp")

// Modules Kotlin partagés de la suite [wip] (jours fériés et jours ouvrés), compilés depuis le sous-module `wip`
// comme build inclus : rien n'est publié (docs/spec/jours-feries.md § Module partagé, décision 0006 de SKOHscripts/wip).
if (!file("../wip/kotlin/settings.gradle.kts").exists()) {
    throw GradleException("Le sous-module wip est vide : lancer « git submodule update --init » à la racine du dépôt.")
}
includeBuild("../wip/kotlin")
