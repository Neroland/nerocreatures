package za.co.neroland.nerocreatures.titan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.titan.TitanLedger.Titan;

/** The book of the titans: one a world, never two, never lost, and the same after a restart. */
class TitanLedgerTest {

    private static final String HOME = "minecraft:overworld";
    private static final String MARS = "nerospace:mars";

    private static Titan titan(TitanSpecies species) {
        return Titan.fresh(species, 100.0D, -50.0D, 90.0F);
    }

    @Test
    void aWorldHasOneTitan() {
        TitanLedger ledger = new TitanLedger();
        assertTrue(ledger.arrive(HOME, titan(TitanSpecies.MOUNTAINBACK)));
        assertFalse(ledger.arrive(HOME, titan(TitanSpecies.SKYRAFTER)));
        assertEquals(TitanSpecies.MOUNTAINBACK, ledger.titan(HOME).orElseThrow().species());
        assertTrue(ledger.arrive(MARS, titan(TitanSpecies.STILTSTRIDER)), "another world has its own");
    }

    @Test
    void aTitanHasOneBodyAndOutlivesIt() {
        TitanLedger ledger = new TitanLedger();
        UUID first = new UUID(1L, 1L);
        UUID second = new UUID(2L, 2L);
        assertFalse(ledger.embody(HOME, first), "no titan, no body");
        ledger.arrive(HOME, titan(TitanSpecies.MOUNTAINBACK));
        assertTrue(ledger.embody(HOME, first));
        assertTrue(ledger.embody(HOME, first), "the same body may ask again");
        assertFalse(ledger.embody(HOME, second), "never two");
        ledger.release(HOME, second);
        assertEquals(first, ledger.body(HOME).orElseThrow(), "only its own body lets go");
        ledger.release(HOME, first);
        assertTrue(ledger.body(HOME).isEmpty());
        assertTrue(ledger.titan(HOME).isPresent(), "folding its body never loses the titan");
        assertTrue(ledger.embody(HOME, second));
    }

    @Test
    void aFallenTitanIsGoneOnceAndTheNextOneHasATime() {
        TitanLedger ledger = new TitanLedger();
        ledger.arrive(HOME, titan(TitanSpecies.MOUNTAINBACK));
        ledger.embody(HOME, new UUID(1L, 1L));
        assertTrue(ledger.fell(HOME, 5_000L));
        assertFalse(ledger.fell(HOME, 9_000L), "it falls once");
        assertEquals(5_000L, ledger.returnAt(HOME).orElseThrow());
        assertTrue(ledger.body(HOME).isEmpty());
        assertFalse(ledger.update(HOME, titan(TitanSpecies.MOUNTAINBACK)), "a late write cannot bring it back");
        assertTrue(ledger.titan(HOME).isEmpty());
        assertTrue(ledger.arrive(HOME, titan(TitanSpecies.SKYRAFTER)));
        assertTrue(ledger.returnAt(HOME).isEmpty());
        ledger.setReturn(HOME, 1L);
        assertTrue(ledger.returnAt(HOME).isEmpty(), "no return time while one roams");
    }

    @Test
    void restHealsAndRegrows() {
        Titan hurt = titan(TitanSpecies.MOUNTAINBACK).condition(0.5D, 0b101, 1_000L);
        assertEquals(hurt, hurt.rested(1_100L, 100L));
        Titan later = hurt.rested(1_000L + TitanRules.REGROW_TICKS, 1_200L);
        assertTrue(later.health() > 0.5D);
        assertEquals(0, later.broken());
    }

    @Test
    void badNumbersAreMadeSafe() {
        Titan odd = new Titan(TitanSpecies.STILTSTRIDER, 0.0D, 0.0D, Float.NaN, Double.NaN, -1, 0L);
        assertEquals(1.0D, odd.health());
        assertEquals(0.0F, odd.heading());
        assertEquals(TitanSpecies.STILTSTRIDER.allBroken(), odd.broken());
        assertTrue(new Titan(TitanSpecies.STILTSTRIDER, 0.0D, 0.0D, 0.0F, 0.0D, 0, 0L).health() > 0.0D);
    }

    @Test
    void theBookSurvivesARestart() {
        TitanState state = new TitanState();
        Titan hurt = titan(TitanSpecies.SKYRAFTER).condition(0.4D, 0b11, 777L);
        state.ledger().arrive(HOME, hurt);
        state.ledger().embody(HOME, new UUID(1L, 1L));
        state.ledger().setReturn(MARS, 42_000L);
        JsonElement saved = TitanState.codec().encodeStart(JsonOps.INSTANCE, state).result().orElseThrow();
        TitanState loaded = TitanState.codec().parse(JsonOps.INSTANCE, saved).result().orElseThrow();
        assertEquals(hurt, loaded.ledger().titan(HOME).orElseThrow());
        assertEquals(42_000L, loaded.ledger().returnAt(MARS).orElseThrow());
        assertTrue(loaded.ledger().body(HOME).isEmpty(), "a body is never saved");
        assertFalse(loaded.ledger().takeChanged(), "loading is not a change");
        String text = saved.toString().toLowerCase(java.util.Locale.ROOT);
        for (String word : new String[] {"player", "uuid", "owner", "name", "hunter"}) {
            assertFalse(text.contains(word), "world data only, found " + word);
        }
    }
}
