plugins {
    `kotlin-dsl`
    `kotlin-dsl-precompiled-script-plugins`
}

repositories {
    mavenCentral()
    maven {
        url = uri("https://plugins.gradle.org/m2/")
    }
}

dependencies {
    implementation(files(libs.javaClass.superclass.protectionDomain.codeSource.location))

    implementation(libs.gradleplugin.kotlin)
    implementation(libs.gradleplugin.spotless)
    implementation(libs.gradleplugin.properties)
    // the Flyway Gradle plugin discovers its database support on the build classpath (Flyway 10+ split it out)
    implementation(libs.flyway.postgres)
}