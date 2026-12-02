import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, common/ source, Maven publishing, Neroland
// Core, Sentry JarJar, JEI/EMI, unit tests, neoforge.mods.toml tokens, runs, ecjCheck - is za.co.neroland.neoforge;
// this file holds what NeroCreatures does differently.
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x branch
// (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to the version it prints.
plugins {
    id("za.co.neroland.neoforge")
}

val node = nerolandNode
val mc = node.mc
val preComponents = node.eval("<1.20.5")

// The unit tests run on the 26.3, 1.21.1 and 1.20.2-1.20.4 cells; the other cells compile them only.
tasks.named<Test>("test") {
    enabled = (mc in listOf("26.3", "1.21.1", "1.20.2", "1.20.3", "1.20.4"))
}
// Dev-only budget probe (0.5.0 creature budget check): `gradlew :neoforge:<mc>:runBudgetProbe -PbudgetProbe`.
// Only exists with -PbudgetProbe. Starts a headless dedicated server on a fresh flat dev world under
// runs/probe, adds the TEST source set (common/src/test/java .../probe/BudgetProbe) to the dev mod so the
// probe can hook server ticks, writes runs/probe/budget-probe-<mc>.txt and halts the server on its own.
// The probe never enters a release jar (jar = main source set only) and is inert without the system property.
if (preComponents) {
    sourceSets.test.get().java.exclude("**/probe/BudgetProbe.java")
}

if (!preComponents && project.hasProperty("budgetProbe")) {
    neoForge {
        runs {
            register("budgetProbe") {
                server()
                sourceSet.set(sourceSets.test)
                gameDirectory.set(file("runs/probe"))
                programArguments.add("--nogui")
                systemProperty("nerocreatures.budgetProbe", "true")
                systemProperty("nerocreatures.budgetProbe.mc", mc)
                // -PgalleryOnly skips probes A and B and runs only the headless gallery check.
                systemProperty("nerocreatures.budgetProbe.galleryOnly", project.hasProperty("galleryOnly").toString())
            }
        }
        mods {
            getByName(rootProject.property("mod_id").toString()) {
                sourceSet(sourceSets.test.get())
            }
        }
    }
    tasks.matching { it.name == "runBudgetProbe" }.configureEach {
        doFirst {
            val dir = file("runs/probe")
            dir.mkdirs()
            project.delete(File(dir, "probe-world"))
            File(dir, "server.properties").writeText(listOf(
                "level-name=probe-world", "level-type=minecraft\\:flat", "generate-structures=false",
                "online-mode=false", "server-port=25599", "spawn-protection=0", "difficulty=normal",
                "view-distance=4", "simulation-distance=4", "max-tick-time=-1", "pause-when-empty-seconds=-1",
                "sync-chunk-writes=false", "enable-query=false", "enable-rcon=false", "motd=nerocreatures budget probe",
            ).joinToString("\n") + "\n")
        }
    }
}
