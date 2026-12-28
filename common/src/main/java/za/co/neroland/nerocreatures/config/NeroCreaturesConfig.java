package za.co.neroland.nerocreatures.config;

import za.co.neroland.nerolandcore.config.ConfigManager;
import za.co.neroland.nerolandcore.config.ConfigSchema;
import za.co.neroland.nerolandcore.config.ConfigValue;
import za.co.neroland.nerocreatures.NeroCreaturesCommon;

/**
 * NeroCreatures config schema, built on Neroland Core's config framework
 * (file {@code nerocreatures.properties}, hot-reloadable via {@code /neroland config reload}).
 * Registered once from {@link NeroCreaturesCommon#init()}.
 *
 * <p>Every gameplay value is {@code serverAuthoritative}: spawning, AI aggression, drops, caps and
 * boss scaling are all decided by the server, and clients are told the values rather than choosing
 * them.
 *
 * <p><b>POPIA/GDPR:</b> {@code telemetryEnabled} is deliberately <b>not</b> server-authoritative —
 * anonymous crash reporting is a per-client opt-out that a server must never force on or off. The
 * server-sync snapshot carries only config keys/values, never player data.
 */
public final class NeroCreaturesConfig {

    public static final ConfigSchema SCHEMA =
            ConfigSchema.create(NeroCreaturesCommon.MOD_ID, "NeroCreatures configuration.");

    // --- Crash telemetry (client-local opt-out) -----------------------------
    private static final ConfigValue<Boolean> TELEMETRY = SCHEMA.bool(
            "telemetryEnabled", true, false,
            "send anonymous, NeroCreatures-only crash reports (Sentry, EU servers) - stack trace, "
                    + "mod/MC/loader/OS/Java versions, your other installed mods, this mod's config, "
                    + "recent in-game actions, anonymous stability/timing; no IP, username, UUID, world "
                    + "data, pet ownership or chat; file paths scrubbed of your account name. "
                    + "On by default; set false to opt out of all of it (takes effect on restart). See PRIVACY.md");

    // --- Spawning (server-authoritative) ------------------------------------
    public static final ConfigValue<Boolean> SPAWNS_ENABLED = SCHEMA.bool(
            "spawnsEnabled", true, true,
            "Master switch for NeroCreatures' natural spawning. false = creatures only appear from "
                    + "spawn eggs, structures and explicit summons.");

    public static final ConfigValue<Double> GLOBAL_SPAWN_WEIGHT_MULTIPLIER = SCHEMA.doubleRange(
            "globalSpawnWeightMultiplier", 1.0D, 0.0D, 10.0D, true,
            "Multiplies every creature's spawn weight. 0 = no natural spawns at all, 2.0 = twice as "
                    + "common. Per-creature weights live in code (spawn/CreatureSpawns), not here.");

    public static final ConfigValue<Integer> MAX_CREATURES_PER_CHUNK = SCHEMA.intRange(
            "maxCreaturesPerChunk", 8, 0, 128, true,
            "Hard cap on NeroCreatures mobs alive in one chunk. Enforced at placement time, so a "
                    + "full chunk simply gets no new spawn.");

    public static final ConfigValue<Integer> MAX_CREATURES_PER_DIMENSION = SCHEMA.intRange(
            "maxCreaturesPerDimension", 200, 0, 10000, true,
            "Hard cap on NeroCreatures mobs alive in one dimension. The safety net behind the "
                    + "per-chunk cap; also bounds how much work the spawn engine can create.");

    // --- Combat / AI (server-authoritative) ---------------------------------
    public static final ConfigValue<Double> HOSTILE_AGGRESSION_MULTIPLIER = SCHEMA.doubleRange(
            "hostileAggressionMultiplier", 1.0D, 0.0D, 5.0D, true,
            "Scales hostile creatures' detection range and attack pressure. 0 = they never seek a "
                    + "target on their own (they still retaliate).");

    public static final ConfigValue<Boolean> PIRATE_VILLAGER_AGGRESSION = SCHEMA.bool(
            "pirateVillagerAggression", false, true,
            "Whether Space Pirates also attack villagers and colony NPCs (anything in the "
                    + "nerocreatures:pirate_raid_targets entity-type tag). OFF by default: a raider "
                    + "band wiping out a village is something a server should have to opt into. "
                    + "Pirates always attack players regardless.");

