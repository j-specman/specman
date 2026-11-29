package classman.classdiagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.SceneText;
import classman.common.render.ScenePolygon;
import classman.common.render.TextAnchor;
import classman.common.render.TextMeasurer;
import classman.common.render.ChangePalette;
import classman.common.render.TextHighlighter;
import classman.common.render.DiagramStyle;
import classman.common.render.TextFont;
import classman.common.render.TextWrapper;
import classman.common.model.v001.ChangeModel_V001;
import classman.classdiagram.model.v001.NoteModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static classman.common.render.DiagramStyle.FRAME_REACH;
import static classman.common.render.DiagramStyle.FRAME_STROKE_WIDTH;
import static classman.classdiagram.render.ClassDiagramStyle.MIN_BOX_WIDTH;
import static classman.classdiagram.render.ClassDiagramStyle.NOTE_FILL;
import static classman.classdiagram.render.ClassDiagramStyle.NOTE_FOLD;
import static classman.classdiagram.render.ClassDiagramStyle.NOTE_MAX_AUTO_WIDTH;
import static classman.classdiagram.render.ClassDiagramStyle.NOTE_RIGHT_PADDING;
import static classman.common.render.DiagramStyle.PADDING_X;
import static classman.common.render.DiagramStyle.PADDING_Y;
import static classman.common.render.DiagramStyle.STROKE;
import static classman.common.render.DiagramStyle.STROKE_WIDTH;
import static classman.common.render.DiagramStyle.VEILED_STROKE;
import static classman.common.render.DiagramStyle.VEILED_MARKED_TEXT;

/**
 * Lays out one note: a box with a folded corner and left aligned, wrapped text. An added or removed note gets a frame
 * around its outline, a removed one is veiled and its text struck through. A changed text gets a colored background.
 */
public class NoteBoxLayouter {
    private final TextMeasurer measurer;
    private static final double HORIZONTAL_PADDING = PADDING_X + NOTE_RIGHT_PADDING;

    private final TextWrapper wrapper;
    private final ChangePalette palette;
    private final TextHighlighter highlighter;
    private final TextFont font;

    /** @param measurer measures texts in the font */
    public NoteBoxLayouter(TextMeasurer measurer, ChangePalette palette, TextFont font) {
        this.measurer = measurer;
        this.font = font;
        this.wrapper = new TextWrapper(measurer);
        this.palette = palette;
        this.highlighter = new TextHighlighter(measurer, palette);
    }

    public ClassBoxLayout layout(NoteModel_V001 model) {
        ChangeModel_V001 change = model.change;
        boolean isRemoved = model.isRemoved();
        StyleColors colors = new StyleColors(model.style, NOTE_FILL, STROKE, VEILED_STROKE);
        String lineColor = colors.line(isRemoved);
        String textColor = colors.markedText(isRemoved, VEILED_MARKED_TEXT);
        double contentWidth = contentWidth(model);
        double width = contentWidth + HORIZONTAL_PADDING;
        List<String> lines = wrapper.wrap(model.text, contentWidth, contentWidth, false);
        double height = 2 * PADDING_Y + lines.size() * measurer.lineHeight();

        double[] outlineXs = {0, width - NOTE_FOLD, width, width, 0};
        double[] outlineYs = {0, 0, NOTE_FOLD, height, height};
        List<AbstractSceneElement> elements = new ArrayList<>();
        if (change != null) {
            elements.add(frameOf(width, height, palette.strong(change.changeSet)));
        }
        elements.add(new ScenePolygon(outlineXs, outlineYs, colors.fill(isRemoved), lineColor));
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
            elements.addAll(highlighter.changeHighlights(model.textChange, model.text, placed));
        }
        if (isRemoved) {
            elements.addAll(highlighter.wholeHighlights(change.changeSet, placed));
        }
        elements.addAll(placed);
        if (isRemoved) {
            elements.addAll(highlighter.strikes(placed));
        }
        Map<TextKind, Rectangle2D.Double> textAreas = Map.of(TextKind.NOTE_TEXT,
            new Rectangle2D.Double(PADDING_X, PADDING_Y, contentWidth, height - 2 * PADDING_Y));
        return new ClassBoxLayout(width, height, elements, Map.of(), change == null ? 0 : FRAME_REACH, textAreas);
    }

    /** The frame of an added or removed note, in the strong color of its change set. */
    public static ScenePolygon frameOf(double width, double height, String strongColor) {
        return new ScenePolygon(new double[] {0, width - NOTE_FOLD, width, width, 0},
            new double[] {0, 0, NOTE_FOLD, height, height}, null, strongColor, FRAME_STROKE_WIDTH).keepingVisible();
    }

    private double contentWidth(NoteModel_V001 model) {
        double longestWord = wrapper.longestWord(model.text, false);
        if (model.width != null) {
            return Math.max(model.width - HORIZONTAL_PADDING, longestWord);
        }
        double natural = Math.min(wrapper.widestLine(model.text, false), NOTE_MAX_AUTO_WIDTH - HORIZONTAL_PADDING);
        return Math.max(Math.max(natural, longestWord), MIN_BOX_WIDTH - HORIZONTAL_PADDING);
    }
}
