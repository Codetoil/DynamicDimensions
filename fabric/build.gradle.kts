val modId = project.property("mod.id").toString()
val minecraftVersion = project.property("minecraft.version").toString()
val fabricLoaderVersion = project.property("fabric.loader.version").toString()
val fabricAPIVersion = project.property("fabric.api.version").toString()
val fabricModules = project.property("fabric.api.modules").toString().split(',')
val badpackets = project.property("badpackets.version").toString()

plugins {
    id("net.fabricmc.fabric-loom")
}

loom {
    // configure access widener
    if (project(":fabric").file("src/main/resources/${modId}.classtweaker").exists()) {
        accessWidenerPath.set(project(":fabric").file("src/main/resources/${modId}.classtweaker"))
    }

    // disable Minecraft-altering loom features, so that we can have one less copy of Minecraft
    interfaceInjection.enableDependencyInterfaceInjection.set(false)
    interfaceInjection.getIsEnabled().set(false)
    enableTransitiveAccessWideners.set(false)

    runs {
        named("client") {
            client()
            name("Client")
        }
        named("server") {
            server()
            name("Server")
        }
        create("gametest") {
            server()
            name("GameTest")
            property("fabric-api.gametest")
            vmArgs("-ea")
        }

        configureEach {
            runDir("run")
            ideConfigGenerated(true)
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:$fabricLoaderVersion")
    compileOnly(project(":common"))

    fabricModules.forEach {
        implementation(fabricApi.module(it, fabricAPIVersion))
    }
    runtimeOnly("net.fabricmc.fabric-api:fabric-api:$fabricAPIVersion")
    runtimeOnly("lol.bai:badpackets:fabric-$badpackets")
}

tasks.compileJava {
    source(project(":common").sourceSets.main.get().java)
}

tasks.processResources {
    from(project(":common").sourceSets.main.get().resources)
}

tasks.javadoc {
    source(project(":common").sourceSets.main.get().allJava)
}

tasks.validateAccessWidener {
    enabled = false // access widener validated by :common
}
