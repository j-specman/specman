package classman.diagram.common.render;

import classman.model.v001.shared.ChangeModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.FRAME_REACH;
import static classman.diagram.common.render.DiagramStyle.FRAME_STROKE_WIDTH;
import static classman.diagram.common.render.DiagramStyle.MIN_BOX_WIDTH;
import static classman.diagram.common.render.DiagramStyle.NOTE_FILL;
import static classman.diagram.common.render.DiagramStyle.NOTE_FOLD;
import static classman.diagram.common.render.DiagramStyle.NOTE_MAX_AUTO_WIDTH;
import static classman.diagram.common.render.DiagramStyle.NOTE_RIGHT_PADDING;
import static classman.diagram.common.render.DiagramStyle.PADDING_X;
import static classman.diagram.common.render.DiagramStyle.PADDING_Y;
import static classman.diagram.common.render.DiagramStyle.STROKE;
import static classman.diagram.common.render.DiagramStyle.STROKE_WIDTH;
import static classman.diagram.common.render.DiagramStyle.VEILED_MARKED_TEXT;
import static classman.diagram.common.render.DiagramStyle.VEILED_STROKE;

/**
 * Lays out one note: a box with a folded corner and left aligned, wrapped text. An added or removed note gets a frame
 * around its outline, a removed one is veiled and its text struck through. A changed text gets a colored background.
 */
public class NoteLayouter {
    private static final double HORIZONTAL_PADDING = PADDING_X + NOTE_RIGHT_PADDING;

    private final TextMeasurer measurer;
    private final TextWrapper wrapper;
    private final ChangePalette palette;
    private final TextHighlighter highlighter;
    private final TextFont font;

    /** @param measurer measures texts in the font */
    public NoteLayouter(TextMeasurer measurer, ChangePalette palette, TextFont font) {
        this.measurer = measurer;
        this.font = font;
        this.wrapper = new TextWrapper(measurer);
        this.palette = palette;
        this.highlighter = new TextHighlighter(measurer, palette);
    }

    /** @return the colors a note has when it has none of its own */
    public static StyleColors standardColors(String ownFill, String ownLine, String ownText) {
        return new StyleColors(ownFill, ownLine, ownText, NOTE_FILL, STROKE, VEILED_STROKE);
    }

    public NoteBoxLayout layout(NoteContent note) {
        ChangeModel_V001 change = note.change;
        boolean isRemoved = note.isRemoved;
        String lineColor = note.colors.line(isRemoved);
        String textColor = note.colors.markedText(isRemoved, VEILED_MARKED_TEXT);
        double contentWidth = contentWidth(note);
        double width = contentWidth + HORIZONTAL_PADDING;
        List<String> lines = wrapper.wrap(note.text, contentWidth, contentWidth, false);
        double height = 2 * PADDING_Y + lines.size() * measurer.lineHeight();

        double[] outlineXs = {0, width - NOTE_FOLD, width, width, 0};
        double[] outlineYs = {0, 0, NOTE_FOLD, height, height};
        List<AbstractSceneElement> elements = new ArrayList<>();
        if (change != null) {
            elements.add(frameOf(width, height, palette.strong(change.changeSet)));
        }
        elements.add(new ScenePolygon(outlineXs, outlineYs, note.colors.fill(isRemoved), lineColor));
        elements.add(new ScenePolygon(
            new double[]{width - NOTE_FOLD, width - NOTE_FOLD, width},
            new double[]{0, NOTE_FOLD, NOTE_FOLD}, null, lineColor, STROKE_WIDTH));
        List<SceneText> placed = new ArrayList<>();
        double lineY = PADDING_Y;
        for (String line : lines) {
            placed.add(new SceneText(PADDING_X, lineY + measurer.ascent(), line, false, TextAnchor.START,
                measurer.width(line, false), textColor, font));
            lineY += measurer.lineHeight();
        }
        if (change == null) {
            elements.addAll(highlighter.changeHighlights(note.textChange, note.text, placed));
        }
        if (isRemoved) {
            elements.addAll(highlighter.wholeHighlights(change.changeSet, placed));
        }
        elements.addAll(placed);
        if (isRemoved) {
            elements.addAll(highlighter.strikes(placed));
        }
        Rectangle2D.Double textArea = new Rectangle2D.Double(PADDING_X, PADDING_Y, contentWidth, height - 2 * PADDING_Y);
        return new NoteBoxLayout(width, height, elements, change == null ? 0 : FRAME_REACH, textArea);
    }

    /** The frame of an added or removed note, in the strong color of its change set. */
    public static ScenePolygon frameOf(double width, double height, String strongColor) {
        return new ScenePolygon(new double[] {0, width - NOTE_FOLD, width, width, 0},
            new double[] {0, 0, NOTE_FOLD, height, height}, null, strongColor, FRAME_STROKE_WIDTH).keepingVisible();
    }

    private double contentWidth(NoteContent note) {
        double longestWord = wrapper.longestWord(note.text, false);
        if (note.width != null) {
            return Math.max(note.width - HORIZONTAL_PADDING, longestWord);
        }
        double natural = Math.min(wrapper.widestLine(note.text, false), NOTE_MAX_AUTO_WIDTH - HORIZONTAL_PADDING);
        return Math.max(Math.max(natural, longestWord), MIN_BOX_WIDTH - HORIZONTAL_PADDING);
    }
}
