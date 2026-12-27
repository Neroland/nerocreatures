package za.co.neroland.nerocreatures.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

import za.co.neroland.nerocreatures.client.bestiary.BestiaryGfx;
import za.co.neroland.nerocreatures.conservatory.ComfortRules;
import za.co.neroland.nerocreatures.conservatory.ConservatoryState;
import za.co.neroland.nerocreatures.conservatory.GapWords;
import za.co.neroland.nerocreatures.network.ConservatoryPayload;

/**
 * What a Conservatory Heart says about its room: whether it works, the comfort and its six parts, each with
 * what would raise it, and what the comfort does. When the room is open it says where the gap is. Shows one
 * {@link ConservatoryPayload}; asks the server for nothing.
 */
public class ConservatoryScreen extends Screen {

    private static final int DIM = 0xA0050810;
    private static final int PANEL = 0xFF0D1322;
    private static final int PANEL_HI = 0xFF141D31;
    private static final int PANEL_EDGE = 0xFF26344F;
    private static final int TROUGH = 0xFF090E19;
    private static final int TITLE = 0xFFE6F2FF;
    private static final int BODY = 0xFFC9D6EA;
    private static final int SUBTLE = 0xFF93A4BF;
    private static final int AMBER = 0xFFFFB74D;
    private static final int GREEN = 0xFF5BD69A;
    private static final int DANGER = 0xFFFF5A5A;

    private static final int WIDTH = 264;
    private static final int PAD = 10;
    private static final int LINE = 10;
    private static final int ROW = 21;
    private static final String KEY = "screen.nerocreatures.conservatory.";

    private final ConservatoryPayload data;
    private final ConservatoryState state;

    public ConservatoryScreen(ConservatoryPayload data) {
        super(Component.translatable(KEY + "title"));
        this.data = data;
        this.state = ConservatoryState.of(data.state());
    }

    /** Opens the screen for a fresh reading. */
    public static void show(ConservatoryPayload data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        //? if >=1.21.9 {
        mc.setScreenAndShow(new ConservatoryScreen(data));
        //?} else {
        /*mc.setScreen(new ConservatoryScreen(data));
        *///?}
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    //? if >=26.4 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
    //?} else if >=26.1 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
    *///?} else {
    /*@Override
    public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
    *///?}
        g.fill(0, 0, this.width, this.height, DIM);
        if (this.state == ConservatoryState.WORKING) {
            this.drawWorking(g);
        } else {
            this.drawProblem(g);
        }
    }

