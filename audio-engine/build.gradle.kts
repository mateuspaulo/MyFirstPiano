plugins {
  alias(libs.plugins.android.library)
}

android {
  namespace = "com.playfulnotes.myfirstpiano.audio"
  compileSdk = 36

  defaultConfig {
    minSdk = 26
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
  }
}

dependencies {
  implementation(project(":core-music"))
  implementation(libs.androidx.core.ktx)
  testImplementation(libs.junit)
}
