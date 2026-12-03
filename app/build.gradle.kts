plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
}

val dataJudApiKey = providers.gradleProperty("DATAJUD_API_KEY")
    .orElse("")
    .get()
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")

// Identifica o app no endpoint de registro de push. Não é segredo de verdade —
// vai dentro do APK e é extraível —, serve para cortar abuso casual do endpoint.
// Vazia enquanto o servidor não existir; o registro só liga com o flag do
// Remote Config `push_diario_enabled`.
val pushAppKey = providers.gradleProperty("PUSH_APP_KEY")
    .orElse("")
    .get()
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")
// Segredo compartilhado do registro de ciência na API CalendárioForense
// (`POST /v1/aceites`, `POST /v1/confirmacoes`). Identifica o app, não o
// usuário: vai dentro do APK e é extraível, e serve para cortar abuso casual
// do endpoint — não é autenticação. Próprio deste serviço, nunca o do push:
// serviço diferente, chave diferente.
//
// Vazia numa build sem a propriedade: a fila de registros acumula em vez de
// perder o aceite, e nada é enviado até a chave existir.
val calendarioForenseAppToken = providers.gradleProperty("CALENDARIO_FORENSE_APP_TOKEN")
    .orElse("")
    .get()
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")

val releaseStoreFile = providers.gradleProperty("RELEASE_STORE_FILE").orNull
    ?.let(::file)
    ?.takeIf { it.exists() }
val releaseStorePassword = providers.gradleProperty("RELEASE_STORE_PASSWORD").orElse("").get()
val releaseKeyAlias = providers.gradleProperty("RELEASE_KEY_ALIAS").orElse("").get()
val releaseKeyPassword = providers.gradleProperty("RELEASE_KEY_PASSWORD").orElse("").get()

android {
    namespace = "com.obiterjus"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    signingConfigs {
        // Só existe quando RELEASE_STORE_FILE aponta para um keystore presente na máquina.
        // Sem ele, o release sai sem assinatura em vez de quebrar o build.
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    defaultConfig {
        applicationId = "com.obiterjus"
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "0.0005"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "DATAJUD_API_KEY", "\"$dataJudApiKey\"")
        buildConfigField("String", "PUSH_APP_KEY", "\"$pushAppKey\"")
        buildConfigField(
            "String",
            "CALENDARIO_FORENSE_APP_TOKEN",
            "\"$calendarioForenseAppToken\"",
        )
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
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

kotlin {
    jvmToolchain(11)
}

// Sem keystore o release saía sem assinatura em silêncio. Continua sendo válido
// montar o projeto sem as credenciais; o que não pode é empacotar para publicação.
val temAssinaturaDeRelease = releaseStoreFile != null
tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }.configureEach {
    // O valor precisa virar um local aqui: uma leitura direta de `temAssinaturaDeRelease`
    // dentro do doFirst captura o objeto do script, que o configuration cache nao serializa
    // e o bundleRelease terminava em FAILURE mesmo depois de assinar o .aab.
    val assinado = temAssinaturaDeRelease
    doFirst {
        check(assinado) {
            "Release sem assinatura: defina RELEASE_STORE_FILE, RELEASE_STORE_PASSWORD, " +
                "RELEASE_KEY_ALIAS e RELEASE_KEY_PASSWORD em ~/.gradle/gradle.properties."
        }
    }
}

ksp {
    arg("room.incremental", "true")
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.sqlcipher.android)
    implementation(libs.androidx.sqlite)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.koin.androidx.workmanager)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.config)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging)
    implementation(libs.play.services.auth)
    implementation(libs.googleid)
    ksp(libs.androidx.room.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
