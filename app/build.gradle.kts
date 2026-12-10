plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

// مصدر البيانات: true = FakeBackend (بيانات وهمية جوه التطبيق)، false = RemoteBackend (Retrofit → Laravel).
// ممكن تغيّره من سطر الأوامر من غير ما تعدّل أي ملف:  ./gradlew installDebug -PuseFakeBackend=false
val useFakeBackend: Boolean = (project.findProperty("useFakeBackend")?.toString() ?: "true").toBoolean()
// عنوان الـ API (لازم ينتهي بـ /). على الموبايل الحقيقي: adb reverse tcp:8000 tcp:8000
val apiBaseUrl: String = project.findProperty("apiBaseUrl")?.toString() ?: "http://localhost:8000/"

android {
    namespace = "com.courtpulse.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.courtpulse.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        buildConfigField("boolean", "USE_FAKE_BACKEND", useFakeBackend.toString())
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        // FCM auto-init مقفول في وضع الـ Fake (مفيش سيرفر يستقبل التوكن الحقيقي).
        manifestPlaceholders["fcmAutoInit"] = (!useFakeBackend).toString()
    }

    // إجبار النظام على إنتاج APK واحد شامل
    splits {
        abi {
            isEnable = false
            reset()
            include("x86", "x86_64", "armeabi-v7a", "arm64-v8a")
            isUniversalApk = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // Firebase: Messaging (FCM) بس. Firestore / Storage / Auth اتشالوا — الباك اند بقى REST (Laravel).
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.play.services)

    // Remote backend (Retrofit + Gson). Gson كمان بيستخدمه FakeBackend لحفظ البيانات الوهمية في ملف.
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.coil.compose)
}

// FCM اختياري: لو app/google-services.json موجود يتطبق الـ plugin، ولو مش موجود التطبيق بيشتغل عادي
// (FcmTokenSync بيتأكد إن FirebaseApp متهيأ قبل أي استدعاء، وإلا بيتخطى بهدوء).
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
} else {
    logger.lifecycle("INFO: app/google-services.json مش موجود — FCM هيتعطل بهدوء، وباقي التطبيق شغال عادي.")
}
