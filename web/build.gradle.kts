import org.teavm.gradle.api.OptimizationLevel

val forkDir = providers.gradleProperty("teavmForkDir")
	.orElse(rootDir.resolve("third_party/teavm").absolutePath)
	.get()
val forkVersion = "0.13.1-trident.40"

// TeaVM's wasm-gc compact mode drops per-override virtual table caller thunks and
// shares receiver types; the stock Gradle plugin has no property for it yet.
val tridentCompact = providers.gradleProperty("tridentCompact")
	.map { it.toBoolean() }
	.orElse(true)
if (tridentCompact.get()) {
	System.setProperty("teavm.wasm-gc.compact", "true")
} else {
	System.clearProperty("teavm.wasm-gc.compact")
}
val tridentFastOptimize = providers.gradleProperty("tridentFastOptimize")
	.map { it.toBoolean() }
	.orElse(true)
if (tridentFastOptimize.get()) {
	System.setProperty("teavm.fastOptimize", "true")
} else {
	System.clearProperty("teavm.fastOptimize")
}

buildscript {
	val forkDir = providers.gradleProperty("teavmForkDir")
		.orElse(rootDir.resolve("third_party/teavm").absolutePath)
		.get()
	repositories {
		mavenCentral()
	}
	dependencies {
		classpath(files("$forkDir/teavm-core-0.13.1-trident.40.jar"))
		classpath(files("$forkDir/teavm-tooling-0.13.1-trident.40.jar"))
		classpath(files("$forkDir/teavm-jso-impl-0.13.1-trident.40.jar"))
		classpath("org.teavm:teavm-core:0.13.1")
		classpath("org.teavm:teavm-jso-impl:0.13.1")
	}
}

plugins {
	id("java")
	id("org.teavm") version "0.13.1"
}

configurations.all {
	exclude(group = "org.lwjgl")
	exclude(group = "org.teavm", module = "teavm-classlib")
	exclude(group = "org.apache.logging.log4j")
	exclude(group = "com.github.oshi", module = "oshi-core-ffm")
	exclude(group = "net.java.dev.jna")
	exclude(group = "ca.weblite", module = "java-objc-bridge")
	exclude(group = "com.microsoft.azure")
	exclude(group = "com.azure")
	exclude(group = "com.mojang", module = "text2speech")
	exclude(group = "com.mojang", module = "logging")
	exclude(group = "net.sf.jopt-simple")
	exclude(group = "org.apache.commons", module = "commons-compress")
}

dependencies {
	implementation(files("$forkDir/teavm-classlib-$forkVersion.jar"))
	implementation(files("$forkDir/teavm-classlib-override-$forkVersion.jar"))
	implementation(files("$forkDir/teavm-fiber-override-$forkVersion.jar"))
	implementation(project(":platform"))
	implementation("org.teavm:teavm-jso:0.13.1")
	implementation("org.teavm:teavm-jso-apis:0.13.1")
	"teavm"(files("$forkDir/teavm-classlib-$forkVersion.jar"))
	"teavm"(files("$forkDir/teavm-core-$forkVersion.jar"))
	"teavm"(files("$forkDir/teavm-jso-impl-$forkVersion.jar"))
	"teavm"(files("$forkDir/teavm-fiber-override-$forkVersion.jar"))
	"teavm"("org.teavm:teavm-platform:0.13.1")
	"teavm"("org.teavm:teavm-metaprogramming-impl:0.13.1")
	"teavm"("commons-io:commons-io:2.20.0")
	"teavm"("com.jcraft:jzlib:1.1.3")
	"teavm"("joda-time:joda-time:2.12.2")
}

val tridentOptimization = providers.gradleProperty("tridentOptimization")
	.map { OptimizationLevel.valueOf(it) }
	.orElse(OptimizationLevel.BALANCED)
val tridentDebug = providers.gradleProperty("tridentDebug")
	.map { it.toBoolean() }
	.orElse(false)

teavm {
	all {
		mainClass.set(providers.gradleProperty("tridentMain").orElse("dev.trident.web.TridentMain"))
		fastGlobalAnalysis.set(
			providers.gradleProperty("teavm.fastGlobalAnalysis").map { it.toBoolean() }.orElse(true)
		)
	}
	wasmGC {
		targetFileName.set("trident.wasm")
		obfuscated.set(true)
		optimization.set(tridentOptimization)
		strict.set(false)
		debugInformation.set(tridentDebug)
	}
}

val buildAssetPack by tasks.registering(Exec::class) {
	group = "build"
	description = "Packs the vanilla resource tree for the browser resource store"
	val sourceDir = rootProject.file("official/26.4.1")
	val resourcePatches = rootProject.file("official/patches/resources")
	val outDir = layout.buildDirectory.dir("asset-pack")
	inputs.dir(sourceDir.resolve("assets"))
	inputs.dir(resourcePatches)
	outputs.dir(outDir)
	commandLine(
		"node",
		rootProject.file("scripts/build-asset-pack.mjs").absolutePath,
		sourceDir.absolutePath,
		outDir.get().file("trident-assets.pack.gz").asFile.absolutePath,
		resourcePatches.absolutePath
	)
}

val assembleWeb by tasks.registering(Sync::class) {
	group = "build"
	description = "Assembles the browser runtime into web/build/web"
	dependsOn("generateWasmGC", "copyWasmGCRuntime", buildAssetPack)
	from(layout.projectDirectory.dir("src/main/webapp"))
	from(layout.buildDirectory.dir("asset-pack"))
	from(layout.buildDirectory.dir("generated/teavm/wasm-gc")) {
		into("wasm-gc")
	}
	into(layout.buildDirectory.dir("web"))
}
