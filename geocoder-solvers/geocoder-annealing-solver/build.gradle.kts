plugins {
	id("geocoder.base")
	`java-library`
}

dependencies {
	implementation(project(":geocoder-core"))

	runtimeOnly(libs.slf4j)

	testImplementation(libs.bundles.junit)
}
