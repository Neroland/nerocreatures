package za.co.neroland.nerocreatures.telemetry;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.logging.log4j.LogManager;

import io.sentry.Breadcrumb;
import io.sentry.IScopes;
import io.sentry.ITransaction;
import io.sentry.Scope;
import io.sentry.Scopes;
import io.sentry.SentryClient;
import io.sentry.SentryEvent;
import io.sentry.SentryLevel;
import io.sentry.SentryOptions;
import io.sentry.SpanStatus;
import io.sentry.UncaughtExceptionHandlerIntegration;
import io.sentry.protocol.Message;
import io.sentry.protocol.SentryException;
import io.sentry.protocol.SentryStackFrame;
import io.sentry.protocol.SentryStackTrace;

import za.co.neroland.nerolandcore.telemetry.RegistrationKnockOn;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.platform.Services;

/**
 * Crash/error reporting for NeroCreatures via Sentry (EU ingest), built to satisfy both the
 * CurseForge moderation rule (external analytics must be disclosed and opt-out-able) and
 * POPIA/GDPR data-minimisation:
 *
 * <ul>
 *   <li><b>Opt-out:</b> gated on {@code telemetryEnabled} in {@link NeroCreaturesConfig} (default
 *       ON, disclosed). Set it false to stop reporting (takes effect on restart).</li>
 *   <li><b>NeroCreatures errors only:</b> {@code beforeSend} drops any event whose stack trace does
 *       not touch {@code za.co.neroland.nerocreatures}.</li>
 *   <li><b>No personal data:</b> {@code sendDefaultPii=false} (no IP), no server/host name, no user
 *       identity, no player names/UUIDs, no world, pet-ownership or boss-contribution data, and
 *       OS-account names are scrubbed from file paths. Remaining payload: stack trace,
 *       mod/MC/loader/OS/Java versions.</li>
 *   <li><b>Bounded volume:</b> per-session de-duplication plus a hard cap of
 *       {@value #MAX_EVENTS_PER_SESSION} events per game session.</li>
 * </ul>
 *
 * <p>{@link #init()} is called once per loader at bootstrap (from {@code NeroCreaturesCommon.init()},
 * right after the config schema is registered) and reads loader facts through
 * {@link Services#PLATFORM}. Reporting is gated only on {@code telemetryEnabled} (default ON);
 * dev/IDE runs report too, tagged {@code environment=development} so they stay out of release
 * metrics. Full disclosure text: {@code PRIVACY.md} / {@code wiki/Telemetry.md}.</p>
 */
public final class NeroCreaturesTelemetry {

    /**
     * ============================ THE UNCONFIGURED-BUILD GUARD ============================
     * While {@link #DSN} equals this literal, every entry point below is a hard no-op:
     * {@link #init()} returns before touching the Sentry SDK, so <b>nothing is ever sent
     * anywhere</b> and no network connection is opened, regardless of the {@code telemetryEnabled}
     * config value.
     *
     * <p>NeroCreatures now ships a real DSN, so this branch is dormant — but <b>do not remove the
     * guard</b>. It is what keeps a fork, a stripped build or a half-configured branch silent
     * instead of crashing on SDK init or reporting into somebody else's project.
     * ===================================================================================
     */
    private static final String PLACEHOLDER_DSN = "https://REPLACE-ME@sentry.invalid/0";

    /**
     * Sentry DSN — a public client key (write-only ingest), safe to ship in the jar. It grants
     * permission to SEND events and nothing else: it cannot read issues, and it identifies the
     * NeroCreatures project, never a player.
     */
    private static final String DSN =
            "https://db8afe4d6bdf48455b359009b9c2e5c7@o4511183823241216.ingest.de.sentry.io/4511854430978128";

    /** Stack traces must contain this package for an event to be sent. */
    private static final String PACKAGE_MARKER = "za.co.neroland.nerocreatures";

    /** Hard cap on events per game session (data minimisation + noise control). */
    private static final int MAX_EVENTS_PER_SESSION = 10;

    /** Cap on how many mod ids are attached as crash context (payload bound). */
    private static final int MAX_MODS_REPORTED = 300;

