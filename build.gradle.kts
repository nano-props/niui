plugins {
    base
}

val publicationGroup = "io.github.cbdyzj"
val releaseVersion = "0.0.2"
val stagingDirectory = layout.buildDirectory.dir("staging")
val modules = mapOf(
    ":niui" to "An immediate-mode Java UI library for macOS on Apple silicon.",
    ":niui-icons" to "The niui line icons as dependency-free Java geometry.",
)

subprojects {
    tasks.withType<JavaCompile>().configureEach {
        options.release = 25
        options.encoding = "UTF-8"
    }
}

configure(modules.keys.map { project(it) }) {
    apply(plugin = "java-library")
    apply(plugin = "maven-publish")
    apply(plugin = "signing")

    group = publicationGroup
    version = releaseVersion

    extensions.configure<JavaPluginExtension> {
        withSourcesJar()
        withJavadocJar()
    }

    repositories {
        mavenCentral()
    }

    tasks.withType<Jar>().configureEach {
        from(rootProject.file("LICENSE")) { into("META-INF") }
        from(rootProject.file("licenses/cpui")) { into("META-INF/licenses/cpui") }
    }

    val publication = extensions.getByType<PublishingExtension>().publications.create<MavenPublication>("library") {
        from(components["java"])
        pom {
            name = project.name
            description = modules.getValue(project.path)
            url = "https://github.com/nano-props/niui"
            licenses {
                license {
                    name = "The Apache License, Version 2.0"
                    url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
                }
            }
            developers {
                developer {
                    id = "cbdyzj"
                    name = "cbdyzj"
                    url = "https://github.com/cbdyzj"
                }
            }
            scm {
                connection = "scm:git:https://github.com/nano-props/niui.git"
                developerConnection = "scm:git:ssh://git@github.com/nano-props/niui.git"
                url = "https://github.com/nano-props/niui"
            }
        }
    }
    extensions.configure<PublishingExtension> {
        repositories {
            maven {
                name = "staging"
                url = uri(stagingDirectory.get().asFile)
            }
        }
    }
    extensions.configure<SigningExtension> {
        useGpgCmd()
        sign(publication)
    }

    tasks.withType<Sign>().configureEach {
        onlyIf { gradle.taskGraph.hasTask(project.path + ":publishLibraryPublicationToStagingRepository") }
    }
}

tasks.named<Delete>("clean") {
    dependsOn(modules.keys.map { "$it:clean" })
}

tasks.register<Zip>("centralBundle") {
    dependsOn(modules.keys.map { "$it:publishLibraryPublicationToStagingRepository" })
    from(stagingDirectory) {
        for (module in modules.keys) {
            include("${publicationGroup.replace('.', '/')}/${module.removePrefix(":")}/$releaseVersion/**")
        }
    }
    archiveFileName = "niui-$releaseVersion-central.zip"
    destinationDirectory = layout.buildDirectory.dir("distributions")
}
