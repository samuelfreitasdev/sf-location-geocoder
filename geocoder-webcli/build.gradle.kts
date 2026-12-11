import com.github.gradle.node.npm.task.NpmTask

plugins {
    alias(libs.plugins.node)
}

project.layout.buildDirectory.set(file("dist"))

node {
    download.set(true)
    // Vite 8 needs Node 20.19+ or 22.12+; jsdom 31 (vitest) needs 22.15+
    version.set("22.21.1")
}

tasks {
    register<NpmTask>("bootRun") {
        dependsOn(npmInstall)
        group = "application"
        description = "Run the client app"
        args.set(listOf("run", "build"))
//        args.set(listOf("run", "dev"))
    }

    register<NpmTask>("build") {
        // the unit tests (and the API contract test) run with every build, so CI covers the web client too
        dependsOn(npmInstall, "test")
        group = "build"
        description = "Build the client bundle"
        args.set(listOf("run", "build"))
    }

    register<NpmTask>("test") {
        dependsOn(npmInstall)
        group = "verification"
        description = "Run the unit tests of the client"
        args.set(listOf("run", "test"))
    }

    register<Delete>("clean") {
        delete(project.layout.buildDirectory.get())
    }
}
