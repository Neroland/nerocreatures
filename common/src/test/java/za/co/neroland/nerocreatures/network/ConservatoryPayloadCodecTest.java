package za.co.neroland.nerocreatures.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ConservatoryPayloadCodecTest {

    @Test
    void roundTrips() {
        int[] parts = {25, 15, 20, 10, 15, 15};
        ConservatoryPayload in = new ConservatoryPayload(1, 100, parts, 24, 4096, 100, 150, true, -40, 48, 12);
        ConservatoryPayload out = PayloadCodecs.roundTrip(ConservatoryPayload.STREAM_CODEC, in);
        assertArrayEquals(parts, out.parts());
        assertEquals(in.state(), out.state());
        assertEquals(in.comfort(), out.comfort());
        assertEquals(in.residents(), out.residents());
        assertEquals(in.floor(), out.floor());
        assertEquals(in.roofPercent(), out.roofPercent());
        assertEquals(in.growthPercent(), out.growthPercent());
        assertEquals(in.powered(), out.powered());
        assertEquals(in.gapX(), out.gapX());
        assertEquals(in.gapY(), out.gapY());
        assertEquals(in.gapZ(), out.gapZ());
    }
}