    public static final ConfigValue<Double> DROP_RATE_MULTIPLIER = SCHEMA.doubleRange(
            "dropRateMultiplier", 1.0D, 0.0D, 10.0D, true,
            "Scales the BONUS rolls NeroCreatures adds on top of a creature's loot table. The base "
                    + "table is untouched so data packs stay predictable.");

    // --- Bosses (server-authoritative) --------------------------------------
    public static final ConfigValue<Boolean> NATURAL_BOSS_SPAWNS_ENABLED = SCHEMA.bool(
            "naturalBossSpawnsEnabled", true, true,
            "Whether bosses can appear on their own in arena-like terrain. false = bosses exist only "
                    + "through the summon API / command.");

    public static final ConfigValue<Double> BOSS_DIFFICULTY_MULTIPLIER = SCHEMA.doubleRange(
            "bossDifficultyMultiplier", 1.0D, 0.1D, 10.0D, true,
            "Scales boss damage, phase pacing and add budgets.");

    public static final ConfigValue<Double> BOSS_HP_MULTIPLIER = SCHEMA.doubleRange(
            "bossHpMultiplier", 1.0D, 0.1D, 10.0D, true,
            "Scales boss maximum health. Separate from bossDifficultyMultiplier so a pack can make a "
                    + "boss long without making it lethal.");

    public static final ConfigValue<Integer> APEX_ALTAR_COOLDOWN_TICKS = SCHEMA.intRange(
            "apexAltarCooldownTicks", 12000, 0, 1008000, true,
            "Ticks an Apex Altar recharges after it summons a boss (per altar). 0 = no cooldown; a live "
                    + "fight still blocks.");

    // --- Ownership caps (server-authoritative) ------------------------------
    public static final ConfigValue<Integer> MAX_PETS_PER_PLAYER = SCHEMA.intRange(
            "maxPetsPerPlayer", 3, 0, 64, true,
            "How many alien pets one player may have tamed at once. 0 disables taming.");

    public static final ConfigValue<Integer> MAX_DRONES_PER_PLAYER = SCHEMA.intRange(
            "maxDronesPerPlayer", 2, 0, 64, true,
            "How many terraforming drones one player may have deployed at once. 0 disables drones.");

    // --- Companion app (link module) -----------------------------------------
    public static final ConfigValue<Integer> LINK_RECALL_COOLDOWN_SECONDS = SCHEMA.intRange(
            "linkRecallCooldownSeconds", 10, 0, 600, true,
            "Seconds a player waits between two companion-app recalls (pet_recall). 0 = no limit beyond "
                    + "the bridge's own per-device limit.");

    public static final ConfigValue<Integer> LINK_COMMAND_COOLDOWN_MILLIS = SCHEMA.intRange(
            "linkCommandCooldownMillis", 1000, 0, 60000, true,
            "Milliseconds a player waits between two companion-app pet orders (pet_command). 0 = no "
                    + "limit beyond the bridge's own per-device limit.");

    // --- World-changing abilities (server-authoritative) ----------------------
    // Every key is still subject to the mobGriefing rule, the loader's place check and, for owned
    // creatures, the owner's own build permission (world/CreatureGriefing). Default true.
    public static final ConfigValue<Boolean> LUMEN_MOTH_LIGHT = SCHEMA.bool(
            "lumenMothLight", true, true,
            "Tamed Lumen Moths place a moving light block (air only). false = glow particles and Night Vision for the owner instead.");

    public static final ConfigValue<Boolean> LODE_TORTOISE_NODULES = SCHEMA.bool(
            "lodeTortoiseNodules", true, true,
            "Lode Tortoises grow ore nodules (entity state; never breaks a block). Balance switch.");

    public static final ConfigValue<Integer> LODE_TORTOISE_NODULE_TICKS = SCHEMA.intRange(
            "lodeTortoiseNoduleTicks", 36000, 1200, 240000, true,
            "Ticks of grazing for a Lode Tortoise to grow ready nodules of a common ore (rare ores take "
                    + "4x). New tortoises use the new value.");

    public static final ConfigValue<Integer> MAX_NODULES_PER_HARVEST = SCHEMA.intRange(
            "maxNodulesPerHarvest", 4, 0, 16, true,
            "Most items one Lode Tortoise nodule harvest yields after the Bountiful roll. 0 = nodules "
                    + "yield nothing.");

