plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.rolesencia.diceroller"
    compileSdk {
        version = release(37)
    }

    // Idioma por app (Android 13+): Ajustes → Apps → Dado Dice → Idioma. Lista los values-xx que hay;
    // el idioma de `values/` lo dice res/resources.properties (español).
    androidResources {
        generateLocaleConfig = true
    }

    defaultConfig {
        applicationId = "com.rolesencia.diceroller"
        minSdk = 24
        targetSdk = 37
        versionCode = 12
        versionName = "1.0"
        // Tope de dados en la mesa. Solo la copia de medición lo sube, para medir con 100 (19/12).
        buildConfigField("int", "TOPE_DADOS", "30")
        // "Simular Pro" de Ajustes: solo en las copias de prueba (debug y medición), nunca en la de Play.
        buildConfigField("boolean", "PRUEBAS", "false")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        // Paquete propio para debug (29/11): la versión de Play y la de desarrollo conviven en el mismo
        // teléfono, cada una con sus datos, y probar por cable no obliga a desinstalar la de Play.
        // La compra real no funciona en debug (el producto está en el paquete de Play): para eso, "Simular Pro".
        debug {
            buildConfigField("boolean", "PRUEBAS", "true")
            applicationIdSuffix = ".debug"
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
        // Copia de medición (19/12): optimizada como la de Play, con su propio paquete y la llave de debug,
        // para medir la mesa en el teléfono sin tocar la de Play. Permite hasta 100 dados. Nunca se sube a Play.
        create("medicion") {
            initWith(getByName("release"))
            applicationIdSuffix = ".medicion"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            buildConfigField("int", "TOPE_DADOS", "100")
            buildConfigField("boolean", "PRUEBAS", "true")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
    buildFeatures {
        compose = true
        // BuildConfig.DEBUG: el interruptor "Simular Pro" existe solo en debug (dd-4, hasta Billing).
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.palette)
    // dd-3: Play Billing para la compra única pro_unlock
    implementation(libs.android.billing.ktx)
    // SkinV2: lee las fichas del Laboratorio de dados (assets/skins/*.json)
    implementation(libs.kotlinx.serialization.json)

    // --- Fase 2: mesa 3D. Se activan al implementar MotorFisicoJolt y MesaDados3D ---
    // implementation(libs.sceneview)
    // implementation(libs.jolt.jni.android)

    testImplementation(libs.junit)
    // TextosCortadosTest: solo para pruebas, no entra en la app.
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}