    //? if >=26.4 {
    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        // The screen paints its own dim and panel.
    }
    //?} else if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        // The screen paints its own dim and panel.
    }
    *///?} else {
    /*@Override
    public void renderBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        // The screen paints its own dim and panel.
    }
    *///?}

    // --- a room that does not count -------------------------------------------------------------

    private void drawProblem(GuiGraphicsExtractor g) {
        List<FormattedCharSequence> help = this.font.split(Component.translatable(KEY + "help." + this.state.key()),
                this.panelWidth() - 2 * PAD);
        List<GapWords.Step> steps = this.state == ConservatoryState.OPEN
                ? GapWords.steps(this.data.gapX(), this.data.gapY(), this.data.gapZ()) : List.of();
        List<FormattedCharSequence> gap = steps.isEmpty() ? List.of()
                : this.font.split(Component.translatable(KEY + "gap", words(steps)), this.panelWidth() - 2 * PAD);
        int height = 2 * PAD + 26 + (help.size() + gap.size()) * LINE + (gap.isEmpty() ? 0 : 6);
        int x = this.left();
        int y = Math.max(4, (this.height - height) / 2);
        this.panel(g, x, y, height, DANGER);
        int line = y + PAD + 26;
        for (FormattedCharSequence text : help) {
            g.text(this.font, text, x + PAD, line, BODY, false);
            line += LINE;
        }
        line += 6;
        for (FormattedCharSequence text : gap) {
            g.text(this.font, text, x + PAD, line, AMBER, false);
            line += LINE;
        }
    }

    private static Component words(List<GapWords.Step> steps) {
        MutableComponent text = Component.empty();
        for (int i = 0; i < steps.size(); i++) {
            if (i > 0) {
                text.append(Component.literal(", "));
            }
            text.append(Component.translatable(steps.get(i).key(), steps.get(i).blocks()));
        }
        return text;
    }

    // --- a working room --------------------------------------------------------------------------

    private void drawWorking(GuiGraphicsExtractor g) {
        ComfortRules.Part[] parts = ComfortRules.Part.values();
        // The hints go first when the window is too low for them.
        int full = 2 * PAD + 48 + parts.length * ROW + 5 * LINE + 6;
        boolean hints = full <= this.height - 8;
        int row = hints ? ROW : LINE + 1;
        int height = 2 * PAD + 48 + parts.length * row + 5 * LINE + 6;
        int x = this.left();
        int y = Math.max(4, (this.height - height) / 2);
        int right = x + this.panelWidth() - PAD;
        this.panel(g, x, y, height, GREEN);

        int comfort = this.data.comfort();
        int line = y + PAD + 26;
        g.text(this.font, Component.translatable(KEY + "comfort"), x + PAD, line, TITLE, false);
        this.right(g, Component.translatable(KEY + "of", comfort, 100), right, line, colour(comfort, 100));
        this.bar(g, x + PAD, line + 10, right - x - PAD, 5, comfort, 100);
        // The two marks: rare species breed, rare eggs appear.
        this.mark(g, x + PAD, line + 9, right - x - PAD, ComfortRules.RARE_BREEDING_COMFORT);
        this.mark(g, x + PAD, line + 9, right - x - PAD, ComfortRules.RARE_PAIR_COMFORT);
        line += 22;

        int[] points = this.data.parts();
        for (ComfortRules.Part part : parts) {
            int have = points[part.ordinal()];
            g.text(this.font, Component.translatable(KEY + "part." + part.key()), x + PAD, line, BODY, false);
            this.right(g, Component.translatable(KEY + "of", have, part.max()), right, line, colour(have, part.max()));
            this.bar(g, x + this.panelWidth() / 2, line + 2, 60, 4, have, part.max());
            if (hints) {
                g.text(this.font, this.clip(Component.translatable(have >= part.max() ? KEY + "full"
                        : KEY + "hint." + part.key()), right - x - PAD), x + PAD, line + LINE, SUBTLE, false);
            }
            line += row;
        }
        line += 2;
        g.fill(x + PAD, line, right, line + 1, PANEL_EDGE);
        line += 4;
        this.line(g, x, line, Component.translatable(KEY + "residents", this.data.residents(),
                ComfortRules.MAX_RESIDENTS, this.data.floor()), BODY);
        this.line(g, x, line + LINE, Component.translatable(KEY + "growth", this.data.growthPercent()), BODY);
        this.line(g, x, line + 2 * LINE, Component.translatable(KEY + (this.data.powered() ? "powered" : "unpowered")),
                this.data.powered() ? GREEN : SUBTLE);
        this.goal(g, x, line + 3 * LINE, "rare_breeding", ComfortRules.RARE_BREEDING_COMFORT);
        this.goal(g, x, line + 4 * LINE, "rare_eggs", ComfortRules.RARE_PAIR_COMFORT);
    }

    private void goal(GuiGraphicsExtractor g, int x, int y, String key, int needed) {
        boolean met = this.data.comfort() >= needed;
        this.line(g, x, y, Component.translatable(KEY + key + (met ? ".met" : ".unmet"), needed), met ? GREEN : SUBTLE);
    }

    // --- pieces ------------------------------------------------------------------------------------

    private int panelWidth() {
        return Math.min(WIDTH, this.width - 8);
    }

    private int left() {
        return (this.width - this.panelWidth()) / 2;
    }

    private void panel(GuiGraphicsExtractor g, int x, int y, int height, int accent) {
        int width = this.panelWidth();
        g.fill(x, y, x + width, y + height, PANEL);
        g.fill(x, y, x + width, y + PAD + 20, PANEL_HI);
        g.fill(x, y, x + width, y + 2, accent);
        BestiaryGfx.outline(g, x, y, width, height, PANEL_EDGE);
        g.text(this.font, this.title, x + PAD, y + 7, TITLE, false);
        g.text(this.font, this.clip(Component.translatable(KEY + "state." + this.state.key()), width - 2 * PAD),
                x + PAD, y + 18, accent, false);
    }

    private void line(GuiGraphicsExtractor g, int x, int y, Component text, int colour) {
        g.text(this.font, this.clip(text, this.panelWidth() - 2 * PAD), x + PAD, y, colour, false);
    }

    /** The first line of a text that may be too long for the panel in another language. */
    private FormattedCharSequence clip(Component text, int width) {
        Font used = this.font;
        List<FormattedCharSequence> lines = used.split(text, width);
        return lines.isEmpty() ? FormattedCharSequence.EMPTY : lines.get(0);
    }

    private void right(GuiGraphicsExtractor g, Component text, int right, int y, int colour) {
        g.text(this.font, text, right - this.font.width(text), y, colour, false);
    }

    private void bar(GuiGraphicsExtractor g, int x, int y, int width, int height, int value, int max) {
        g.fill(x, y, x + width, y + height, TROUGH);
        int filled = max <= 0 ? 0 : width * Math.min(value, max) / max;
        if (filled > 0) {
            g.fill(x, y, x + filled, y + height, colour(value, max));
        }
    }

    private void mark(GuiGraphicsExtractor g, int x, int y, int width, int percent) {
        int at = x + width * percent / 100;
        g.fill(at, y, at + 1, y + 7, TITLE);
    }

    private static int colour(int value, int max) {
        return value * 10 >= max * 7 ? GREEN : value * 10 >= max * 4 ? AMBER : DANGER;
    }
}
