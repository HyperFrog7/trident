plugins {
	id("java-library")
}

val teavmForkDir = providers.gradleProperty("teavmForkDir")
	.orElse(rootProject.layout.projectDirectory.dir("third_party/teavm").asFile.absolutePath)
	.get()

dependencies {
	api(project(":official"))
	implementation("com.mojang:brigadier:1.3.11")
	implementation("com.mojang:datafixerupper:11.0.22")
	implementation("com.mojang:authlib:13.0.85")
	implementation("org.joml:joml:1.10.9")
	implementation("org.jspecify:jspecify:1.0.1")
	implementation("org.lwjgl:lwjgl:3.4.3-mojang")
	implementation("org.slf4j:slf4j-api:2.0.20")
	implementation("it.unimi.dsi:fastutil:8.5.19")
	implementation("io.netty:netty-buffer:4.2.19.Final")
	implementation("io.netty:netty-common:4.2.19.Final")
	implementation("io.netty:netty-transport:4.2.19.Final")
	api("org.teavm:teavm-interop:0.13.1")
	api("org.teavm:teavm-jso:0.13.1")
	api("org.teavm:teavm-jso-apis:0.13.1")
	compileOnly(files("$teavmForkDir/teavm-core-0.13.1-trident.26.jar"))
	compileOnly(files("$teavmForkDir/teavm-classlib-0.13.1-trident.26.jar"))
}

val shadowModuleCompiles = mapOf(
	"java.base" to "java.base",
	"java.desktop" to "java.desktop",
	"java.xml" to "java.xml",
	"jdk.jfr" to "jdk.jfr"
).map { (moduleName, sourceDir) ->
	val taskName = "compileShadow" + sourceDir.split(".").joinToString("") { it.replaceFirstChar(Char::uppercase) }
	val outputDir = layout.buildDirectory.dir("classes/shadow/$sourceDir")
	val task = tasks.register<JavaCompile>(taskName) {
		source = fileTree(layout.projectDirectory.dir("src/shadow/$sourceDir"))
		classpath = files()
		options.compilerArgs.addAll(listOf("--patch-module", "$moduleName=" + layout.projectDirectory.dir("src/shadow/$sourceDir").asFile.absolutePath))
		destinationDirectory.set(outputDir)
	}
	outputDir to task
}

sourceSets {
	main {
		shadowModuleCompiles.forEach { (outputDir, compileTask) ->
			output.dir(mapOf("builtBy" to compileTask), outputDir)
		}
	}
}
