import org.teavm.gradle.api.OptimizationLevel

val forkDir = providers.gradleProperty("teavmForkDir")
	.orElse(layout.projectDirectory.dir("../third_party/teavm").asFile.path)
val forkVersion = "0.13.1-trident.1"

buildscript {
	repositories {
		mavenCentral()
	}
	dependencies {
		classpath(files(providers.gradleProperty("teavmForkDir").orElse(layout.projectDirectory.dir("../third_party/teavm").asFile.path).map { "$it/teavm-core-0.13.1-trident.1.jar" }))
		classpath(files(providers.gradleProperty("teavmForkDir").orElse(layout.projectDirectory.dir("../third_party/teavm").asFile.path).map { "$it/teavm-jso-impl-0.13.1-trident.1.jar" }))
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
}

dependencies {
	implementation(files("$forkDir/teavm-classlib-override-$forkVersion.jar"))
	implementation(files("$forkDir/teavm-fiber-override-$forkVersion.jar"))
	implementation(project(":platform"))
	implementation("org.teavm:teavm-jso:0.13.1")
	implementation("org.teavm:teavm-jso-apis:0.13.1")
}

teavm {
	all {
		mainClass.set("dev.trident.web.TridentMain")
	}
	wasmGC {
		targetFileName.set("trident.wasm")
		obfuscated.set(true)
		optimization.set(OptimizationLevel.AGGRESSIVE)
		strict.set(false)
		debugInformation.set(false)
	}
}

val assembleWeb by tasks.registering(Sync::class) {
	group = "build"
	description = "Assembles the browser runtime into web/build/web"
	dependsOn("generateWasmGC", "copyWasmGCRuntime")
	from(layout.projectDirectory.dir("src/main/webapp"))
	from(layout.buildDirectory.dir("generated/teavm/wasm-gc")) {
		into("wasm-gc")
	}
	into(layout.buildDirectory.dir("web"))
}
