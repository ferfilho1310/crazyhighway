plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// IDs reais do AdMob (preencher antes do primeiro release; o build release falha sem eles).
val admobAppId = "ca-app-pub-2528240545678093~8082277099"
val admobInterstitialId = "ca-app-pub-2528240545678093/7913921985"
val admobRewardedId = "ca-app-pub-2528240545678093/7778190611"

// IDs de teste do Google (usados no debug).
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testInterstitialId = "ca-app-pub-3940256099942544/1033173712"
val testRewardedId = "ca-app-pub-3940256099942544/5224354917"

android {
    namespace = "com.games.crazyhighway"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.games.crazyhighway"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = testAdmobAppId
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$testInterstitialId\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$testRewardedId\"")
        }
        release {
            manifestPlaceholders["admobAppId"] = admobAppId
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$admobInterstitialId\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$admobRewardedId\"")
            // Sem packageScope: otimizar só androidx/kotlin quebra bibliotecas de fora (AdMob/UMP)
            // e o app fecha no release. Regras de reflexão em src/main/keepRules/rules.keep.
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:game"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
// Impede gerar o release sem os IDs reais do AdMob (compatível com configuration cache).
val checkAdMobIds = tasks.register("checkAdMobIds") {
    inputs.property("admobIdsMissing", admobAppId.isBlank() || admobInterstitialId.isBlank() || admobRewardedId.isBlank())
    doLast {
        if (inputs.properties["admobIdsMissing"] == true) {
            throw GradleException("Preencha admobAppId, admobInterstitialId e admobRewardedId no app/build.gradle.kts")
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(checkAdMobIds) }
