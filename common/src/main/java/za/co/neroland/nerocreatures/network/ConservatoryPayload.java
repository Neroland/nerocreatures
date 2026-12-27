package za.co.neroland.nerocreatures.network;

import java.util.Arrays;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.conservatory.ComfortRules;

/**
 * What the Conservatory Heart's screen shows, sent once to the player who used the heart: numbers about
 * the room and nothing else. The gap is given as steps from the heart, never as a place in the world, and
 * no player and no creature is named.
 */
public record ConservatoryPayload(int state, int comfort, int[] parts, int residents, int floor, int roofPercent,
        int growthPercent, boolean powered, int gapX, int gapY, int gapZ) implements CustomPacketPayload {

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<ConservatoryPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "conservatory"));
    //?} else {
    /*public static final CustomPacketPayload.Type<ConservatoryPayload> TYPE = new CustomPacketPayload.Type<>(
            Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "conservatory"), ConservatoryPayload.class);
    *///?}

    public static final StreamCodec<ByteBuf, ConservatoryPayload> STREAM_CODEC = StreamCodec.of(
            ConservatoryPayload::write, ConservatoryPayload::read);

    private static final int PARTS = ComfortRules.Part.values().length;

    public ConservatoryPayload {
        parts = Arrays.copyOf(parts, PARTS);
    }

    @Override
    public int[] parts() {
        return this.parts.clone();
    }

    private static void write(ByteBuf buf, ConservatoryPayload payload) {
        buf.writeByte(payload.state());
        buf.writeByte(payload.comfort());
        for (int part : payload.parts) {
            buf.writeByte(part);
        }
        buf.writeByte(payload.residents());
        BestiaryWire.writeVarInt(buf, payload.floor());
        buf.writeByte(payload.roofPercent());
        BestiaryWire.writeVarInt(buf, payload.growthPercent());
        buf.writeBoolean(payload.powered());
        buf.writeShort(payload.gapX());
        buf.writeShort(payload.gapY());
        buf.writeShort(payload.gapZ());
    }

    private static ConservatoryPayload read(ByteBuf buf) {
        int state = buf.readByte();
        int comfort = buf.readByte();
        int[] parts = new int[PARTS];
        for (int i = 0; i < PARTS; i++) {
            parts[i] = buf.readByte();
        }
        return new ConservatoryPayload(state, comfort, parts, buf.readByte(), BestiaryWire.readVarInt(buf),
                buf.readByte(), BestiaryWire.readVarInt(buf), buf.readBoolean(), buf.readShort(), buf.readShort(),
                buf.readShort());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
