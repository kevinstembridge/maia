import java.net.URLClassLoader
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("maia.kotlin-library-spring-conventions")
    idea
}


val maiagen by configurations.creating
val flyway by configurations.creating
val schemaCheck by configurations.creating


dependencies {

    implementation(project(":apps:amy:domain"))

    api("org.maiaframework:maia-common")
    api("org.maiaframework:maia-domain")
    api("org.maiaframework:maia-lang")

    implementation("org.maiaframework:maia-jdbc")

    maiagen(project(":maia-gen:maia-gen-generator"))
    maiagen(project(":apps:amy:spec"))

    schemaCheck(project(":maia-gen:maia-gen-schema-check"))
    schemaCheck(project(":apps:amy:spec"))

    flyway("org.flywaydb:flyway-core:11.14.1")
    flyway("org.flywaydb:flyway-database-postgresql:11.14.1")
    flyway("org.postgresql:postgresql:42.7.9")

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
    mainClass.set("org.maiaframework.gen.generator.DaoLayerModuleGeneratorKt")
    args("applicationSpecClassName=org.maiaframework.amy.AmyApplicationSpec")

}


tasks.register<JavaExec>("schemaDiff") {

    description = "Compares the schema implied by AmyApplicationSpec against the local database"
    group = "verification"

    val reportsDir = layout.buildDirectory.dir("reports/schema-diff")

    classpath = configurations["schemaCheck"]
    mainClass.set("org.maiaframework.gen.schemacheck.SchemaCheckMainKt")
    args(
        "applicationSpecClassName=org.maiaframework.amy.AmyApplicationSpec",
        "jdbcUrl=jdbc:postgresql://localhost:5434/amy_db",
        "username=amy_owner",
        "password=amy_owner_password",
        "ignoreTables=flyway_schema_history",
    )

    doFirst {
        val dir = reportsDir.get().asFile.apply { mkdirs() }
        args("fixSqlOutputFile=${dir.resolve("schema-fix.sql")}")

        // The tool prints to stdout unless given an outputFile, so tee stdout to the report file
        val console = System.out
        val file = dir.resolve("schema-diff.txt").outputStream()
        standardOutput = object : java.io.OutputStream() {
            override fun write(b: Int) {
                console.write(b)
                file.write(b)
            }
            override fun write(b: ByteArray, off: Int, len: Int) {
                console.write(b, off, len)
                file.write(b, off, len)
            }
            override fun flush() {
                console.flush()
                file.flush()
            }
            override fun close() {
                file.close()
            }
        }
    }

}


tasks.register("flywayRepair") {

    description = "Runs Flyway repair against the local database"
    group = "flyway"

    val flywayFiles = configurations["flyway"].files
    val migrationDirs = sourceSets.main.get().resources.srcDirs

    doLast {
        val urls = flywayFiles.map { it.toURI().toURL() } +
                migrationDirs.filter { it.exists() }.map { it.toURI().toURL() }

        val classLoader = URLClassLoader(urls.toTypedArray(), Thread.currentThread().contextClassLoader)

        val flywayClass = classLoader.loadClass("org.flywaydb.core.Flyway")
        val configureMethod = flywayClass.getMethod("configure", ClassLoader::class.java)
        val fluentConfig = configureMethod.invoke(null, classLoader)

        val fluentClass = fluentConfig.javaClass
        fluentClass.getMethod("dataSource", String::class.java, String::class.java, String::class.java)
            .invoke(fluentConfig, "jdbc:postgresql://localhost:5434/amy_db", "amy_owner", "amy_owner_password")
        fluentClass.getMethod("defaultSchema", String::class.java)
            .invoke(fluentConfig, "amy")
        fluentClass.getMethod("locations", Array<String>::class.java)
            .invoke(fluentConfig, arrayOf("classpath:db/migration"))

        val flyway = fluentClass.getMethod("load").invoke(fluentConfig)
        flyway.javaClass.getMethod("repair").invoke(flyway)

        logger.lifecycle("Flyway repair completed successfully")
    }

}


tasks.withType<KotlinCompile>() {
    dependsOn("maiaGeneration")
}
