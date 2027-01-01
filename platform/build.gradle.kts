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
	api("org.teavm:teavm-interop:0.13.1")
	api("org.teavm:teavm-jso:0.13.1")
	api("org.teavm:teavm-jso-apis:0.13.1")
	compileOnly(files("$teavmForkDir/teavm-core-0.13.1-trident.6.jar"))
}
