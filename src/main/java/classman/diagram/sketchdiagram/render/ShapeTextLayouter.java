package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.TextAnchor;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.render.TextHighlighter;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.common.render.TextWrapper;
import classman.diagram.sketchdiagram.model.v001.TextAlignModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Wraps the text of a shape and puts its lines into an area, in one font. */
public class ShapeTextLayouter {
    private final TextMeasurer measurer;
    private final TextFont font;
    private final TextWrapper wrapper;
    private final TextHighlighter highlighter;

    public ShapeTextLayouter(TextMeasurer measurer, TextFont font, ChangePalette palette) {
        this.measurer = measurer;
        this.font = font;
        this.wrapper = new TextWrapper(measurer);
        this.highlighter = new TextHighlighter(measurer, palette);
    }

    /** @return the lines of the text, none for no text; a word which is wider than the width has a line for itself */
    public List<String> wrap(String text, double width, boolean bold) {
        return text == null ? List.of() : wrapper.wrap(text, width, width, bold);
    }

    /** @return the width of the widest line of the text, with its fixed line breaks only; 0 for no text */
    public double widestLine(String text, boolean bold) {
        double widest = 0;
        if (text != null) {
            for (String line : text.split("\n", -1)) {
                widest = Math.max(widest, measurer.width(line, bold));
            }
        }
        return widest;
    }

    /** @return the height which the lines need, at least that of one line: a shape without text is as high as one with
     * a short text */
    public double blockHeight(int lineCount) {
        return Math.max(1, lineCount) * measurer.lineHeight();
    }

    /** @return the rectangle which the lines occupy in the area as the alignment says: as wide as the area, as high as
     * the lines need, as for {@link #blockHeight}; where the text of a shape stands, or would stand if it had some */
    public Rectangle2D.Double block(int lineCount, Rectangle2D.Double area, TextAlignModel_V001 align) {
        double height = blockHeight(lineCount);
        double free = Math.max(0, area.height - height);
        double top = area.y + switch (align.vertical) {
            case TOP -> 0;
            case MIDDLE -> free / 2;
            case BOTTOM -> free;
        };
        return new Rectangle2D.Double(area.x, top, area.width, height);
    }

    /** @return the lines as texts which stand in the area as the alignment says */
    public List<SceneText> place(List<String> lines, Rectangle2D.Double area, TextAlignModel_V001 align, boolean bold,
                                 String color) {
        double lineTop = block(lines.size(), area, align).y;
        List<SceneText> placed = new ArrayList<>();
        for (String line : lines) {
            placed.add(new SceneText(anchorX(area, align), lineTop + measurer.ascent(), line, bold, anchorOf(align),
                measurer.width(line, bold), color, font));
            lineTop += measurer.lineHeight();
        }
        return placed;
    }

    private double anchorX(Rectangle2D.Double area, TextAlignModel_V001 align) {
        return switch (align.horizontal) {
            case LEFT -> area.x;
            case CENTER -> area.getCenterX();
            case RIGHT -> area.getMaxX();
        };
    }

    private TextAnchor anchorOf(TextAlignModel_V001 align) {
        return switch (align.horizontal) {
            case LEFT -> TextAnchor.START;
            case CENTER -> TextAnchor.MIDDLE;
            case RIGHT -> TextAnchor.END;
        };
    }

    public TextHighlighter highlighter() {
        return highlighter;
    }
}
