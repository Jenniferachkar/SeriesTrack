// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // ajouté pr les routes @Serializable (cf sujet etape 2)
    alias(libs.plugins.kotlin.serialization) apply false
    // bonus Hilt (+ ksp qui genere le code de Hilt a la compil)
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
}
