
plugins {
    id("maia.kotlin-library-conventions")
}


dependencies {

    implementation(project(":maia-gen:maia-gen-spec"))

    testImplementation(platform(project(":maia-platform")))
    testImplementation("org.assertj:assertj-core")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}


tasks.test {
    // StylingContractGuardTest compares the generated UI with these.
    inputs.file(rootDir.resolve("docs/ui-styling.md")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file(rootDir.resolve("docs/dashboard-styling.md")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootDir.resolve("libs/maia-ui-workspace/projects/maia-elasticsearch/src/lib")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootDir.resolve("libs/maia-ui-workspace/projects/maia-elasticsearch/styles")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootDir.resolve("libs/maia-ui-workspace/projects/maia-jobs/src/lib")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootDir.resolve("libs/maia-ui-workspace/projects/maia-jobs/styles")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootDir.resolve("libs/maia-ui-workspace/projects/maia-props/src/lib")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootDir.resolve("libs/maia-ui-workspace/projects/maia-props/styles")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootDir.resolve("libs/maia-ui-workspace/projects/maia-toggles/src/lib")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootDir.resolve("libs/maia-ui-workspace/projects/maia-toggles/styles")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootDir.resolve("libs/maia-ui-workspace/projects/maia-ui/src/lib")).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(rootDir.resolve("libs/maia-ui-workspace/projects/maia-ui/styles")).withPathSensitivity(PathSensitivity.RELATIVE)
}
