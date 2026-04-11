val modId = project.property("mod.id").toString()
val minecraftVersion = project.property("minecraft.version").toString()
val fabricLoaderVersion = project.property("fabric.loader.version").toString()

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

    mixin.useLegacyMixinAp.set(false)
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")

    // loom expects some loader classes to exist, provides mixin and mixin-extras too
    compileOnly("net.fabricmc:fabric-loader:$fabricLoaderVersion")
}
