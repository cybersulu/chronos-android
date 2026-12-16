import com.android.build.api.artifact.MultipleArtifact
import com.android.build.api.artifact.SingleArtifact
import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.cybersulu.chronos"
    minSdk = 24
    targetSdk = 36
    versionCode = 9
    versionName = "9.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      ndk {
        debugSymbolLevel = "FULL"
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug { signingConfig = signingConfigs.getByName("debugConfig") }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

/**
 * Emits `<abi>/<lib>.so.sym` symbol-table/unwind files for pre-stripped third-party AAR native
 * libraries (such as Jetpack Compose's `libandroidx.graphics.path.so`).
 *
 * Google publishes `libandroidx.graphics.path.so` pre-stripped of `.symtab` and `.debug_*`
 * sections, which causes AGP's `extractReleaseNativeDebugMetadata` task to skip it and leave
 * `BUNDLE-METADATA/com.android.tools.build.debugsymbols/` empty in the `.aab`—triggering Google
 * Play Console's missing native debug symbols warning. Preserving the ELF `.note.gnu.build-id`,
 * `.dynsym`, and `.eh_frame`/`.ARM.exidx` unwind tables as `.so.sym` satisfies Play Console symbol
 * verification while avoiding collisions with any unstripped NDK libraries.
 */
@DisableCachingByDefault(because = "Copies tiny pre-stripped native libraries into symbol metadata")
abstract class GeneratePreStrippedNativeSymbolTablesTask : DefaultTask() {

  @get:InputDirectory
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val mergedNativeLibsDir: DirectoryProperty

  @get:OutputDirectory
  abstract val outputDir: DirectoryProperty

  @TaskAction
  fun generate() {
    val outRoot = outputDir.get().asFile
    outRoot.deleteRecursively()
    outRoot.mkdirs()

    val inRoot = mergedNativeLibsDir.get().asFile
    if (!inRoot.exists()) return

    inRoot
      .walkTopDown()
      .filter { it.isFile && it.name.endsWith(".so", ignoreCase = true) }
      .forEach { soFile ->
        if (isPreStrippedElf(soFile)) {
          val abi = soFile.parentFile.name
          val abiDir = File(outRoot, abi).apply { mkdirs() }
          soFile.copyTo(File(abiDir, "${soFile.name}.sym"), overwrite = true)
        }
      }
  }

  private fun isPreStrippedElf(soFile: File): Boolean {
    val bytes = soFile.readBytes()
    if (bytes.size < 64) return false
    if (
      bytes[0] != 0x7F.toByte() ||
        bytes[1] != 'E'.code.toByte() ||
        bytes[2] != 'L'.code.toByte() ||
        bytes[3] != 'F'.code.toByte()
    ) {
      return false
    }

    val eiClass = bytes[4].toInt() and 0xFF
    val eiData = bytes[5].toInt() and 0xFF
    val byteOrder =
      when (eiData) {
        1 -> ByteOrder.LITTLE_ENDIAN
        2 -> ByteOrder.BIG_ENDIAN
        else -> return false
      }
    val buf = ByteBuffer.wrap(bytes).order(byteOrder)

    val eShoff: Long
    val eShentsize: Int
    val eShnum: Int
    val eShstrndx: Int
    when (eiClass) {
      1 -> {
        eShoff = buf.getInt(32).toLong() and 0xFFFFFFFFL
        eShentsize = buf.getShort(46).toInt() and 0xFFFF
        eShnum = buf.getShort(48).toInt() and 0xFFFF
        eShstrndx = buf.getShort(50).toInt() and 0xFFFF
      }
      2 -> {
        eShoff = buf.getLong(40)
        eShentsize = buf.getShort(58).toInt() and 0xFFFF
        eShnum = buf.getShort(60).toInt() and 0xFFFF
        eShstrndx = buf.getShort(62).toInt() and 0xFFFF
      }
      else -> return false
    }

    if (eShoff <= 0L || eShentsize <= 0 || eShnum <= 0 || eShstrndx >= eShnum) {
      return true
    }
    if (eShoff + eShnum.toLong() * eShentsize > bytes.size) {
      return false
    }

    val strHdrPos = (eShoff + eShstrndx.toLong() * eShentsize).toInt()
    val shstrOff: Long
    val shstrSize: Long
    if (eiClass == 2) {
      shstrOff = buf.getLong(strHdrPos + 24)
      shstrSize = buf.getLong(strHdrPos + 32)
    } else {
      shstrOff = buf.getInt(strHdrPos + 16).toLong() and 0xFFFFFFFFL
      shstrSize = buf.getInt(strHdrPos + 20).toLong() and 0xFFFFFFFFL
    }
    if (shstrOff < 0L || shstrSize < 0L || shstrOff + shstrSize > bytes.size) {
      return false
    }

    for (i in 0 until eShnum) {
      val shPos = (eShoff + i.toLong() * eShentsize).toInt()
      val nameOffset = buf.getInt(shPos).toLong() and 0xFFFFFFFFL
      if (nameOffset >= shstrSize) continue
      val start = (shstrOff + nameOffset).toInt()
      var end = start
      val limit = (shstrOff + shstrSize).toInt()
      while (end < limit && bytes[end] != 0.toByte()) {
        end++
      }
      val sectionName = String(bytes, start, end - start, Charsets.US_ASCII)
      if (
        sectionName == ".symtab" ||
          sectionName.startsWith(".debug_") ||
          sectionName.startsWith(".zdebug_")
      ) {
        return false
      }
    }
    return true
  }
}

androidComponents {
  onVariants(selector().withBuildType("release")) { variant ->
    val taskName =
      "generate${variant.name.replaceFirstChar { it.uppercase() }}PreStrippedNativeSymbols"
    val preStrippedSymbolsTask =
      tasks.register(taskName, GeneratePreStrippedNativeSymbolTablesTask::class.java) {
        mergedNativeLibsDir.set(variant.artifacts.get(SingleArtifact.MERGED_NATIVE_LIBS))
      }
    variant.artifacts
      .use(preStrippedSymbolsTask)
      .wiredWith(GeneratePreStrippedNativeSymbolTablesTask::outputDir)
      .toAppendTo(MultipleArtifact.NATIVE_DEBUG_METADATA)
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