    public static final ConfigValue<Boolean> DUST_DEVIL_THROWS_ITEMS = SCHEMA.bool(
            "dustDevilThrowsItems", true, true,
            "Dust Devils fling ground items. false = they throw players only.");

    public static final ConfigValue<Boolean> MAGMA_WADER_SLAG = SCHEMA.bool(
            "magmaWaderSlag", true, true,
            "Magma Waders leave temporary slag crust. false = fire damage, no block.");

    public static final ConfigValue<Boolean> RIME_YAK_FREEZES_WATER = SCHEMA.bool(
            "rimeYakFreezesWater", true, true,
            "Rime Yaks turn still surface water into frosted ice that melts back. false = the aura only slows and cools.");

    public static final ConfigValue<Integer> RIME_YAK_WOOL_REGROW_TICKS = SCHEMA.intRange(
            "rimeYakWoolRegrowTicks", 6000, 1200, 72000, true,
            "Ticks for a shorn Rime Yak to regrow full wool.");

    public static final ConfigValue<Integer> RIME_YAK_MILK_COOLDOWN_TICKS = SCHEMA.intRange(
            "rimeYakMilkCooldownTicks", 2400, 200, 72000, true,
            "Ticks between milkings of one Rime Yak.");

    public static final ConfigValue<Boolean> PRISM_STAG_HERD_AURA = SCHEMA.bool(
            "prismStagHerdAura", true, true,
            "Prism Stag herds (3+ adults) give nearby players a short Regeneration I at night. false: no aura; "
                    + "antlers still grow and shed.");

    public static final ConfigValue<Boolean> MOSSBACK_FERTILISES = SCHEMA.bool(
            "mossbackFertilises", true, true,
            "Mossbacks bone-meal the grass they graze. false = they graze with no effect.");

    public static final ConfigValue<Boolean> SPORE_DRIFTER_GROWTH = SCHEMA.bool(
            "sporeDrifterGrowth", true, true,
            "Spore Drifters give extra growth ticks to crops below them. false = particles only.");

    public static final ConfigValue<Boolean> BLOOM_HOST_SPORELINGS = SCHEMA.bool(
            "bloomHostSporelings", true, true,
            "Bloom Hosts raise sporelings from mobs they kill (hard caps always apply). false = no sporelings.");

    public static final ConfigValue<Boolean> BLOOM_HOST_INFECTS_LIVESTOCK = SCHEMA.bool(
            "bloomHostInfectsLivestock", false, true,
            "Bloom Hosts may also hunt and raise sporelings from bred livestock (babies, animals in love or "
                    + "that bred recently). Tamed, leashed and named animals are always spared. false = spared too.");

    public static final ConfigValue<Boolean> MAGNET_CRAB_STEALS = SCHEMA.bool(
            "magnetCrabSteals", true, true,
            "Wild Magnet Crabs pick up metal items and return them on death. false = they ignore items.");

    public static final ConfigValue<Boolean> MAGNET_CRAB_COLLECTS = SCHEMA.bool(
            "magnetCrabCollects", true, true,
            "Tamed Magnet Crabs move nearby ground items (unthrown, or thrown by their owner) to the owner. false = off.");

    public static final ConfigValue<Boolean> SLAG_BEETLE_SMELTING = SCHEMA.bool(
            "slagBeetleSmelting", true, true,
            "Slag Beetles eat raw ore thrown by their owner and return it smelted. false = they ignore items.");

    public static final ConfigValue<Boolean> SCRAP_HULK_ASSEMBLY = SCHEMA.bool(
            "scrapHulkAssembly", true, true,
            "Scrap Hulks assemble from nearby mechanical deaths (hard caps always apply). false = no hulk.");

    public static final ConfigValue<Boolean> BOSS_ARENA_BLOCKS = SCHEMA.bool(
            "bossArenaBlocks", true, true,
            "Bosses raise temporary arena blocks (air only, removed at fight end). false = entity-only fallbacks.");

    public static final ConfigValue<Boolean> TERRAFORMING_DRONE_WORK = SCHEMA.bool(
            "terraformingDroneWork", true, true,
            "Terraforming Drones grow crops in their work area. false = they idle.");

