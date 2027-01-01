import net.researchgate.release.ReleaseExtension

plugins {
    base
    id("idea")
    id("com.diffplug.spotless")
    id("net.saliman.properties")
    alias(libs.plugins.release)
}

allprojects {
    group = "com.sf"
    description = "Sample Geocoding Application using Kotlin + Spring Boot + Websockets"
}

repositories {
    mavenLocal()
    mavenCentral()
}

spotless {
    format("misc") {
        // listed one by one: a "**" pattern walks the outputs of other tasks, which breaks parallel builds
        target(".gitignore", "geocoder-webcli/.gitignore", "README.md")
        indentWithTabs()
        trimTrailingWhitespace()
        endWithNewline()
    }
}

configure<ReleaseExtension> {
    tagTemplate.set("v\$version")
    with(git) {
        requireBranch.set("main")
    }
}
