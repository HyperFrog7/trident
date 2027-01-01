import org.teavm.gradle.api.OptimizationLevel

val forkDir = providers.gradleProperty("teavmForkDir")
	.orElse(rootDir.resolve("third_party/teavm").absolutePath)
	.get()
val forkVersion = "0.13.1-trident.3"

buildscript {
	val forkDir = providers.gradleProperty("teavmForkDir")
		.orElse(rootDir.resolve("third_party/teavm").absolutePath)
		.get()
	repositories {
		mavenCentral()
	}
	dependencies {
		classpath(files("$forkDir/teavm-core-0.13.1-trident.3.jar"))
		classpath(files("$forkDir/teavm-jso-impl-0.13.1-trident.3.jar"))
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

teavm {
	all {
		mainClass.set(providers.gradleProperty("tridentMain").orElse("dev.trident.web.TridentMain"))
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
