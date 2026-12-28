plugins { id("com.android.application") }

android {
    namespace = "earth.padiahorizon.farmer"
    compileSdk = 36
    buildToolsVersion = "36.1.0"
    defaultConfig { applicationId = "earth.padiahorizon.farmers"; buildConfigField("boolean", "TEAM", "false"); buildConfigField("boolean", "DEMO", "true")   // DEMO: starts at registration every time and remembers nothing, false for real farmers. TEAM = true would open the Padia Horizon pages, which share this code
        minSdk = 24; targetSdk = 36; versionCode = 16; versionName = "0.16"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") } // x86_64 is only for the virtual phone
        externalNativeBuild { cmake { arguments += "-DANDROID_STL=c++_static" } } }
    buildFeatures { buildConfig = true }
    androidResources { noCompress += "onnx" }   // the voice files are read straight from the APK
    ndkVersion = "30.0.16248370"
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "4.4.5" } }
    buildTypes {
        release {
            isMinifyEnabled = true; isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("debug") // test key; a real key is needed before giving it to farmers
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}

dependencies {
    implementation(project(":advisor"))
    implementation("androidx.activity:activity-ktx:1.12.4")
    implementation("androidx.camera:camera-camera2:1.6.2")
    implementation("androidx.camera:camera-lifecycle:1.6.2")
    implementation("androidx.camera:camera-view:1.6.2")
    testImplementation("junit:junit:4.13.2")
}