    private static volatile boolean active;
    private static final AtomicInteger eventsSent = new AtomicInteger();
    private static final Set<String> seenFingerprints = ConcurrentHashMap.newKeySet();
    private static SentryLogAppender appender;
    /**
     * NeroCreatures' own Sentry scopes and client, never the global {@code Sentry} hub: every Nero mod
     * bundles the same Sentry jar, and a global {@code Sentry.init} by any of them would replace the
     * others' client. {@code null} until {@link #start()} succeeds.
     */
    private static volatile IScopes scopes;
    /** Process lifetime; a field so ecj does not flag it as a leaked resource. */
    private static UncaughtExceptionHandlerIntegration uncaughtHandler;

    private NeroCreaturesTelemetry() {
    }

    /** True while the shipped DSN is still the placeholder, i.e. telemetry is wired but inert. */
    private static boolean dsnIsPlaceholder() {
        return PLACEHOLDER_DSN.equals(DSN);
    }

    /**
     * Called once per loader at bootstrap. Starts reporting iff a real DSN is configured AND the
     * player has not opted out ({@code telemetryEnabled=true}, the default). Dev (IDE) runs ALSO
     * report — so the developer can test error reporting end to end — but they are tagged
     * {@code environment=development} / {@code build=development} so they are trivially filtered
     * out of production metrics. Set {@code telemetryEnabled=false} to silence everything (incl.
     * dev).
     */
    public static void init() {
        if (dsnIsPlaceholder()) {
            // No Sentry project configured: stay completely inert. Logged once at DEBUG so a
            // developer can see why no events arrive, without nagging players.
            NeroCreaturesCommon.LOGGER.debug(
                    "[NeroCreatures] Telemetry inert - no Sentry DSN configured in this build.");
            return;
        }
        if (!NeroCreaturesConfig.isTelemetryEnabled()) {
            return;
        }
        start();
    }

    /**
     * Fires a single synthetic Sentry event (a NeroCreatures-originated {@link IllegalStateException})
     * to confirm end-to-end reporting on a real (production) jar. The exception originates in
     * NeroCreatures code so it passes the package-only {@code beforeSend} filter; the per-session
     * de-dup means repeat calls in one session collapse to one event (restart to test again).
     *
     * @return {@code true} if telemetry is active and the event was dispatched; {@code false} if it
     *         was skipped because telemetry is opted out or the DSN is still the placeholder.
     */
    public static boolean sendTestEvent(String origin) {
        if (!active) {
            return false;
        }
        capture(new IllegalStateException(
                "NeroCreatures Sentry test (" + origin + ") — synthetic event, safe to ignore"));
        return true;
    }

