import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("maia.kotlin-library-spring-conventions")
    idea
}


val maiagen by configurations.creating


dependencies {

    implementation(kotlin("reflect"))

    api(project(":apps:amy:domain"))

    implementation(project(":apps:amy:dao"))

    api("org.maiaframework:maia-common")
    api("org.maiaframework:maia-domain")
    api("org.maiaframework:maia-lang")

    implementation("org.maiaframework:maia-jdbc")

    maiagen(project(":maia-gen:maia-gen-generator"))
    maiagen(project(":apps:amy:spec"))

}


sourceSets {
    main {
        java.srcDir("src/generated/kotlin/main")
        resources.srcDir("src/generated/resources/main")
    }
    test {
        java.srcDir("src/generated/kotlin/test")
    }
}


tasks {
    clean {
        delete("src/generated")
    }
}


tasks.register<JavaExec>("maiaGeneration") {

    inputs.files(fileTree("../spec/src/main/kotlin"))
    outputs.dir("src/generated/kotlin/main")
    outputs.dir("src/generated/kotlin/test")

    classpath = configurations["maiagen"].asFileTree
    mainClass.set("org.maiaframework.gen.generator.RepoLayerModuleGeneratorKt")
    args("applicationSpecClassName=org.maiaframework.amy.AmyApplicationSpec")

}


tasks.withType<KotlinCompile>() {
    dependsOn("maiaGeneration")
}
