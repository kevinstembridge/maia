
// A fake Jira Cloud server for tests: it speaks the same HTTP API amy's Jira client calls and serves fixture data, so
// no build or test needs a live Jira or a token. Hand-rolled on the JDK's built-in HTTP server (no new dependency).
plugins {
    id("maia.kotlin-library-conventions")
}


dependencies {

    implementation(platform(project(":maia-platform")))

    api("tools.jackson.core:jackson-databind")
    api("tools.jackson.module:jackson-module-kotlin")

}
