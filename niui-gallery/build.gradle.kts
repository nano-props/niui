plugins {
    application
}

dependencies {
    implementation(project(":niui"))
}

val galleryMain = "niui.gallery.ComponentGallery"
val nativeAccess = "--enable-native-access=ALL-UNNAMED"
val nativeBinary = layout.buildDirectory.file("native/niui-gallery")

application {
    mainClass = galleryMain
    // AppKit must run on the process's main thread.
    applicationDefaultJvmArgs = listOf("-XstartOnFirstThread", nativeAccess)
}

// Resolve only for native builds. JAVA_HOME may point at a regular JDK.
val nativeImage = providers.provider {
    val homes = sequenceOf("GRAALVM_HOME", "JAVA_HOME")
        .mapNotNull { providers.environmentVariable(it).orNull?.takeIf(String::isNotBlank) }
        .map { File(it, "bin") }
    val path = providers.environmentVariable("PATH").orNull.orEmpty()
        .splitToSequence(File.pathSeparatorChar)
        .filter(String::isNotBlank)
        .map(::File)
    (homes + path).map { File(it, "native-image") }
        .firstOrNull { it.isFile && it.canExecute() }
        ?.canonicalFile
        ?: throw GradleException("native-image not found. Set GRAALVM_HOME or add GraalVM to PATH.")
}

val nativeCompile = tasks.register<Exec>("nativeCompile") {
    group = "native"
    description = "Builds build/native/niui-gallery with GraalVM native-image."
    val runtimeClasspath = sourceSets.main.get().runtimeClasspath
    inputs.files(runtimeClasspath)
    inputs.file(nativeImage).withPathSensitivity(PathSensitivity.ABSOLUTE)
    inputs.property("mainClass", galleryMain)
    outputs.file(nativeBinary)
    doFirst {
        executable = nativeImage.get().absolutePath
    }
    args(
        "-cp", runtimeClasspath.asPath,
        nativeAccess,
        // Downcall handles are created while the image is built, so calls compile to direct
        // native calls instead of going through method handle interpretation.
        "--initialize-at-build-time=niui.mac.Fn",
        "-o", nativeBinary.get().asFile.path,
        galleryMain,
    )
}

tasks.register<Exec>("nativeRun") {
    group = "native"
    description = "Runs the native component gallery."
    dependsOn(nativeCompile)
    executable = nativeBinary.get().asFile.path
}
