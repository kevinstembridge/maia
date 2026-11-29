import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

val maiagen by configurations.creating


plugins {
    id("maia.kotlin-library-conventions")
}


dependencies {

    api(project(":libs:maia-common"))
    api(project(":libs:maia-domain"))
    api(project(":libs:maia-toggles-parent:maia-toggles-api"))

    implementation(project(":libs:maia-hazelcast-parent:maia-hazelcast"))
    implementation(project(":libs:maia-jdbc"))

    implementation("org.springframework:spring-context")

    maiagen(project(":libs:maia-toggles-parent:maia-toggles-spec"))
    maiagen(project(":maia-gen:maia-gen-generator"))

}


sourceSets {
    main {
        java.srcDir("src/generated/kotlin/main")
        resources.srcDir("src/generated/resources/main")
    }
    test {
        java.srcDir("src/generated/kotlin/test")
        java.srcDir("src/generated/resources/test")
    }
}


tasks {
    clean {
        delete("src/generated")
    }
}


tasks.register<JavaExec>("maiaGeneration") {

    group = BasePlugin.BUILD_GROUP
    inputs.files(file("../maia-props-spec/src/main/kotlin/org/maiaframework/toggles/spec/TogglesApplicationSpec"), file("../maia-props-spec/src/main/kotlin/org/maiaframework/toggles/spec/TogglesSpec"))
    outputs.dir("src/generated/kotlin/main")
    outputs.dir("src/generated/resources/main")
    outputs.dir("src/generated/kotlin/test")
    outputs.dir("src/generated/resources/test")

    classpath = configurations["maiagen"].asFileTree
    mainClass.set("org.maiaframework.gen.generator.DomainModuleGeneratorKt")
    args("applicationSpecClassName=org.maiaframework.toggles.spec.TogglesApplicationSpec")

}


tasks.withType<KotlinCompile>() {
    dependsOn("maiaGeneration")
}


tasks.withType<ProcessResources>() {
    dependsOn("maiaGeneration")
}
