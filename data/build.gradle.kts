plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.pizzeria.data"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // api para que :app también vea las clases de :utils
    api(project(":utils"))
    // api porque el repositorio expone un StateFlow
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
