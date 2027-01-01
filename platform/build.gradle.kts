plugins {
	id("java-library")
}

dependencies {
	api(project(":official"))
	implementation("org.joml:joml:1.10.9")
	implementation("org.jspecify:jspecify:1.0.1")
	implementation("org.lwjgl:lwjgl:3.4.3-mojang")
	implementation("org.slf4j:slf4j-api:2.0.20")
	implementation("it.unimi.dsi:fastutil:8.5.19")
	api("org.teavm:teavm-interop:0.13.1")
	api("org.teavm:teavm-jso:0.13.1")
	api("org.teavm:teavm-jso-apis:0.13.1")
}
