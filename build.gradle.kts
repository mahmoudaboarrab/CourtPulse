// Top-level build file where you can add configuration options common to all sub-projects/modules.

// AGP 9 يأتي مع Kotlin 2.2.10 مدمج، ونرفعه هنا ليتطابق مع Compose compiler plugin
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin") {
            version { strictly("2.3.10") } // يجب أن يطابق kotlin في gradle/libs.versions.toml
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt.android) apply false
    // ملاحظة: بلجن google-services معلن هنا فقط (apply false).
    // لم يُفعَّل داخل app/build.gradle.kts لأنه يحتاج ملف google-services.json حقيقي
    // وإلا فشل Gradle Sync. فعّله هناك بعد إضافة الملف (راجع التقرير النهائي).
    alias(libs.plugins.google.services) apply false
}
