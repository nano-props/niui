plugins {
    application
}

val demoMain = "niui.demo.CounterDemo"
val nativeAccess = "--enable-native-access=ALL-UNNAMED"
val nativeBinary = layout.buildDirectory.file("native/niui-demo")

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.encoding = "UTF-8"
}

application {
    mainClass = demoMain
    // AppKit must run on the process's main thread; native images do so by default.
    applicationDefaultJvmArgs = listOf("-XstartOnFirstThread", nativeAccess)
}

// Resolved only when nativeCompile is configured, so the other tasks work without GraalVM.
val nativeImage = providers.environmentVariable("GRAALVM_HOME")
    .orElse(providers.environmentVariable("JAVA_HOME"))
    .map { "$it/bin/native-image" }
    .orElse("native-image")

val nativeCompile = tasks.register<Exec>("nativeCompile") {
    group = "native"
    description = "Builds build/native/niui-demo with GraalVM native-image."
    val jar = tasks.jar.flatMap { it.archiveFile }
    inputs.file(jar)
    outputs.file(nativeBinary)
    executable = nativeImage.get()
    args(
        "-cp", jar.get().asFile.path,
        nativeAccess,
        // Downcall handles are created while the image is built, so calls compile to direct
        // native calls instead of going through method handle interpretation.
        "--initialize-at-build-time=niui.mac.Fn",
        "-o", nativeBinary.get().asFile.path,
        demoMain,
    )
}

tasks.register<Exec>("nativeRun") {
    group = "native"
    description = "Runs the native demo."
    dependsOn(nativeCompile)
    executable = nativeBinary.get().asFile.path
}
