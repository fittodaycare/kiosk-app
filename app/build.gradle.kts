plugins {
  alias(libs.plugins.android.application)
}

android {
  namespace = "com.fittodaycare.kiosk"
  compileSdk {
    version = release(36)
  }

  defaultConfig {
    applicationId = "com.fittodaycare.kiosk"
    minSdk = 26
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  buildTypes {
    debug {
      resValue("bool", "http_log_enabled", "true")
    }
    release {
      resValue("bool", "http_log_enabled", "false")

      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
}

dependencies {
  implementation(libs.appcompat)
  implementation(libs.material)
  implementation(libs.activity)
  implementation(libs.constraintlayout)
  implementation(libs.retrofit)
  implementation(libs.converter.moshi)
  implementation(libs.logging.interceptor)
  implementation(libs.glide)
  implementation(libs.moshi.adapters)
  implementation(libs.view)
  implementation(files("libs/Sewoo_Android_210421.jar"))

  annotationProcessor(libs.compiler)
  testImplementation(libs.junit)
  androidTestImplementation(libs.ext.junit)
  androidTestImplementation(libs.espresso.core)
}