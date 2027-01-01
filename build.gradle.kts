subprojects {
	apply(plugin = "java")

	repositories {
		maven("https://libraries.minecraft.net")
		mavenCentral()
	}

	extensions.configure<JavaPluginExtension> {
		toolchain {
			languageVersion = JavaLanguageVersion.of(25)
		}
	}

	tasks.withType<JavaCompile>().configureEach {
		options.encoding = "UTF-8"
		options.release.set(25)
		// Decompiled sources carry a few deliberate warnings and no annotation processors.
		options.compilerArgs.add("-nowarn")
		options.compilerArgs.addAll(listOf("-Xmaxerrs", "10000"))
		options.compilerArgs.add("-proc:none")
	}
}
