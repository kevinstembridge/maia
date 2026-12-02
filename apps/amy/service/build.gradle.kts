import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("maia.kotlin-library-spring-conventions")
    idea
}


val maiagen by configurations.creating


dependencies {

    implementation(kotlin("reflect"))

    api(project(":apps:amy:domain"))

    implementation(project(":libs:maia-problem-parent:maia-problem"))
    implementation(project(":apps:amy:repo"))

    api("org.maiaframework:maia-common")
    api("org.maiaframework:maia-domain")
    api("org.maiaframework:maia-lang")
    implementation("org.maiaframework:maia-webapp-domain")

    implementation("org.maiaframework:maia-jdbc")
    implementation(project(":libs:maia-http"))
    implementation(project(":libs:maia-json"))
    implementation(project(":libs:maia-mail-parent:maia-mail"))

    implementation("org.springframework.boot:spring-boot")
    implementation("org.springframework.security:spring-security-core")
    implementation("org.springframework.security:spring-security-crypto")

    testImplementation(project(":apps:amy:fake-jira"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.assertj:assertj-core")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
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
    mainClass.set("org.maiaframework.gen.generator.ServiceLayerModuleGeneratorKt")
    args("applicationSpecClassName=org.maiaframework.amy.AmyApplicationSpec")

}


tasks.withType<KotlinCompile>() {
    dependsOn("maiaGeneration")
}


// The live-Jira smoke test only runs when asked for: ./gradlew :apps:amy:service:test -Pamy.jira.live=true
tasks.withType<Test>().configureEach {
    systemProperty("amy.jira.live", providers.gradleProperty("amy.jira.live").orElse("false").get())
}
