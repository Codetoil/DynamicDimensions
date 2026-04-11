plugins {
    id("java")
    id("idea")
    id("eclipse")
    id("maven-publish")
    id("net.fabricmc.fabric-loom-companion")
    id("net.minecraftforge.gradle")
}

val modId = project.property("mod.id").toString()
val modName = project.property("mod.name").toString()
val modVersion = project.property("mod.version").toString()
val modDescription = project.property("mod.description").toString()
val modLicense = project.property("mod.license").toString()

val minecraftVersion = project.property("minecraft.version").toString()
val minecraftForgeVersion = project.property("minecraftforge.version").toString()

val badpackets = project.property("badpackets.version").toString()

minecraft {
    /*
     * This is a magic helper flag, it will enable access transformers on any
     * minecraft dependencies and look in all sourcesets for a file with
     * the path: META-INF/accesstransformer.cfg
     * It also enables some error messages when the file can not be found, to help users
     * who are using the most default case.
     */
    useDefaultAccessTransformer()
    /* If you wish to support multiple access transformer files,
     * or use the non-standard path, you can specify them directly like this.
     * Note: Forge 1.20.11-61.0.10+ required for multiple/configurable files.
     */
    //accessTransformers = files("src/main/resources/META-INF/accesstransformer.cfg")

    runs {
        configureEach {
            workingDir.convention(layout.projectDirectory.dir("run"))

            systemProperty("forge.logging.markers", "REGISTRIES")

            systemProperty("forge.logging.console.level", "debug")

            systemProperty("eventbus.api.strictRuntimeChecks", "true")

            systemProperty("forge.enabledGameTestNamespaces", "minecraft")

            args("-mixin.config=${modId}.mixins.json")
        }

        register("client")

        register("server") {
            args("--nogui")
        }

        register("gameTestServer")
    }
}

repositories {
    minecraft.mavenizer(this)
    maven (fg.forgeMaven)
    maven (fg.minecraftLibsMaven)
    mavenCentral()
}

dependencies {
    // This will automatically have the transformer applied because we used minecraft.accessTransformers
    implementation (minecraft.dependency("net.minecraftforge:forge:$minecraftVersion-$minecraftForgeVersion"))

    compileOnly(project(":common")) {
        exclude("com.mojang")
        exclude("net.fabricmc")
    }
    runtimeOnly("lol.bai:badpackets:forge-$badpackets")

    annotationProcessor ("net.minecraftforge:eventbus-validator:7.0.1")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8" // Use the UTF-8 charset for Java compilation
}

tasks.compileJava {
    source(project(":common").sourceSets.main.get().java)
}

tasks.processResources {
    from(project(":common").sourceSets.main.get().resources)

    // remove refmap on neoforge
    doLast {
        file(outputs.files.asFileTree.first { it.name.equals("dynamicdimensions.mixins.json") }.apply {
            val parse = groovy.json.JsonSlurper().parse(this)!! as MutableMap<*, *>
            parse.remove("refmap")
            writeText(groovy.json.JsonOutput.toJson(parse))
        })
    }
}

tasks.javadoc {
    source(project(":common").sourceSets.main.get().allJava)
}

tasks.named<Jar>("jar") {
    manifest {
        // Add our config to the manifest of our jar to have Mixin detect us at runtime.
        attributes["MixinConfigs"] = "${modId}.mixins.json"
    }
}
