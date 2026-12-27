import groovy.json.JsonOutput
import za.co.neroland.gradle.argList
import za.co.neroland.gradle.findPython
import za.co.neroland.gradle.pyenvRoot
import za.co.neroland.gradle.pythonCandidates
import za.co.neroland.gradle.runPythonTool

// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, legacy datapack and recipe rewrites, Eclipse projects) is za.co.neroland.controller; this file holds
// what NeroCreatures does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4.1"

neroland {
    dependsOnCore = true
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    forgeJarJarMetadataSplit = false
    // 1.20.x Fabric nodes share the 1.21.1 access widener.
    fabricLegacyAccessWidener = { if (it == "1.20" || it.startsWith("1.20.")) "1.21.1.accesswidener" else "$it.accesswidener" }
    legacyItemModels = false
    legacyLootMatchTool = true
    // The art pipeline has its own syncModels / genAssets tasks (below).
    syncModels = false
    genAssetsScripts = emptyList()

    // Mechanical renames for older lines, applied after Neroland Core's baseline.
    rename("1.21", """("/data/nerocreatures/tags/)(block|entity_type|item)/""", "\$1\$2s/")
    rename("1.21", """("/data/nerocreatures/)loot_table/""", "\$1loot_tables/")
    rename("1.20.5", """key -> (EntityType\.Builder\.of\([^\n]+\n[ \t]+\.sized\([^)\n]+\))\.eyeHeight\(([^)\n]+)\)([^\n]+\.build\(key\))""", "key -> za.co.neroland.nerocreatures.registry.LegacyCreatureDimensions.withEyeHeight(\$1\$3, \$2)")
    rename("1.20.5", """\.build\(key\)(, [0-9.]+F\)\))""", ".build(key.location().toString())\$1")
    rename("1.20.5", """\.saturationModifier\(""", ".saturationMod(")
    rename("1.21.9", """\.spawnProtectionRadius\(\)""", ".getSpawnProtectionRadius()")
    rename("1.20.5", """SpawnPlacements\.isSpawnPositionOk\(type, level, (pos|at)\)""", "net.minecraft.world.level.NaturalSpawner.isSpawnPositionOk(SpawnPlacements.getPlacementType(type), level, \$1, type)")
    rename("1.20.5", """\.validate\(TraitPool::validate\)""", ".flatXmap(TraitPool::validate, TraitPool::validate)")
    rename("1.20.5", """\bAttributes\.(SCALE|SAFE_FALL_DISTANCE)\b""", "za.co.neroland.nerocreatures.registry.LegacyCreatureAttributes.\$1")
    rename("1.20.5", """\bAttributes\.GRAVITY\b""", "za.co.neroland.nerocreatures.registry.LegacyCreatureAttributes.gravity()")
    rename("1.20.2", """public boolean mouseScrolled\(double mouseX, double mouseY, double scrollX, double scrollY\)""", "public boolean mouseScrolled(double mouseX, double mouseY, double scrollY)")
    rename("1.20.2", """void renderBackground\((GuiGraphicsExtractor|GuiGraphics) g, int mouseX, int mouseY, float partialTick\)""", "void renderBackground(\$1 g)")
    rename("1.20.2", """\bmatch\.get\(\)\.value\(\)\.assemble\(""", "match.get().assemble(")
    rename("1.20.5", """\beffect\.getEffect\(\)\.is\((MobEffects\.[A-Z_]+)\)""", "(effect.getEffect() == \$1)")
    rename("1.20.5", """BuiltInRegistries\.(ATTRIBUTE|MOB_EFFECT)\.wrapAsHolder\(BuiltInRegistries\.\1\.(getValue|get)\(id\)\)""", "BuiltInRegistries.\$1.\$2(id)")
    rename("1.20.5", """BuiltInRegistries\.MOB_EFFECT\.wrapAsHolder\(effect\)""", "effect")
    rename("1.20.5", """\.getSpawnAABB\(""", ".getAABB(")
    rename("1.20.5", """SoundEvents\.ARMOR_EQUIP_NETHERITE\.value\(\)""", "SoundEvents.ARMOR_EQUIP_NETHERITE")
    rename("1.20.5", """\.hurtAndBreak\(1, player, hand == InteractionHand\.MAIN_HAND \? EquipmentSlot\.MAINHAND : EquipmentSlot\.OFFHAND\)""", ".hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand))")
    rename("1.20.5", """\.withColor\((CYAN|AMBER)\)""", ".withStyle(style -> style.withColor(\$1))")
    rename("1.20.5", """\bHolder<GameEvent> event\b""", "GameEvent event")
    rename("1.20.5", """\bevent\.is\(GameEvent\.([A-Z_]+)\.key\(\)\)""", "(event == GameEvent.\$1)")
    rename("1.20.5", """\bsetTame\((true|false), true\)""", "setTame(\$1)")
    rename("1.20.5", """player\.getInventory\(\)\.contains\(\(stack\) -> stack\.is\(([^)]+)\.get\(\)\)\)""", "player.getInventory().contains(new ItemStack(\$1.get()))")
    rename("1.20.5", """\bsaveCustomOnly\(registries\)""", "saveWithoutMetadata()")
    rename("1.20.5", """protected InteractionResult useWithoutItem\(BlockState state, Level level, BlockPos pos, Player player,\s*BlockHitResult hit\)""", "public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit)")
    rename("1.20.5", """void defineSynchedData\(SynchedEntityData\.Builder builder\)""", "void defineSynchedData()")
    rename("1.20.5", """super\.defineSynchedData\(builder\)""", "super.defineSynchedData()")
    rename("1.20.5", """CreatureVisuals\.define\(builder, """, "CreatureVisuals.define(entityData, ")
    rename("1.20.5", """\bbuilder\.define\((DATA_[A-Z_]+),""", "entityData.define(\$1,")
    rename("1.20.5", """void define\(SynchedEntityData\.Builder builder,""", "void define(SynchedEntityData builder,")
    rename("1.20.5", """public SpawnGroupData finalizeSpawn\(([^)]*SpawnGroupData \w+)\)""", "public SpawnGroupData finalizeSpawn(\$1, net.minecraft.nbt.CompoundTag spawnData)")
    rename("1.20.5", """super\.finalizeSpawn\(([^)]*), groupData\);""", "super.finalizeSpawn(\$1, groupData, spawnData);")
    rename("1.20.5", """\b((?!super\b)\w+\.finalizeSpawn\([^;]*), (null|groupData)\);""", "\$1, \$2, null);")
    rename("1.20.5", """setTame\((true|false), false\)""", "setTame(\$1)")
    rename("1.20.5", """(\w+)\.consume\((\d+), (\w+)\);""", "if (!\$3.getAbilities().instabuild) { \$1.shrink(\$2); }")
    rename("1.20.5", """stack\.getComponentsPatch\(\)\.isEmpty\(\)""", "!stack.hasTag()")
    rename("1.20.5", """\.igniteForSeconds\(""", ".setSecondsOnFire(")
    rename("1.20.5", """AttributeModifier\.Operation\.ADD_VALUE\b""", "AttributeModifier.Operation.ADDITION")
    rename("1.20.5", """AttributeModifier\.Operation\.ADD_MULTIPLIED_TOTAL\b""", "AttributeModifier.Operation.MULTIPLY_TOTAL")
    rename("1.20.5", """AttributeModifier\.Operation\.ADD_MULTIPLIED_BASE\b""", "AttributeModifier.Operation.MULTIPLY_BASE")
    rename("1.20.5", """Holder<MobEffect>""", "MobEffect")
    rename("1.20.5", """Value(Input|Output)\.of\((\w+), \w+\.registryAccess\(\)\)""", "Value\$1.of(\$2, null)")
    rename("1.20.5", """\b(dims|dimensions|host|size)\.(width|height)\(\)""", "\$1.\$2")
    rename("1.20.5", """\bprotected ([\w.]+ (?:getRenderShape|getShape|getCollisionShape|getVisualShape|getDestroyProgress|rotate|mirror|onRemove|updateShape|tick|randomTick|attack)\()""", "public \$1")
    rename("1.20.5", """void saveAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "void saveAdditional(\$1)")
    rename("1.20.5", """protected void loadAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "public void load(\$1)")
    rename("1.20.5", """super\.saveAdditional\((\w+), registries\)""", "super.saveAdditional(\$1)")
    rename("1.20.5", """super\.loadAdditional\((\w+), registries\)""", "super.load(\$1)")
    rename("1.20.5", """CompoundTag getUpdateTag\((?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "CompoundTag getUpdateTag()")
    rename("1.20.5", """super\.getUpdateTag\(registries\)""", "super.getUpdateTag()")
    rename("1.20.5", """ContainerHelper\.(saveAllItems|loadAllItems)\((\w+), ([\w.]+(?:\(\))?), registries\)""", "ContainerHelper.\$1(\$2, \$3)")
    rename("1.20.5", """Value(Input|Output)\.of\(tag, registries\)""", "Value\$1.of(tag, null)")
    rename("1.20.5", """ItemStack\.isSameItemSameComponents\(""", "ItemStack.isSameItemSameTags(")
    rename("1.20.5", """\b\w*Math\.clamp\(""", "net.minecraft.util.Mth.clamp(")
    rename("1.20.5", """Item\.TooltipContext (?:context|ctx),""", "net.minecraft.world.level.Level tooltipLevel,")
    rename("1.20.5", """\.appendHoverText\(stack, (?:context|ctx),""", ".appendHoverText(stack, tooltipLevel,")
    rename("1.20.5", """import net\.minecraft\.world\.level\.pathfinder\.PathType;""", "import net.minecraft.world.level.pathfinder.BlockPathTypes;")
    rename("1.20.5", """\bPathType\b""", "BlockPathTypes")
    rename("1.20.5", """import net\.minecraft\.world\.entity\.SpawnPlacementTypes;\r?\n""", "")
    rename("1.20.5", """\bSpawnPlacementTypes\.""", "SpawnPlacements.Type.")
    rename("1.20.5", """\bHolder<Attribute>""", "Attribute")
    rename("1.20.5", """\b(player|live|captor)\.registryAccess\(\)""", "\$1.level().registryAccess()")
    rename("1.20.5", """\.getOrThrow\(\)""", ".result().orElseThrow()")
    rename("26.1", """\b(g|graphics|guiGraphics)\.item\(""", "\$1.renderItem(")
    rename("26.1", """\bChunkPos\.containing\(""", "new ChunkPos(")
    rename("26.1", """\.typeHolder\(\)""", ".getItemHolder()")
    rename("1.21.11", """\bnet\.minecraft\.world\.entity\.projectile\.(hurtingprojectile|arrow)\.""", "net.minecraft.world.entity.projectile.")
    rename("1.21.5", """\.snapTo\(""", ".moveTo(")
    rename("1.21.5", """\.isDarkOutside\(\)""", ".isNight()")
    rename("1.21.2", """\.create\((\w+), EntitySpawnReason\.\w+\)""", ".create(\$1)")
    rename("1.21.2", """\.spawnAtLocation\(\w+, """, ".spawnAtLocation(")
    rename("1.21.2", """\.doHurtTarget\(\w+, """, ".doHurtTarget(")
    rename("1.21.2", """\.hurtServer\(\w+, """, ".hurt(")
    rename("1.21.2", """\.build\(key\)\)""", ".build(key.location().toString()))")
    rename("1.21.5", """\.canSpawnEntitiesInChunk\(""", ".isNaturalSpawningAllowed(")
    rename("1.21.2", """\.getMinY\(\)""", ".getMinBuildHeight()")
    rename("1.21.2", """\bInteractionResult\.SUCCESS_SERVER\b""", "InteractionResult.SUCCESS")
    rename("1.21.2", """\.setId\(key\)""", "")
    rename("1.21.2", """\bEntitySpawnReason\.SPAWN_ITEM_USE\b""", "MobSpawnType.SPAWN_EGG")
    rename("1.21.2", """\bEntitySpawnReason\b""", "MobSpawnType")
}

subprojects {
    // Below 1.20.5 the legacy mixins (attribute, entity, projectile; Fabric gravity; explosion below 1.20.3) go in.
    afterEvaluate {
        val node = this
        val sc = node.extensions.findByName("stonecutter") as dev.kikugie.stonecutter.build.StonecutterBuildExtension?
        if (sc == null || !sc.eval(sc.current.version, "<1.20.5")) {
            return@afterEvaluate
        }
        val mixins = mutableListOf("LegacyAttributeSupplierMixin", "LegacyLivingEntityMixin", "LegacyProjectileMixin")
        if (node.parent!!.name == "fabric") {
            mixins.add("LegacyFabricGravityMixin")
        }
        if (sc.eval(sc.current.version, "<1.20.3")) {
            mixins.add("LegacyExplosionMixin")
        }
        node.tasks.named<ProcessResources>("processResources") {
            inputs.property("creatureLegacyMixins", mixins)
            filesMatching("nerocreatures-common.mixins.json") {
                filter { line: String -> line.replace("\"mixins\": []", "\"mixins\": " + JsonOutput.toJson(mixins)) }
            }
        }
    }
    // 1.21.2-1.21.3 read equipment assets from models/equipment/.
    afterEvaluate {
        val node = this
        val sc = node.extensions.findByName("stonecutter") as dev.kikugie.stonecutter.build.StonecutterBuildExtension?
        if (sc == null || !sc.eval(sc.current.version, ">=1.21.2 <1.21.4")) {
            return@afterEvaluate
        }
        node.tasks.named<ProcessResources>("processResources") {
            filesMatching("assets/*/equipment/*.json") {
                path = path.replace("/equipment/", "/models/equipment/")
            }
        }
    }
}

// Art pipeline (on demand, never part of a build). -PmodelSyncArgs=--check reports drift.
fun artPython(args: List<String>) {
    val python = findPython(pythonCandidates(providers.gradleProperty("pythonCmd").orNull, pyenvRoot()), rootProject.projectDir)
            ?: throw GradleException("art pipeline: no Python found; set -PpythonCmd=<path>")
    runPythonTool(python, args, rootProject.projectDir, args[0])
}

tasks.register("syncModels") {
    group = "nerocreatures"
    description = "Generate client/<Id>Model.java from art/models/*.json (tools/gen_entity_models.py)."
    val extra = argList(providers.gradleProperty("modelSyncArgs").getOrElse(""))
    doLast {
        artPython(listOf("tools/gen_entity_models.py") + extra)
    }
}

tasks.register("genAssets") {
    group = "nerocreatures"
    description = "Art kit (tools/art/run.py), entity models, then additive placeholder textures."
    val extra = argList(providers.gradleProperty("modelSyncArgs").getOrElse(""))
    doLast {
        artPython(listOf("tools/art/run.py") + extra)
        artPython(listOf("tools/gen_entity_models.py") + extra)
        if (!extra.contains("--check")) {
            artPython(listOf("tools/gen_textures.py", "--multiloader"))
        }
    }
}
