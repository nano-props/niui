plugins {
    `java-library`
    `maven-publish`
    signing
}

group = "io.github.cbdyzj"
version = "0.0.1"

java {
    withSourcesJar()
    withJavadocJar()
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

tasks.withType<Jar>().configureEach {
    from(rootProject.file("LICENSE")) { into("META-INF") }
    from(rootProject.file("licenses/cpui")) { into("META-INF/licenses/cpui") }
}

val stagingDirectory = layout.buildDirectory.dir("staging")

publishing {
    publications {
        create<MavenPublication>("niui") {
            from(components["java"])
            pom {
                name = "niui"
                description = "An immediate-mode Java UI library for macOS on Apple silicon."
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
    }
    repositories {
        maven {
            url = uri(stagingDirectory)
        }
    }
}

signing {
    useGpgCmd()
    sign(publishing.publications["niui"])
}

val publishToStaging = tasks.named("publishNiuiPublicationToMavenRepository")

tasks.withType<Sign>().configureEach {
    onlyIf { gradle.taskGraph.hasTask(publishToStaging.get()) }
}

tasks.register<Zip>("centralBundle") {
    dependsOn(publishToStaging)
    from(stagingDirectory) {
        include("${project.group.toString().replace('.', '/')}/${project.name}/${project.version}/**")
    }
    archiveFileName = "niui-${project.version}-central.zip"
    destinationDirectory = layout.buildDirectory.dir("distributions")
}
