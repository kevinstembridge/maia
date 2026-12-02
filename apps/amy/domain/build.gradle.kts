import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("maia.kotlin-library-conventions")
    idea
}


val maiagen by configurations.creating


dependencies {

    api("org.maiaframework:maia-domain")

    // The generator always emits an (empty) HazelcastConfig into the domain module, so the library must be on the
    // classpath even though amy uses no Hazelcast features.
    implementation("org.maiaframework:maia-hazelcast")
    implementation("org.maiaframework:maia-jdbc")

    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.assertj:assertj-core")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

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
    mainClass.set("org.maiaframework.gen.generator.DomainModuleGeneratorKt")
    args("applicationSpecClassName=org.maiaframework.amy.AmyApplicationSpec")

}


tasks.withType<KotlinCompile>() {
    dependsOn("maiaGeneration")
}
