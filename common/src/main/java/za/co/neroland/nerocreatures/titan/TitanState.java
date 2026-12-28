package za.co.neroland.nerocreatures.titan;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;

/**
 * The saved book of the titans ({@code nerocreatures:titans}): per dimension the titan that roams it
 * (species, place, heading, health, broken parts, last fight) or when the next one comes. The rules are
 * {@link TitanLedger}'s.
 *
 * <p><b>World data only.</b> No player id, name or place is ever in here, so there is nothing to erase or
 * export for a player (POPIA/GDPR). Who hunts is {@code boss/BossContributionState}'s business.
 */
public final class TitanState extends SavedData {

    public static final String NAME = NeroCreaturesCommon.MOD_ID + ":titans";
    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "titans");

    private record TitanRow(String world, String species, double x, double z, float heading, double health, int broken,
            long lastFight) {

        static final Codec<TitanRow> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("dimension").forGetter(TitanRow::world),
                Codec.STRING.fieldOf("species").forGetter(TitanRow::species),
                Codec.DOUBLE.fieldOf("x").forGetter(TitanRow::x),
                Codec.DOUBLE.fieldOf("z").forGetter(TitanRow::z),
                Codec.FLOAT.optionalFieldOf("heading", 0.0F).forGetter(TitanRow::heading),
                Codec.DOUBLE.optionalFieldOf("health", 1.0D).forGetter(TitanRow::health),
                Codec.INT.optionalFieldOf("broken", 0).forGetter(TitanRow::broken),
                Codec.LONG.optionalFieldOf("last_fight", 0L).forGetter(TitanRow::lastFight)
        ).apply(i, TitanRow::new));
    }

    private record ReturnRow(String world, long at) {

        static final Codec<ReturnRow> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("dimension").forGetter(ReturnRow::world),
                Codec.LONG.fieldOf("at").forGetter(ReturnRow::at)
        ).apply(i, ReturnRow::new));
    }

    public static final SavedDataType<TitanState> TYPE = SavedDataCompat.type(ID, TitanState::new, codec());

    private final TitanLedger ledger;

    public TitanState() {
        this(new TitanLedger());
    }

    private TitanState(TitanLedger ledger) {
        this.ledger = ledger;
    }

    /** The one store, kept with the overworld. */
    public static TitanState get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), TYPE, TitanState::new, NAME);
    }

    public TitanLedger ledger() {
        return this.ledger;
    }

    /** Marks the file for saving when the book changed. */
    public void settle() {
        if (this.ledger.takeChanged()) {
            this.setDirty();
        }
    }

    /** Package-visible for the round-trip test. */
    static Codec<TitanState> codec() {
        return RecordCodecBuilder.create(i -> i.group(
                TitanRow.CODEC.listOf().optionalFieldOf("titans", List.of()).forGetter(TitanState::titanRows),
                ReturnRow.CODEC.listOf().optionalFieldOf("returns", List.of()).forGetter(TitanState::returnRows)
        ).apply(i, TitanState::fromRows));
    }

    private List<TitanRow> titanRows() {
        List<TitanRow> rows = new ArrayList<>();
        this.ledger.titans().forEach((world, t) -> rows.add(new TitanRow(world, t.species().id(), t.x(), t.z(), t.heading(),
                t.health(), t.broken(), t.lastFight())));
        return rows;
    }

    private List<ReturnRow> returnRows() {
        List<ReturnRow> rows = new ArrayList<>();
        this.ledger.returns().forEach((world, at) -> rows.add(new ReturnRow(world, at)));
        return rows;
    }

    private static TitanState fromRows(List<TitanRow> titans, List<ReturnRow> returns) {
        TitanLedger ledger = new TitanLedger();
        for (TitanRow row : titans) {
            Optional<TitanSpecies> species = TitanSpecies.byId(row.species());
            // A row this version cannot read is left out; that world simply gets a new titan.
            if (species.isPresent() && Double.isFinite(row.x()) && Double.isFinite(row.z())) {
                ledger.load(row.world(), new TitanLedger.Titan(species.get(), row.x(), row.z(), row.heading(), row.health(),
                        row.broken(), row.lastFight()));
            }
        }
        for (ReturnRow row : returns) {
            ledger.loadReturn(row.world(), row.at());
        }
        return new TitanState(ledger);
    }
}
