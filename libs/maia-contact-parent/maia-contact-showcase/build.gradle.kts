import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("maia.kotlin-library-spring-conventions")
}


val maiagen by configurations.creating


dependencies {

    implementation(project(":libs:maia-contact-parent:maia-contact-starter"))
    implementation(project(":libs:maia-contact-parent:maia-contact-domain"))
    implementation(project(":libs:maia-contact-parent:maia-contact-repo"))

    implementation(project(":libs:maia-jdbc"))
    implementation(project(":libs:maia-hazelcast-parent:maia-hazelcast"))

    implementation("org.springframework.boot:spring-boot-starter-jackson")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-flyway")

    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    maiagen(project(":libs:maia-contact-parent:maia-contact-showcase-spec"))
    maiagen(project(":maia-gen:maia-gen-generator"))

    testImplementation(project(":libs:maia-testing:maia-testing-postgresql"))

    testImplementation("org.flywaydb:flyway-core")
    testImplementation("org.assertj:assertj-core")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:junit-jupiter")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}

val maiaGenerationDomain = tasks.register<JavaExec>("maiaGenerationDomain") {

    group = BasePlugin.BUILD_GROUP
    inputs.dir("../maia-contact-showcase-spec/src/main/kotlin")
    inputs.dir("../maia-contact-spec/src/main/kotlin")
    outputs.dir("src/generated/domain")

    classpath = configurations["maiagen"].asFileTree
    mainClass.set("org.maiaframework.gen.generator.DomainModuleGeneratorKt")
    args(
        "applicationSpecClassName=org.maiaframework.contact.showcase.spec.ContactShowcaseApplicationSpec",
        "generatedSourceDir=src/generated/domain",
    )

}


val maiaGenerationDao = tasks.register<JavaExec>("maiaGenerationDao") {

    group = BasePlugin.BUILD_GROUP
    inputs.dir("../maia-contact-showcase-spec/src/main/kotlin")
    inputs.dir("../maia-contact-spec/src/main/kotlin")
    outputs.dir("src/generated/dao")

    classpath = configurations["maiagen"].asFileTree
    mainClass.set("org.maiaframework.gen.generator.DaoLayerModuleGeneratorKt")
    args(
        "applicationSpecClassName=org.maiaframework.contact.showcase.spec.ContactShowcaseApplicationSpec",
        "generatedSourceDir=src/generated/dao",
    )

}


val maiaGenerationRepo = tasks.register<JavaExec>("maiaGenerationRepo") {

    group = BasePlugin.BUILD_GROUP
    inputs.dir("../maia-contact-showcase-spec/src/main/kotlin")
    inputs.dir("../maia-contact-spec/src/main/kotlin")
    outputs.dir("src/generated/repo")

    classpath = configurations["maiagen"].asFileTree
    mainClass.set("org.maiaframework.gen.generator.RepoLayerModuleGeneratorKt")
    args(
        "applicationSpecClassName=org.maiaframework.contact.showcase.spec.ContactShowcaseApplicationSpec",
        "generatedSourceDir=src/generated/repo",
    )

}


sourceSets {
    main {
        listOf("domain", "dao", "repo").forEach {
            java.srcDir("src/generated/$it/kotlin/main")
            resources.srcDir("src/generated/$it/resources/main")
        }
    }
}


tasks {
    clean {
        delete("src/generated")
    }
}


tasks.withType<KotlinCompile>() {
    dependsOn(maiaGenerationDomain, maiaGenerationDao, maiaGenerationRepo)
}


tasks.withType<ProcessResources>() {
    dependsOn(maiaGenerationDomain, maiaGenerationDao, maiaGenerationRepo)
}
