import com.android.build.api.variant.FilterConfiguration
import com.android.build.api.variant.impl.VariantOutputImpl
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.kotlinCompose)
    id("kotlin-parcelize")
}

android {
    namespace = "com.microbus.announcer"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.microbus.announcer"
        minSdk = 26
        targetSdk = 37
        versionCode = 331
        versionName =
            versionCode.toString().toCharArray().joinToString(".") + "-" + LocalDateTime.now()
                //noinspection WrongGradleMethod
                .format(DateTimeFormatter.ofPattern("yyMMdd-HHmm")) + "-" + if (gradle.startParameter.taskNames.any {
                    it.contains(
                        "Release",
                        ignoreCase = true
                    )
                }) {
                "release"
            } else {
                "debug"
            }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
//                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

        }
    }

//    kotlin {
//        jvmToolchain(11)
//    }

    buildFeatures {
        viewBinding = true
        dataBinding = true
        compose = true
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a")
        }
    }


    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }


    layout.buildDirectory.set(file("C:/AndroidBuilds/Announcer"))

}

androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val outputImpl = output as VariantOutputImpl
            val versionName = android.defaultConfig.versionName ?: "1.0"
            val buildType = variant.buildType ?: "unknown"
            val buildTime: String = SimpleDateFormat("yyMMdd-HHmm", Locale.getDefault()).format(Date())

            // 获取 ABI 过滤信息
            val abi = output.filters.find { it.filterType == FilterConfiguration.FilterType.ABI }
                ?.identifier ?: "universal"

            outputImpl.outputFileName.set("An-${versionName}-${abi}.apk")
        }
    }
}

dependencies {

    implementation(libs.androidx.compose.ui.viewbinding)
    implementation(libs.androidx.core)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.legacy.support.v4)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.compose.ui.text)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.fragment.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.easypermissions)
    implementation(libs.okhttp)
    implementation(libs.recyclerview.fastscroll)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.gson)
    implementation(libs.material)
    implementation(libs.flexible.bottomsheet.material3)
    implementation(libs.reorderable)
    implementation(libs.lazycolumnscrollbar)

    //AMap
    implementation(files("libs/AMap3DMap_11.3.100_AMapSearch_9.8.1_AMapLocation_11.3.101_20260924.jar"))

    // miuix
    implementation(libs.miuix.ui.android)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.icons)

    //exoplayer
    implementation(libs.androidx.media3.exoplayer)

    //liquidglass
    implementation(libs.backdrop)
    implementation(libs.liquidglass)

    // Test
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    // debug
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

}
