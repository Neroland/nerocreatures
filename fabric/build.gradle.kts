// A Fabric node (:fabric:<mc>). Everything shared - Loom (loom-remap on obfuscated lines), common/ source, Maven
// publishing, Neroland Core, Sentry, JEI/EMI, fabric.mod.json tokens, the access widener (1.20.x nodes use the
// 1.21.1 one, see stonecutter.gradle.kts), runs, ecjCheck - is za.co.neroland.fabric. NeroCreatures needs nothing
// else here.
plugins {
    id("za.co.neroland.fabric")
}
