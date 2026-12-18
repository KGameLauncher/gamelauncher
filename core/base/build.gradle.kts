import de.dasbabypixel.gamelauncher.gradle.lwjglDefaultDevArgs
import de.dasbabypixel.gamelauncher.gradle.lwjglDefaultDevInitSystemProperties
import de.dasbabypixel.gamelauncher.gradle.lwjglMain
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.AbstractKotlinCompile
import java.nio.charset.Charset

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.shadow)
    id("gamelauncher-lwjgl")
}

kotlin {
    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_25)
            moduleName = "gamelauncher"
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.serviceLoader)
            api(projects.core.logging)
            api(projects.core.util)
        }
        val jvmCommon = register("jvmCommon") {
            dependsOn(commonMain.get())
        }
        named("desktopMain") {
            dependsOn(jvmCommon.get())

            dependencies {
                api(libs.disruptor)
                api(libs.bundles.logging)
                api(libs.bundles.logging.runtime)
                api(libs.bundles.jline)

                //<editor-fold desc="api(LWJGL)...">
                api("org.lwjgl:lwjgl:${lwjgl.version}")
                api("org.lwjgl:lwjgl-glfw:${lwjgl.version}")
                api("org.lwjgl:lwjgl-sdl:${lwjgl.version}")
                api("org.lwjgl:lwjgl-vulkan:${lwjgl.version}")
                api("org.lwjgl:lwjgl-stb:${lwjgl.version}")

                runtimeOnly("org.lwjgl:lwjgl:${lwjgl.version}:${lwjgl.natives}") {
                    this.artifact {
                        this.classifier = lwjgl.natives
                    }
                }
                runtimeOnly("org.lwjgl:lwjgl-glfw:${lwjgl.version}:${lwjgl.natives}") {
                    this.artifact {
                        this.classifier = lwjgl.natives
                    }
                }
                runtimeOnly("org.lwjgl:lwjgl-sdl:${lwjgl.version}:${lwjgl.natives}") {
                    this.artifact {
                        this.classifier = lwjgl.natives
                    }
                }
                runtimeOnly("org.lwjgl:lwjgl-opengl:${lwjgl.version}:${lwjgl.natives}") {
                    this.artifact {
                        this.classifier = lwjgl.natives
                    }
                }
                runtimeOnly("org.lwjgl:lwjgl-opengles:${lwjgl.version}:${lwjgl.natives}") {
                    this.artifact {
                        this.classifier = lwjgl.natives
                    }
                }
                runtimeOnly("org.lwjgl:lwjgl-stb:${lwjgl.version}:${lwjgl.natives}") {
                    this.artifact {
                        this.classifier = lwjgl.natives
                    }
                }
                //</editor-fold>
            }
        }
    }
}

tasks.withType<AbstractKotlinCompile<*>> {
    compilerOptions.freeCompilerArgs.add("-Xexpect-actual-classes")
}

afterEvaluate {
    // fucking kotlin is cringe and does not use #convention for properties so we need to double #afterEvaluate to override them
    afterEvaluate {
        tasks.named<JavaExec>("desktopRun") {
            this.mainClass.set(lwjglMain)
            this.mainClass.finalizeValue()

            val charset = Charset.defaultCharset()
            workingDir(layout.projectDirectory.dir("run").asFile)
            jvmArgs(buildList {
                addAll(lwjglDefaultDevArgs)
                addAll(lwjglDefaultDevInitSystemProperties.map { "-D${it.key}=${it.value}" })
                add("-Dgamelauncher.debug=false")
                add("-Dgamelauncher.release=true")
                add("-Dgamelauncher.skipsysprops=true")
                add("-Dstdout.encoding=${charset.name()}")
                add("-Dstderr.encoding=${charset.name()}")
            })

            standardInput = System.`in`
            standardOutput = System.out
            errorOutput = System.err
        }
    }
}