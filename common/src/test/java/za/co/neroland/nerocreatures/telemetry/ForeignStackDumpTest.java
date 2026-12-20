package za.co.neroland.nerocreatures.telemetry;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A diagnostic "Stack Trace" dump logged by another mod is not a NeroCreatures failure. */
class ForeignStackDumpTest {

    @Test
    void foreignDumpIsSkipped() {
        assertTrue(NeroCreaturesTelemetry.isForeignStackDump(new Throwable("Stack Trace"), "com.example.Other"));
        assertTrue(NeroCreaturesTelemetry.isForeignStackDump(new Exception("Stack trace"), null));
    }

    @Test
    void ownLoggerIsKept() {
        assertFalse(NeroCreaturesTelemetry.isForeignStackDump(new Throwable("Stack Trace"),
                "za.co.neroland.nerocreatures.Example"));
    }

    @Test
    void realFailuresAreKept() {
        assertFalse(NeroCreaturesTelemetry.isForeignStackDump(new RuntimeException("Stack Trace"), "com.example.Other"));
        assertFalse(NeroCreaturesTelemetry.isForeignStackDump(new Throwable("boom"), "com.example.Other"));
        assertFalse(NeroCreaturesTelemetry.isForeignStackDump(
                new Throwable("Stack Trace", new IllegalStateException()), "com.example.Other"));
        assertFalse(NeroCreaturesTelemetry.isForeignStackDump(null, "com.example.Other"));
    }
}
