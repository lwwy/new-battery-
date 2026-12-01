import com.android.build.api.variant.FilterConfiguration
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

plugins {
  alias(libs.plugins.ksp)
  alias(libs.plugins.android.application)
  alias(libs.plugins.jetbrains.kotlin.android)
  alias(libs.plugins.kotlin.compose.compiler)
  alias(libs.plugins.room)
  alias(libs.plugins.aboutlibraries)
  alias(libs.plugins.kotlinx.serialization)
}

// 每次构建生成唯一序号（精确到秒），保证不同构建的版本号不同，方便排查对照。
// 形如 b20261201183045，一眼可读出构建日期时间。
// 整个构建过程固定为同一值（配置阶段计算一次），保证版本号与运行时日志里的 build 号一致。
// 必须在 android{} 块之前定义：Kotlin 脚本按声明顺序初始化，否则求值时还是 null。
val BUILD_NUMBER: String = SimpleDateFormat("'b'yyyyMMddHHmmss", Locale.US).format(Date())

android {
  namespace = "app.marlboroadvance.mpvex"
  compileSdk = 36

  defaultConfig {
    applicationId = "app.marlboroadvance.mpvex"
    minSdk = 26
    targetSdk = 36
    versionCode = 12
    versionName = "1.2.0"

    vectorDrawables {
      useSupportLibrary = true
    }

    buildConfigField("String", "GIT_SHA", "\"${getCommitSha()}\"")
    buildConfigField("int", "GIT_COUNT", getCommitCount())
    // 构建序号，写入日志便于排查是哪个包
    buildConfigField("String", "BUILD_NUMBER", "\"${getBuildNumber()}\"")
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }

  // 👇👇👇 优化：只打包 64 位架构，剔除冗余 👇👇👇
  splits {
    abi {
      isEnable = true
      reset()
      include("arm64-v8a") // 只保留 64 位
      isUniversalApk = false // 关闭通用包
    }
  }

  buildTypes {
    named("release") {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro",
      )
      ndk {
        debugSymbolLevel = "none" // or 'minimal' if needed for crash reports
      }
    }
    create("preview") {
      initWith(getByName("release"))

      signingConfig = signingConfigs["debug"]
      applicationIdSuffix = ".test123"
      // 版本号带构建序号，保证每次构建唯一，方便排查；同时保留 commit 数辅助定位
      versionNameSuffix = "-${getCommitCount()}-${getBuildNumber()}"
    }
    named("debug") {
      applicationIdSuffix = ".debug"
      versionNameSuffix = "-${getCommitCount()}-${getBuildNumber()}"
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    viewBinding = true
    buildConfig = true
  }
  lint {
    abortOnError = false // Lint 发现错误时不中断构建
    checkReleaseBuilds = false // 打包 Release/Preview 版本时不执行 Lint 检查
  }
  composeCompiler {
    includeSourceInformation = true
  }
  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
      excludes += "META-INF/DEPENDENCIES"
      excludes += "META-INF/LICENSE"
      excludes += "META-INF/LICENSE.txt"
      excludes += "META-INF/LICENSE.md"
      excludes += "META-INF/license.txt"
      excludes += "META-INF/NOTICE"
      excludes += "META-INF/NOTICE.txt"
      excludes += "META-INF/NOTICE.md"
      excludes += "META-INF/notice.txt"
      excludes += "META-INF/ASL2.0"
      excludes += "META-INF/*.kotlin_module"
    }
    jniLibs {
      useLegacyPackaging = true
    }
  }

  // 👇👇👇 优化：版本号映射表只保留 64 位 👇👇👇
  val abiCodes =
    mapOf(
      "arm64-v8a" to 2,
    )

  androidComponents {
    onVariants { variant ->
      variant.outputs.forEach { output ->
        val abi = output.filters.find { it.filterType == FilterConfiguration.FilterType.ABI }?.identifier
        output.versionCode.set((output.versionCode.orNull ?: 0) * 10 + (abiCodes[abi] ?: 0))
      }
    }
  }
  @Suppress("UnstableApiUsage")
  androidResources {
    generateLocaleConfig = true
  }
}

kotlin {
  compilerOptions {
    freeCompilerArgs.addAll(
      "-Xwhen-guards",
      "-Xcontext-parameters",
      "-Xannotation-default-target=param-property",
      "-opt-in=com.google.accompanist.permissions.ExperimentalPermissionsApi",
      "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
    )
    jvmTarget.set(JvmTarget.JVM_17)
  }
}

room {
  schemaDirectory("$projectDir/schemas")
}

dependencies {
  implementation(libs.androidx.activity.compose)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.ui)
  implementation(libs.androidx.ui.graphics)
  implementation(libs.androidx.material3.android)
  implementation(libs.androidx.compose.material)
  implementation(libs.androidx.ui.tooling.preview)
  debugImplementation(libs.androidx.ui.tooling)
  implementation(libs.bundles.compose.navigation3)
  implementation(libs.androidx.appcompat)
  implementation(libs.androidx.compose.constraintlayout)
  implementation(libs.androidx.material3.icons.extended)
  implementation(libs.androidx.compose.animation.graphics)
  implementation(libs.material)
  implementation(libs.mediasession)
  implementation(libs.androidx.preferences.ktx)
  implementation(libs.androidx.documentfile)
  implementation(libs.saveable)

  implementation(libs.mpv.lib)

  implementation(platform(libs.koin.bom))
  implementation(libs.bundles.koin)

  implementation(libs.seeker)
  implementation(libs.compose.prefs)
  implementation(libs.aboutlibraries.compose.m3)

  implementation(libs.accompanist.permissions)

  implementation(libs.room.runtime)
  ksp(libs.room.compiler)
  implementation(libs.room.ktx)

  implementation(libs.kotlinx.immutable.collections)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.okhttp)
  implementation(libs.okhttp.logging)

  implementation(libs.truetype.parser)
  implementation(libs.fsaf)
  implementation(libs.mediainfo.lib)

  // Network protocol libraries
  implementation(libs.smbj) // SMB/CIFS
  implementation(libs.commons.net) // FTP
  implementation(libs.sardine.android) {
    // WebDAV (Android-compatible version using OkHttp)
    // Exclude xpp3 as Android already provides XmlPullParser
    exclude(group = "xpp3", module = "xpp3")
  }
  implementation(libs.nanohttpd) // Local proxy server for streaming
  implementation(libs.lazycolumnscrollbar)
  implementation(libs.reorderable)
}

fun getCommitCount(): String = runCommand("git rev-list --count HEAD") ?: "0"

fun getCommitSha(): String = runCommand("git rev-parse --short HEAD") ?: "unknown"

fun getBuildNumber(): String = BUILD_NUMBER

fun runCommand(command: String): String? =
  try {
    val parts = command.split(' ')
    val process =
      ProcessBuilder(parts)
        .redirectErrorStream(true)
        .start()
    val output =
      process.inputStream
        .bufferedReader()
        .readText()
        .trim()
    process.waitFor()
    output.ifEmpty { null }
  } catch (e: Exception) {
    null
  }
