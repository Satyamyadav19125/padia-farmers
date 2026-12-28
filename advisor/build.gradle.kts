// The agro advisor: the tested engine (Python), the offline voice and the page. Filled by "Agro advisor 0.1/phone/pack.py".
plugins { id("com.android.library"); id("com.chaquo.python") }
android { namespace = "earth.padiahorizon.advisor"; compileSdk = 36; buildToolsVersion = "36.1.0"
    defaultConfig { minSdk = 24; consumerProguardFiles("keep.pro"); ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 } }
chaquopy { defaultConfig { version = "3.11"; listOf("D:/Tools/Python311/tools/python.exe").firstOrNull { file(it).exists() }?.let { buildPython(it) } } }   // 3.11: the newest one that also runs on 32-bit phones
dependencies { implementation(files("libs/sherpa-onnx-2.0.4.jar")) }
