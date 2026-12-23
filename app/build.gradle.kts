import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
}
android {
    namespace = "com.freaky.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.freaky.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Firebase: contas persistentes, perfis, feed social e armazenamento de imagens.
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")
    debugImplementation("androidx.compose.ui:ui-tooling")
}


// Generate the launcher photo resource from the committed Base64 source asset.
val generateLauncherPhoto by tasks.registering {
    val encoded = layout.projectDirectory.file("src/main/icon/freaky-icon.jpg.b64")
    val output = layout.projectDirectory.file("src/main/res/drawable-nodpi/ic_launcher_photo.jpg")
    inputs.file(encoded)
    outputs.file(output)
    doLast {
        output.asFile.parentFile.mkdirs()
        output.asFile.writeBytes(Base64.getDecoder().decode(encoded.asFile.readText().trim()))
    }
}
tasks.named("preBuild").configure { dependsOn(generateLauncherPhoto) }
