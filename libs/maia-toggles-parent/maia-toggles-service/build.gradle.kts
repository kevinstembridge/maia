import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("maia.kotlin-library-spring-conventions")
    idea
}


val maiagen by configurations.creating


dependencies {

    api(project(":libs:maia-toggles-parent:maia-toggles-domain"))

    implementation(project(":libs:maia-jdbc"))
    implementation(project(":libs:maia-problem-parent:maia-problem-starter"))
    implementation(project(":libs:maia-toggles-parent:maia-toggles-dao"))
    implementation(project(":libs:maia-toggles-parent:maia-toggles-repo"))
    implementation(project(":libs:maia-webapp:maia-webapp-domain"))

    implementation("org.springframework:spring-tx")
    implementation("org.springframework.security:spring-security-core")

    maiagen(project(":libs:maia-toggles-parent:maia-toggles-spec"))
    maiagen(project(":maia-gen:maia-gen-generator"))

}


val generatedKotlinMain = file("src/generated/kotlin/main")
val generatedKotlinTest = file("src/generated/kotlin/test")
val generatedResourcesMain = file("src/generated/resources/main")
val generatedResourcesTest = file("src/generated/resources/test")


idea {
    module {
        generatedSourceDirs.add(generatedKotlinMain)
        generatedSourceDirs.add(generatedKotlinTest)
        generatedSourceDirs.add(generatedResourcesMain)
        generatedSourceDirs.add(generatedResourcesTest)
    }
}


sourceSets {
    main {
        java.srcDir(generatedKotlinMain)
        resources.srcDir(generatedResourcesMain)
    }
    test {
        java.srcDir(generatedKotlinTest)
        resources.srcDir(generatedResourcesTest)
    }
}


tasks {
    clean {
        delete("src/generated")
    }
}


tasks.register<JavaExec>("maiaGeneration") {

    group = BasePlugin.BUILD_GROUP
    inputs.files(file("../maia-toggles-spec/src/main/kotlin/org/maiaframework/toggles/spec/TogglesApplicationSpec"), file("../maia-toggles-spec/src/main/kotlin/org/maiaframework/toggles/spec/TogglesSpec"))
    outputs.dir("src/generated/kotlin/main")
    outputs.dir("src/generated/resources/main")
    outputs.dir("src/generated/kotlin/test")
    outputs.dir("src/generated/resources/test")

    classpath = configurations["maiagen"].asFileTree
    mainClass.set("org.maiaframework.gen.generator.ServiceLayerModuleGeneratorKt")
    args("applicationSpecClassName=org.maiaframework.toggles.spec.TogglesApplicationSpec")

}


tasks.withType<KotlinCompile>() {
    dependsOn("maiaGeneration")
}


tasks.withType<ProcessResources>() {
    dependsOn("maiaGeneration")
}