    public static final ConfigValue<Boolean> CACHE_MIMIC_SPAWNS = SCHEMA.bool(
            "cacheMimicSpawns", true, true,
            "Cache Mimics spawn in wrecks. false = no natural Cache Mimics.");

    public static final ConfigValue<Boolean> STATIC_SWARM_DRAIN = SCHEMA.bool(
            "staticSwarmDrain", true, true,
            "Static Swarms drain chargeable items (plasma sacs, or items a mod registers) and thrown Static Jars disable machines. false = swarms only shock; jars do nothing.");

    public static final ConfigValue<Integer> STRATA_HOUND_RANGE = SCHEMA.intRange(
            "strataHoundRange", 24, 4, 48, true,
            "How far (blocks) a Strata Hound scans for ore. Read-only scan, cached.");

    // --- Mounts and eggs (server-authoritative) -------------------------------
    public static final ConfigValue<Boolean> MOUNT_OWNER_ONLY = SCHEMA.bool(
            "mountOwnerOnly", true, true,
            "Only a mount's owner may ride it. false = anyone may ride; only the owner may open "
                    + "panniers, unsaddle or command it.");

    public static final ConfigValue<Integer> MAX_MOUNTS_PER_PLAYER = SCHEMA.intRange(
            "maxMountsPerPlayer", 2, 0, 16, true,
            "How many mounts one player may own at once. Mounts do not count against maxPetsPerPlayer.");

    public static final ConfigValue<Integer> MAX_INCUBATING_EGGS_PER_PLAYER = SCHEMA.intRange(
            "maxIncubatingEggsPerPlayer", 8, 0, 64, true,
            "How many creature eggs one player may have incubating at once.");

    public static final ConfigValue<Integer> MOUNT_STAMINA_REGEN_TICKS = SCHEMA.intRange(
            "mountStaminaRegenTicks", 10, 1, 200, true,
            "Ticks per point of mount stamina regained (stamina is 0-100).");

    public static final ConfigValue<Integer> MOUNT_ABILITY_COST = SCHEMA.intRange(
            "mountAbilityCost", 35, 0, 100, true,
            "Stamina a mount's leap or blink costs.");

    // --- Overworld spawns (server-authoritative) -------------------------------
    public static final ConfigValue<Boolean> OVERWORLD_SPAWNS = SCHEMA.bool(
            "overworldSpawns", true, true,
            "Lumen Moths, Lode Tortoises and Static Swarms also spawn in the overworld. Nerospace is "
                    + "not needed for these three.");

    public static final ConfigValue<Integer> OVERWORLD_SPAWN_CAP = SCHEMA.intRange(
            "overworldSpawnCap", 12, 0, 64, true,
            "The most Lumen Moths, Lode Tortoises and Static Swarms alive in the overworld at once.");

    // --- Tick budget (server-authoritative) ------------------------------------
    public static final ConfigValue<Integer> FAR_TICK_DISTANCE = SCHEMA.intRange(
            "farTickDistance", 48, 16, 256, true,
            "A creature with no player within this many blocks is 'far' and runs its own AI work "
                    + "on fewer ticks. Movement and physics are not slowed.");

    public static final ConfigValue<Integer> FAR_TICK_INTERVAL = SCHEMA.intRange(
            "farTickInterval", 4, 1, 20, true,
            "A far creature runs its own AI work on one tick in this many. 1 = never slow down.");

    // --- Alphas (server-authoritative) -------------------------------------------
    public static final ConfigValue<Boolean> ALPHAS_ENABLED = SCHEMA.bool(
            "alphasEnabled", true, true,
            "Rare, larger 'alpha' versions of hostile creatures can spawn. false = no new alphas "
                    + "(existing ones keep their state).");

    public static final ConfigValue<Double> ALPHA_CHANCE_MULTIPLIER = SCHEMA.doubleRange(
            "alphaChanceMultiplier", 1.0D, 0.0D, 10.0D, true,
            "Multiplies the alpha spawn chance from the data pack (alpha/settings.json). 0 = no new "
                    + "alphas, 2.0 = twice as likely.");

    public static final ConfigValue<Integer> ALPHA_MAX_PER_DIMENSION = SCHEMA.intRange(
            "alphaMaxPerDimension", -1, -1, 64, true,
            "The most alphas loaded in one dimension. -1 = use the data pack value "
                    + "(alpha/settings.json, 4 by default); 0 = no new alphas.");

