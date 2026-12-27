package za.co.neroland.nerocreatures.titan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.titan.HuntRules.Answer;

/** What the horn answers, when a hunt is given up and what it pays. */
class HuntRulesTest {

    @Test
    void theHornCallsOnlyATitanCloseBy() {
        assertEquals(Answer.CALL, HuntRules.answer(true, true, false, 64.0D));
        assertEquals(Answer.ALREADY_CALLED, HuntRules.answer(true, true, true, 10.0D));
        assertEquals(Answer.FAR, HuntRules.answer(true, true, false, 65.0D));
        assertEquals(Answer.FAR, HuntRules.answer(true, false, false, 10.0D), "not in the world yet");
        assertEquals(Answer.NOTHING, HuntRules.answer(true, true, false, 1_001.0D));
        assertEquals(Answer.NOTHING, HuntRules.answer(false, false, false, 0.0D));
    }

    @Test
    void aHuntEndsWhenEverybodyLeaves() {
        int empty = 0;
        for (int i = 0; i < HuntRules.GIVE_UP_SECONDS - 1; i++) {
            empty = HuntRules.emptySeconds(empty, false);
        }
        assertFalse(HuntRules.givenUp(empty));
        assertEquals(0, HuntRules.emptySeconds(empty, true), "somebody came back");
        assertTrue(HuntRules.givenUp(HuntRules.emptySeconds(empty, false)));
    }

    @Test
    void everybodyGetsTheBaseAndTheRestGoesByShare() {
        assertEquals(12, HuntRules.part(2, 10, 1.0F, 0.05F));
        assertEquals(7, HuntRules.part(2, 10, 0.5F, 0.05F));
        assertEquals(2, HuntRules.part(2, 10, 0.04F, 0.05F));
    }

    @Test
    void oneHuntIsEnoughForAPieceOfGear() {
        // Titan Harness: 6 plates and 2 sinew.
        assertTrue(HuntRules.BASE_PLATE + HuntRules.POOL_PLATE >= 6);
        assertTrue(HuntRules.BASE_SINEW + HuntRules.POOL_SINEW >= 2);
        // Sky Sail Glider: 3 sails.
        assertTrue(HuntRules.BASE_SAIL + HuntRules.POOL_SAIL >= 3);
    }
}
