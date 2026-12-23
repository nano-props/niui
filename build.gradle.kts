plugins {
    application
}

val demoMain = "niui.demo.CounterDemo"
val nativeAccess = "--enable-native-access=ALL-UNNAMED"

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.encoding = "UTF-8"
}

application {
    mainClass = demoMain
    // AppKit must run on the process's main thread; native images do so by default.
    applicationDefaultJvmArgs = listOf("-XstartOnFirstThread", nativeAccess)
}

// Resolved only when native-image runs, so the other tasks work without GraalVM.
val nativeImage = providers.environmentVariable("GRAALVM_HOME")
    .orElse(providers.environmentVariable("JAVA_HOME"))
    .map { "$it/bin/native-image" }

val nativeCompile = tasks.register<Exec>("nativeCompile") {
    group = "native"
    description = "Builds build/native/niui-demo with GraalVM native-image."
    dependsOn(tasks.jar)
    val jar = tasks.jar.flatMap { it.archiveFile }
    inputs.file(jar)
    outputs.file(layout.buildDirectory.file("native/niui-demo"))
    doFirst {
        val tool = nativeImage.orNull
        check(tool != null && File(tool).canExecute()) {
            "native-image not found: set GRAALVM_HOME or JAVA_HOME to a GraalVM installation"
        }
        executable = tool
        layout.buildDirectory.dir("native").get().asFile.mkdirs()
    }
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(
            "-cp", jar.get().asFile.absolutePath,
            nativeAccess,
            // Downcall handles are created while the image is built, so calls compile to direct
            // native calls instead of going through method handle interpretation.
            "--initialize-at-build-time=niui.mac.Fn",
            "-o", layout.buildDirectory.file("native/niui-demo").get().asFile.absolutePath,
            demoMain,
        )
    })
}

tasks.register<Exec>("nativeRun") {
    group = "native"
    description = "Runs the native demo."
    dependsOn(nativeCompile)
    executable = layout.buildDirectory.file("native/niui-demo").get().asFile.absolutePath
}