    // --- Habitat blocks (server-authoritative) ---------------------------------
    public static final ConfigValue<Integer> FEEDING_TROUGH_INTERVAL_TICKS = SCHEMA.intRange(
            "feedingTroughIntervalTicks", 200, 0, 24000, true,
            "Ticks between a trough's feeding pulses. 0 = troughs never feed.");

    public static final ConfigValue<Integer> FEEDING_TROUGH_MAX_LIVESTOCK = SCHEMA.intRange(
            "feedingTroughMaxLivestock", 16, 2, 256, true,
            "A trough feeds no pair while this many livestock (babies included) are within its range.");

    public static final ConfigValue<Integer> INCUBATOR_HATCH_TICKS = SCHEMA.intRange(
            "incubatorHatchTicks", 24000, 1200, 240000, true,
            "Unpowered incubator hatch time in ticks.");

    public static final ConfigValue<Integer> INCUBATOR_POWERED_HATCH_TICKS = SCHEMA.intRange(
            "incubatorPoweredHatchTicks", 6000, 600, 240000, true,
            "Fully powered incubator hatch time in ticks. Not shorter than the unpowered time = power gives no speed-up.");

    public static final ConfigValue<Integer> INCUBATOR_ENERGY_PER_TICK = SCHEMA.intRange(
            "incubatorEnergyPerTick", 20, 0, 10000, true,
            "Energy an incubator pulls per tick from adjacent storages. 0 = power ignored (always the unpowered rate).");

    public static final ConfigValue<Integer> LURE_BEACON_BAIT_TICKS = SCHEMA.intRange(
            "lureBeaconBaitTicks", 6000, 0, 72000, true,
            "Ticks one bait item burns in a Lure Beacon. 0 = lure beacons do nothing.");

    public static final ConfigValue<Double> LURE_BEACON_WEIGHT_MULTIPLIER = SCHEMA.doubleRange(
            "lureBeaconWeightMultiplier", 4.0D, 1.0D, 8.0D, true,
            "Spawn-weight multiplier for the lured species within 24 blocks of a lit Lure Beacon (hard-clamped to 8; 1 = no effect).");

    public static final ConfigValue<Integer> SONIC_WARD_FUEL_TICKS = SCHEMA.intRange(
            "sonicWardFuelTicks", 6000, 0, 72000, true,
            "Ticks one fuel item burns in a Sonic Ward. 0 = sonic wards do nothing.");

    public static final ConfigValue<Integer> NEST_HEAL_INTERVAL_TICKS = SCHEMA.intRange(
            "nestHealIntervalTicks", 200, 0, 24000, true,
            "A creature resting at its nest heals 1 HP this often (ticks). 0 = no healing.");

    // --- Creature gear (server-authoritative) -----------------------------------
    public static final ConfigValue<Integer> MIRROR_SHIELD_COOLDOWN_TICKS = SCHEMA.intRange(
            "mirrorShieldCooldownTicks", 200, 20, 6000, true,
            "Ticks between Mirror Shield reflections (one projectile each).");

    public static final ConfigValue<Boolean> LURKER_CLOAK_SILENCES = SCHEMA.bool(
            "lurkerCloakSilences", true, true,
            "Lurker Cloak wearers are silent to sound hunters unless sprinting. false = the cloak does nothing.");

    public static final ConfigValue<Integer> BLINK_CHARM_COOLDOWN_TICKS = SCHEMA.intRange(
            "blinkCharmCooldownTicks", 100, 20, 6000, true,
            "Blink Charm cooldown in ticks. A failed blink (no room) costs none.");

    public static final ConfigValue<Integer> BLINK_CHARM_RANGE = SCHEMA.intRange(
            "blinkCharmRange", 8, 2, 16, true,
            "Blink Charm distance in blocks.");

    public static final ConfigValue<Integer> RIME_FLASK_COOLDOWN_TICKS = SCHEMA.intRange(
            "rimeFlaskCooldownTicks", 1200, 20, 24000, true,
            "Rime Flask cooldown in ticks (10 s fire resistance and put out).");

    public static final ConfigValue<Integer> HEAT_GLAND_GREAVES_LAVA_TICKS = SCHEMA.intRange(
            "heatGlandGreavesLavaTicks", 100, 1, 400, true,
            "Ticks of lava walking per Heat-gland Greaves charge.");

