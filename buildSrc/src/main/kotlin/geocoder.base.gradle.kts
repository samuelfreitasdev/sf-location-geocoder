import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    java
    kotlin("jvm")
    id("com.diffplug.spotless")
    id("net.saliman.properties")
    jacoco
}

repositories {
    mavenLocal()
    mavenCentral()
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

jacoco {
    toolVersion = "0.8.14"
}

dependencies {
    implementation(libs.bundles.kotlin)

	testImplementation(libs.kotlin.coroutines.test)
	testImplementation(libs.bundles.junit)
}

tasks {
    kotlin {
        jvmToolchain(21)
    }

    withType<KotlinCompile> {
        compilerOptions {
            freeCompilerArgs.set(listOf("-Xjsr305=strict"))
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

	withType<Test> {
		useJUnitPlatform()
		// the build cache speeds up compilation only: tests always run, never restored from an earlier build
		outputs.cacheIf { false }
		finalizedBy("jacocoTestReport")
	}

	withType<JacocoReport> {
		dependsOn(withType<Test>())
		reports {
			xml.required.set(true)
			html.required.set(true)
		}
		classDirectories.setFrom(
			files(
				classDirectories.files.map {
					fileTree(it) {
						// generated code is not ours to cover
						exclude("**/generated/**", "**/jooq/**")
					}
				},
			),
		)
	}

	// the floor itself is set per module below (see coverageFloor)
	withType<JacocoCoverageVerification> {
		dependsOn(withType<Test>())
		classDirectories.setFrom(
			files(
				classDirectories.files.map {
					fileTree(it) { exclude("**/generated/**", "**/jooq/**") }
				},
			),
		)
	}

	named("check") {
		dependsOn("jacocoTestCoverageVerification")
	}

    register<Jar>("sourcesJar") {
        archiveClassifier.set("sources")
        archiveExtension.set("jar")
        from(sourceSets["main"].allSource)
    }

    register<Jar>("javadocJar") {
        archiveClassifier.set("javadoc")
        archiveExtension.set("jar")
    }
}

spotless {
    kotlin {
        targetExclude(
            fileTree(project.projectDir) {
                include("build/generated-src/**")
            }
        )
        ktlint("1.8.0")
            .setEditorConfigPath("${rootProject.projectDir}/.editorconfig")
//    licenseHeaderFile()
    }
}

// Minimum line coverage per module. A floor that only goes up: raise it when coverage improves, never lower it to
// make a build pass. Current coverage: core ~49% (the rest is data classes and ports), app ~83%, solvers ~99%.
val coverageFloor: Double =
    when {
        project.path.startsWith(":geocoder-solvers:") -> 0.95
        project.path == ":geocoder-app" -> 0.80
        project.path == ":geocoder-core" -> 0.45
        else -> 0.0
    }

tasks.withType<JacocoCoverageVerification>().configureEach {
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = coverageFloor.toBigDecimal()
            }
        }
    }
}
