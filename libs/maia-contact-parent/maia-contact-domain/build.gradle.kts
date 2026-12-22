import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("maia.kotlin-library-spring-conventions")
}


val maiagen by configurations.creating


dependencies {

    api(project(":libs:maia-common"))
    api(project(":libs:maia-domain"))

    implementation(project(":libs:maia-jdbc"))
    implementation(project(":libs:maia-hazelcast-parent:maia-hazelcast"))
    implementation("org.springframework:spring-context")

    maiagen(project(":libs:maia-contact-parent:maia-contact-spec"))
    maiagen(project(":maia-gen:maia-gen-generator"))

}


sourceSets {
    main {
        java.srcDir("src/generated/kotlin/main")
        resources.srcDir("src/generated/resources/main")
    }
}


tasks {
    clean {
        delete("src/generated")
    }
}


tasks.register<JavaExec>("maiaGeneration") {

    group = BasePlugin.BUILD_GROUP
    inputs.dir("../maia-contact-spec/src/main/kotlin")
    outputs.dir("src/generated/kotlin/main")
    outputs.dir("src/generated/resources/main")

    classpath = configurations["maiagen"].asFileTree
    mainClass.set("org.maiaframework.gen.generator.DomainModuleGeneratorKt")
    args("applicationSpecClassName=org.maiaframework.contact.spec.ContactApplicationSpec")

}


tasks.withType<KotlinCompile>() {
    dependsOn("maiaGeneration")
}


tasks.withType<ProcessResources>() {
    dependsOn("maiaGeneration")
}