    public static final ConfigValue<Integer> HEAT_GLAND_GREAVES_COOLDOWN_TICKS = SCHEMA.intRange(
            "heatGlandGreavesCooldownTicks", 600, 20, 24000, true,
            "Heat-gland Greaves recharge in ticks after the charge is spent.");

    public static final ConfigValue<Integer> GRAVITON_BOOTS_GRAVITY_PERCENT = SCHEMA.intRange(
            "gravitonBootsGravityPercent", 50, 20, 90, true,
            "Gravity (percent) while Graviton Boots are active (sneak = normal); plus 4 blocks of safe fall.");

    public static final ConfigValue<Integer> RESONANT_WHISTLE_COOLDOWN_TICKS = SCHEMA.intRange(
            "resonantWhistleCooldownTicks", 600, 20, 24000, true,
            "Resonant Whistle cooldown in ticks.");

    public static final ConfigValue<Integer> RESONANT_WHISTLE_RANGE = SCHEMA.intRange(
            "resonantWhistleRange", 48, 8, 128, true,
            "Resonant Whistle range in blocks: your own loaded pets and mounts in the same dimension only, at most 8 per call; sitting ones stay.");

    public static final ConfigValue<Integer> CHITIN_BULWARK_COOLDOWN_TICKS = SCHEMA.intRange(
            "chitinBulwarkCooldownTicks", 1800, 20, 24000, true,
            "Chitin Bulwark brace cooldown in ticks (Absorption II for 10 s at 40% health or less). Its knockback resistance while held is always on.");

    public static final ConfigValue<Integer> BLOOM_AMULET_COOLDOWN_TICKS = SCHEMA.intRange(
            "bloomAmuletCooldownTicks", 900, 20, 24000, true,
            "Bloom Amulet pulse cooldown in ticks (Regeneration I for 5 s at 60% health or less; never stacks).");

    public static final ConfigValue<Boolean> SPACE_PIRATE_TAKES_CONTRABAND = SCHEMA.bool(
            "spacePirateTakesContraband", true, true,
            "Space Pirates pick up loose contraband (also needs mobGriefing). false = they ignore items. Carried loot (max 16) drops on death.");

    // --- living ecosystem (balance, wild nests, territories, migrating herds) ---

    public static final ConfigValue<Boolean> WILD_BALANCE = SCHEMA.bool(
            "wildBalance", true, true,
            "Grazers and predators of a region grow scarcer when they are killed and recover over the days; scarce ones spawn less.");

    public static final ConfigValue<Integer> WILD_BALANCE_RECOVERY = SCHEMA.intRange(
            "wildBalanceRecoveryPerDay", 8, 1, 50, true,
            "How far a region recovers per Minecraft day, in points of 100.");

    public static final ConfigValue<Boolean> WILD_NESTS = SCHEMA.bool(
            "wildNests", true, true,
            "Wild creatures build nests and raise young in them. false = no new nests, and standing ones rest.");

    public static final ConfigValue<Double> WILD_NEST_CHANCE = SCHEMA.doubleRange(
            "wildNestChance", 0.04D, 0.0D, 1.0D, true,
            "Chance that a naturally spawned group of a nesting species builds a nest.");

    public static final ConfigValue<Integer> MAX_WILD_NESTS = SCHEMA.intRange(
            "maxWildNestsPerDimension", 24, 0, 128, true,
            "Most wild nests in one dimension.");

    public static final ConfigValue<Integer> WILD_NEST_RESIDENTS = SCHEMA.intRange(
            "wildNestResidents", 3, 1, 8, true,
            "Creatures one wild nest raises and keeps up; an old nest holds one more.");

    public static final ConfigValue<Integer> WILD_NEST_RAISE_SECONDS = SCHEMA.intRange(
            "wildNestRaiseSeconds", 300, 30, 3600, true,
            "Seconds a wild nest needs to lay or hatch one egg while a player is within 64 blocks.");

    public static final ConfigValue<Double> RARE_EGG_CHANCE = SCHEMA.doubleRange(
            "rareEggChance", 0.03D, 0.0D, 1.0D, true,
            "Chance that an egg taken from a wild nest is a rare one.");

