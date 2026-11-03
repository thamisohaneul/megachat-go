// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.kotlin.serialization) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.google.services) apply false
}

// Guard against KSP1 IntelliJ MockApplication disposal race on AWT-EventQueue-0
// when running in-process inside the Gradle daemon.
runCatching {
  val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
  val safeHandler = Thread.UncaughtExceptionHandler { thread, throwable ->
    val isBenignKspAwtNpe =
      thread.name.startsWith("AWT-EventQueue") &&
        throwable is NullPointerException &&
        throwable.stackTrace.any { element ->
          element.className.startsWith("ksp.com.intellij.") ||
            element.className.contains("BinaryFileTypeDecompilers") ||
            element.className.contains("FileDocumentManager")
        }
    if (!isBenignKspAwtNpe) {
      previousHandler?.uncaughtException(thread, throwable)
    }
  }
  Thread.setDefaultUncaughtExceptionHandler(safeHandler)
  Thread.getAllStackTraces().keys
    .filter { it.name.startsWith("AWT-EventQueue") }
    .forEach { it.uncaughtExceptionHandler = safeHandler }
}