    private static synchronized void start() {
        if (active) {
            return;
        }
        String modVersion = Services.PLATFORM.getModVersion();
        boolean dev = Services.PLATFORM.isDevelopmentEnvironment();
        SentryOptions options = baseOptions(modVersion, dev ? "development" : environmentOf(modVersion));
        // Performance: sample a small fraction of traced operations (spawn sweep, boss phase).
        // Timing data only — no personal data in a transaction.
        options.setTracesSampleRate(0.05D);
        options.setBeforeSend((event, hint) -> ForeignMixinFailure.matches(event)
                || RegistrationKnockOn.matches(event.getThrowable()) ? null : filterAndScrub(event));
        IScopes own = isolatedScopes(options, "nerocreatures");
        scopes = own;
        own.configureScope(scope -> {
            scope.setTag("loader", Services.PLATFORM.getPlatformName().toLowerCase(Locale.ROOT));
            scope.setTag("mc_side", Services.PLATFORM.isClient() ? "client" : "dedicated_server");
            scope.setTag("build", dev ? "development" : "production");
            scope.setTag("mc_version", minecraftVersion());
            // Config values — surfaces crashes that only reproduce at non-default settings. These are
            // server/pack settings, never player data.
            scope.setTag("cfg_spawns_enabled",
                    Boolean.toString(NeroCreaturesConfig.SPAWNS_ENABLED.get()));
            scope.setTag("cfg_spawn_weight",
                    Double.toString(NeroCreaturesConfig.GLOBAL_SPAWN_WEIGHT_MULTIPLIER.get()));
            scope.setTag("cfg_max_per_chunk",
                    Integer.toString(NeroCreaturesConfig.MAX_CREATURES_PER_CHUNK.get()));
            scope.setTag("cfg_max_per_dimension",
                    Integer.toString(NeroCreaturesConfig.MAX_CREATURES_PER_DIMENSION.get()));
            // Loaded-mod list (public manifest ids + versions only) for mod-conflict triage.
            try {
                List<String> mods = Services.PLATFORM.getLoadedModIds();
                if (mods != null && !mods.isEmpty()) {
                    if (mods.size() > MAX_MODS_REPORTED) {
                        mods = mods.subList(0, MAX_MODS_REPORTED);
                    }
                    scope.setTag("mod_count", Integer.toString(mods.size()));
                    java.util.Map<String, Object> modContext = new java.util.HashMap<>();
                    modContext.put("count", mods.size());
                    modContext.put("ids", mods);
                    scope.setContexts("loaded_mods", modContext);
                }
            } catch (RuntimeException | LinkageError e) {
                // Mod list not available this early — skip it; the rest of the report is unaffected.
            }
        });
        // Manual release-health session for this play session; closed on a clean JVM shutdown.
        own.startSession();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                own.endSession();
                own.flush(2000L);
            } catch (RuntimeException ignored) {
                // best-effort flush on shutdown
            }
        }, "nerocreatures-sentry-shutdown"));
        if (appender == null) {
            appender = new SentryLogAppender();
            appender.start();
            ((org.apache.logging.log4j.core.Logger) LogManager.getRootLogger()).addAppender(appender);
        }
        active = true;
        NeroCreaturesCommon.LOGGER.info(
                "[NeroCreatures] Telemetry enabled (anonymous error reports, EU servers; opt out via "
                        + "telemetryEnabled=false in config/nerocreatures.properties).");
    }

    /**
     * NeroCreatures' Sentry options. Nothing identifying is ever sent: no IP or identity, no server
     * name. The shutdown hook is ours (it never closes the global hub, which may belong to another mod).
     * Release health is managed by hand (random per-launch session, no user attached).
     */
    static SentryOptions baseOptions(String modVersion, String environment) {
        SentryOptions options = new SentryOptions();
        options.setDsn(DSN);
        options.setRelease("nerocreatures@" + modVersion);
        // Dev/IDE runs report under a dedicated environment so they never mix with real releases.
        options.setEnvironment(environment);
        // POPIA/GDPR: never store the sender's IP address or identity.
        options.setSendDefaultPii(false);
        // The machine's hostname is identifying; never attach it.
        options.setAttachServerName(false);
        options.setEnableUncaughtExceptionHandler(true);
        options.setEnableShutdownHook(false);
        options.setEnableAutoSessionTracking(false);
        return options;
    }

    /**
     * Scopes bound to a client of NeroCreatures' own, independent of the global {@code Sentry} hub.
     * The options are activated here (what {@code Sentry.init} would otherwise do), and the
     * uncaught-exception handler chains to whichever handler was installed before it.
     */
    static IScopes isolatedScopes(SentryOptions options, String creator) {
        options.activate();
        Scopes own = new Scopes(new Scope(options), new Scope(options), new Scope(options), creator);
        own.bindClient(new SentryClient(options));
        if (options.isEnableUncaughtExceptionHandler()) {
            uncaughtHandler = new UncaughtExceptionHandlerIntegration();
            uncaughtHandler.register(own, options);
        }
        return own;
    }

    /**
     * Drops a lightweight, non-identifying breadcrumb onto the current scope — a trail of what the mod
     * was doing (spawn sweep ran, boss phase changed) that rides along with the next error report so a
     * stack trace comes with the path that led to it. No-op when telemetry is off. The message is
     * scrubbed of OS-account paths exactly like every other payload, and must never be given player
     * names, UUIDs or ownership values.
     */
    public static void breadcrumb(String category, String message) {
        IScopes s = scopes;
        if (!active || s == null) {
            return;
        }
        Breadcrumb crumb = new Breadcrumb();
        crumb.setType("default");
        crumb.setCategory(category);
        crumb.setLevel(SentryLevel.INFO);
        crumb.setMessage(scrub(message));
        s.addBreadcrumb(crumb);
    }

    /**
     * Times a unit of work as a sampled Sentry transaction (performance tracing). Returns the body's
     * value. When telemetry is off the body simply runs untraced, so call sites stay branch-free. Only
     * timing + operation name are recorded — never personal data.
     */
    public static <T> T trace(String operation, String name, java.util.function.Supplier<T> body) {
        IScopes s = scopes;
        if (!active || s == null) {
            return body.get();
        }
        ITransaction tx = s.startTransaction(name, operation);
        try {
            return body.get();
        } catch (RuntimeException | Error e) {
            tx.setThrowable(e);
            tx.setStatus(SpanStatus.INTERNAL_ERROR);
            throw e;
        } finally {
            tx.finish();
        }
    }

    /** {@link #trace(String, String, java.util.function.Supplier)} for a body with no return value. */
    public static void trace(String operation, String name, Runnable body) {
        trace(operation, name, () -> {
            body.run();
            return null;
        });
    }

    /**
     * The running Minecraft version (e.g. "26.1.2"), read from the loader's mod list (where "minecraft"
     * is always present) so we stay off version-specific vanilla version APIs. "unknown" if unavailable.
     */
    private static String minecraftVersion() {
        try {
            for (String mod : Services.PLATFORM.getLoadedModIds()) {
                if (mod.startsWith("minecraft ")) {
                    return mod.substring("minecraft ".length());
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // fall through to unknown
        }
        return "unknown";
    }

    /** Maps the mod version's release channel to a Sentry environment. */
    private static String environmentOf(String version) {
        String v = version.toLowerCase(Locale.ROOT);
        if (v.contains("-alpha")) {
            return "alpha";
        }
        if (v.contains("-beta")) {
            return "beta";
        }
        return "production";
    }

    static boolean isActive() {
        return active;
    }

    /** Most throwables {@link #touchesNeroCreatures} inspects; a cause/suppressed graph can be cyclic or very wide. */
    static final int MAX_THROWABLES = 64;

    /**
     * True if any frame of the throwable (or its causes/suppressed) is NeroCreatures code. Walks the graph
     * iteratively with an identity set, so a cycle (an exception suppressed by its own cause, as log4j and
     * some render mods produce) can never recurse without end.
     */
    static boolean touchesNeroCreatures(Throwable root) {
        if (root == null) {
            return false;
        }
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        ArrayDeque<Throwable> queue = new ArrayDeque<>();
        queue.add(root);
        while (!queue.isEmpty() && seen.size() < MAX_THROWABLES) {
            Throwable t = queue.poll();
            if (!seen.add(t)) {
                continue;
            }
            for (StackTraceElement el : t.getStackTrace()) {
                if (el.getClassName().startsWith(PACKAGE_MARKER)) {
                    return true;
                }
            }
            Throwable cause = t.getCause();
            if (cause != null) {
                queue.add(cause);
            }
            for (Throwable s : t.getSuppressed()) {
                if (s != null) {
                    queue.add(s);
                }
            }
        }
        return false;
    }

    /**
     * True for a bare diagnostic stack dump that another mod (or library) logged: a plain
     * {@code Throwable} or {@code Exception} named "Stack trace", with no cause, written by a logger
     * outside NeroCreatures. Such a dump marks a call site, not a failure; it shows our frames only
     * because our code happened to call into the mod that logged it, so it is not reported.
     */
    static boolean isForeignStackDump(Throwable thrown, String loggerName) {
        if (thrown == null || thrown.getCause() != null) {
            return false;
        }
        Class<?> type = thrown.getClass();
        if (type != Throwable.class && type != Exception.class) {
            return false;
        }
        String message = thrown.getMessage();
        if (message == null || !message.trim().equalsIgnoreCase("stack trace")) {
            return false;
        }
        return loggerName == null || !loggerName.startsWith(PACKAGE_MARKER);
    }

    /** Capture an exception already known to touch NeroCreatures code. */
    static void capture(Throwable t) {
        IScopes s = scopes;
        if (!active || s == null || t == null) {
            return;
        }
        s.captureException(t);
    }

    /** Capture a handled exception if it is still clearly from NeroCreatures code. */
    public static void captureHandledException(Throwable t) {
        if (t != null && touchesNeroCreatures(t)) {
            capture(t);
        }
    }

    /** Capture a handled exception with a non-identifying source label for triage. */
    public static void captureHandledException(Throwable t, String source, String operation) {
        IScopes s = scopes;
        if (!active || s == null || t == null || !touchesNeroCreatures(t)) {
            return;
        }
        String safeSource = scrub(String.valueOf(source));
        String safeOperation = scrub(String.valueOf(operation));
        // The (Throwable, ScopeCallback) overload: tags set inside withScope do not reach the event on
        // Sentry Java 8.x. A guard caught this failure, so it is a warning, not a crash.
        s.captureException(t, scope -> {
            scope.setLevel(SentryLevel.WARNING);
            scope.setTag("handled", "true");
            scope.setTag("source", safeSource);
            scope.setExtra("operation", safeOperation);
            scope.setFingerprint(List.of("nerocreatures-handled", safeSource, safeOperation));
        });
    }

    /**
     * Capture a FATAL log line that names NeroCreatures without a throwable. The line itself is never
     * sent: on Forge/NeoForge it can be crash-report text with player and level sections, so the event
     * carries a fixed message and the logger name only (POPIA/GDPR).
     */
    static void captureFatalLine(String loggerName) {
        IScopes s = scopes;
        if (!active || s == null) {
            return;
        }
        SentryEvent event = new SentryEvent();
        event.setLevel(SentryLevel.FATAL);
        Message msg = new Message();
        msg.setFormatted(fatalLineMessage(loggerName));
        event.setMessage(msg);
        s.captureEvent(event);
    }

    /** The fixed text sent for a FATAL log line: the logger name, never the line. */
    static String fatalLineMessage(String loggerName) {
        String logger = loggerName == null || loggerName.isBlank() ? "unknown" : scrub(loggerName);
        if (logger.length() > 200) {
            logger = logger.substring(0, 200);
        }
        return "FATAL log line mentioning " + PACKAGE_MARKER + " from logger '" + logger
                + "' (text withheld for privacy)";
    }

    /**
     * The single privacy/noise gate every outgoing event passes through: keep only
     * NeroCreatures-related events, de-duplicate, rate-limit, and scrub PII. Returning {@code null}
     * drops the event.
     */
    private static SentryEvent filterAndScrub(SentryEvent event) {
        if (!isNeroCreaturesRelated(event)) {
            return null;
        }
        String fingerprint = fingerprintOf(event);
        if (!seenFingerprints.add(fingerprint)) {
            return null; // already reported this session
        }
        if (eventsSent.incrementAndGet() > MAX_EVENTS_PER_SESSION) {
            return null;
        }
        // POPIA/GDPR scrubbing: no user identity, no hostname, no OS-account names in paths.
        event.setUser(null);
        event.setServerName(null);
        List<SentryException> scrubExceptions = event.getExceptions();
        if (scrubExceptions != null) {
            for (SentryException ex : scrubExceptions) {
                String value = ex.getValue();
                if (value != null) {
                    ex.setValue(scrub(value));
                }
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames != null) {
                    for (SentryStackFrame frame : frames) {
                        frame.setAbsPath(null);
                    }
                }
            }
        }
        Message message = event.getMessage();
        if (message != null && message.getFormatted() != null) {
            message.setFormatted(scrub(message.getFormatted()));
        }
        return event;
    }

    private static boolean isNeroCreaturesRelated(SentryEvent event) {
        Throwable t = event.getThrowable();
        if (t != null && touchesNeroCreatures(t)) {
            return true;
        }
        List<SentryException> exceptions = event.getExceptions();
        if (exceptions != null) {
            for (SentryException ex : exceptions) {
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames == null) {
                    continue;
                }
                for (SentryStackFrame frame : frames) {
                    String module = frame.getModule();
                    if (module != null && module.startsWith(PACKAGE_MARKER)) {
                        return true;
                    }
                }
            }
        }
        Message message = event.getMessage();
        String formatted = message == null ? null : message.getFormatted();
        return formatted != null && formatted.contains(PACKAGE_MARKER);
    }

    private static String fingerprintOf(SentryEvent event) {
        StringBuilder sb = new StringBuilder();
        List<SentryException> exceptions = event.getExceptions();
        Message message = event.getMessage();
        if (exceptions != null) {
            for (SentryException ex : exceptions) {
                sb.append(ex.getType()).append('|');
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames != null) {
                    for (SentryStackFrame frame : frames) {
                        String module = frame.getModule();
                        if (module != null && module.startsWith(PACKAGE_MARKER)) {
                            sb.append(module).append(':').append(frame.getLineno()).append('|');
                        }
                    }
                }
            }
        } else if (message != null) {
            String formatted = message.getFormatted();
            if (formatted != null) {
                sb.append(formatted, 0, Math.min(200, formatted.length()));
            }
        }
        return sb.toString();
    }

    /** Removes personal data from free text; see {@link TelemetryScrubber}. */
    static String scrub(String text) {
        return TelemetryScrubber.scrub(text);
    }
}
