import com.github.gradle.node.npm.task.NpxTask

plugins {
    id("maia.kotlin-conventions")
    id("com.github.node-gradle.node") version "7.0.2"
    idea
}


val maiagen by configurations.creating


dependencies {

    maiagen(project(":maia-gen:maia-gen-generator"))
    maiagen(project(":apps:amy:spec"))

}


node {
    download.set(true)
    version.set("24.22.0")
}


tasks {
    clean {
        delete("src/generated")
    }
}


tasks.register<JavaExec>("maiaGeneration") {

    inputs.files(fileTree("../spec/src/main/kotlin"))
    outputs.dir("src/generated")

    classpath = configurations["maiagen"].asFileTree
    mainClass.set("org.maiaframework.gen.generator.AngularUiModuleGeneratorKt")
    args("applicationSpecClassName=org.maiaframework.amy.AmyApplicationSpec")

}


tasks.register<NpxTask>("buildAngularApp") {
    dependsOn(tasks.npmInstall, "maiaGeneration")
    command.set("ng")
    args.set(listOf("build", "--configuration", "production"))
    inputs.files("package.json", "package-lock.json", "angular.json", "tsconfig.json", "tsconfig.app.json")
    inputs.dir("src")
    inputs.dir(fileTree("node_modules").exclude(".cache"))
    outputs.dir("../app/src/main/resources/static")
}


tasks.named("build") {
    dependsOn("buildAngularApp")
}