    public static final ConfigValue<Boolean> NEST_TERRITORIES = SCHEMA.bool(
            "nestTerritories", true, true,
            "Nest residents drive off rival predators and visitors who linger. false = only whoever takes an egg or breaks the nest.");

    public static final ConfigValue<Integer> TERRITORY_LINGER_SECONDS = SCHEMA.intRange(
            "territoryLingerSeconds", 12, 5, 300, true,
            "Seconds a visitor may stay on nest ground before its residents attack.");

    public static final ConfigValue<Boolean> MIGRATING_HERDS = SCHEMA.bool(
            "migratingHerds", true, true,
            "Herds wander between grazing grounds. false = none; standing herds wait in their record.");

    public static final ConfigValue<Integer> MAX_HERDS = SCHEMA.intRange(
            "maxHerdsPerDimension", 4, 0, 16, true,
            "Most migrating herds in one dimension.");

    public static final ConfigValue<Integer> HERD_SIZE_MAX = SCHEMA.intRange(
            "herdSizeMax", 9, 4, 24, true,
            "Most animals in one migrating herd.");

    public static final ConfigValue<Boolean> FIELD_REPORTS = SCHEMA.bool(
            "fieldReports", true, true,
            "The Field Scanner reports on the country when it is held up with no creature in its sights.");

    // --- Conservatory (server-authoritative) ---

    public static final ConfigValue<Boolean> CONSERVATORY_ENABLED = SCHEMA.bool(
            "conservatoryEnabled", true, true,
            "Conservatory Hearts tend the room they stand in. false = a heart does nothing; rare species then cannot breed.");

    public static final ConfigValue<Integer> CONSERVATORY_MAX_CELLS = SCHEMA.intRange(
            "conservatoryMaxCells", 4096, 256, 4096, true,
            "Largest conservatory, in blocks of space inside. A bigger room does not count.");

    public static final ConfigValue<Double> CONSERVATORY_GROWTH_FACTOR = SCHEMA.doubleRange(
            "conservatoryGrowthFactor", 2.0D, 1.0D, 4.0D, true,
            "How many times faster the young grow, parents rest and eggs hatch at comfort 100 (less with less comfort). 1 = no faster.");

    public static final ConfigValue<Double> CONSERVATORY_RARE_CHANCE = SCHEMA.doubleRange(
            "conservatoryRareChance", 0.15D, 0.0D, 1.0D, true,
            "Chance that a fed pair of two matching species lays a rare egg in a conservatory of comfort 70 or more. 0 = never.");

    public static final ConfigValue<Integer> CONSERVATORY_ENERGY_PER_TICK = SCHEMA.intRange(
            "conservatoryEnergyPerTick", 20, 0, 10000, true,
            "Energy a working Conservatory Heart takes per tick from adjacent storages for half as much extra growth again. 0 = power ignored.");

    // Titans and the Hunt Horn
    public static final ConfigValue<Boolean> TITANS_ENABLED = SCHEMA.bool(
            "titansEnabled", true, true,
            "One titan may roam each world. false = none comes and one that is there stays out of sight until this is on again.");

    public static final ConfigValue<Integer> TITAN_RETURN_DAYS = SCHEMA.intRange(
            "titanReturnDays", 5, 1, 100, true,
            "Minecraft days after a titan fell before the next one may come to that world.");

    public static final ConfigValue<Integer> HUNT_HORN_COOLDOWN_SECONDS = SCHEMA.intRange(
            "huntHornCooldownSeconds", 30, 1, 3600, true,
            "Seconds between two calls of the Hunt Horn.");

    public static final ConfigValue<Integer> TITAN_GLIDER_SINK_PERCENT = SCHEMA.intRange(
            "titanGliderSinkPercent", 12, 5, 60, true,
            "How fast a worn Sky Sail Glider sinks, in hundredths of a block a tick (12 = 2.4 blocks a second).");

    private NeroCreaturesConfig() {
    }

    /**
     * Whether anonymous NeroCreatures-only crash reporting is on (default true, opt-out).
     * Read once at bootstrap by {@code NeroCreaturesTelemetry.init()}; changes take effect on restart.
     */
    public static boolean isTelemetryEnabled() {
        return TELEMETRY.get();
    }

    /** Registers the schema with Core's ConfigManager. Called once from common init. */
    public static void init() {
        ConfigManager.register(SCHEMA);
    }
}
