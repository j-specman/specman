package classman.sketchdiagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.ChangeFrame;
import classman.common.render.ChangeColors;
import classman.common.render.ChangePalette;
import classman.common.render.FontLayouters;
import classman.common.render.SceneEllipse;
import classman.common.render.SceneRectangle;
import classman.common.render.SceneText;
import classman.common.render.StyleColors;
import classman.common.render.TextFont;
import classman.common.render.TextHighlighter;
import classman.common.render.TextMeasurer;
import classman.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.model.v001.BoxModel_V001;
import classman.sketchdiagram.model.v001.EllipseModel_V001;
import classman.sketchdiagram.model.v001.HorizontalAlign_V001;
import classman.sketchdiagram.model.v001.TextAlignModel_V001;
import classman.sketchdiagram.model.v001.VerticalAlign_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.common.render.DiagramStyle.FRAME_STROKE_WIDTH;
import static classman.common.render.DiagramStyle.PADDING_X;
import static classman.common.render.DiagramStyle.PADDING_Y;
import static classman.common.render.DiagramStyle.STROKE;
import static classman.common.render.DiagramStyle.VEILED_MARKED_TEXT;
import static classman.common.render.DiagramStyle.VEILED_STROKE;
import static classman.sketchdiagram.render.SketchDiagramStyle.ELLIPSE_TEXT_PADDING;
import static classman.sketchdiagram.render.SketchDiagramStyle.ELLIPSE_TEXT_SHARE;
import static classman.sketchdiagram.render.SketchDiagramStyle.SHAPE_FILL;
import static classman.sketchdiagram.render.SketchDiagramStyle.TEXT_FIELD_PADDING;

/**
 * Lays out boxes, ellipses and text fields. The width stays as it is, the height is the one of the shape if its text fits,
 * else the height grows downwards. An added or removed shape gets a frame in the color of its change set, a removed one is
 * veiled and its text struck through, a changed text gets a colored background.
 */
public class SketchShapeLayouter {
    private static final TextAlignModel_V001 CENTERED =
        new TextAlignModel_V001(HorizontalAlign_V001.CENTER, VerticalAlign_V001.MIDDLE);
    private static final TextAlignModel_V001 TOP_LEFT =
        new TextAlignModel_V001(HorizontalAlign_V001.LEFT, VerticalAlign_V001.TOP);

    private final FontLayouters<ShapeTextLayouter> textLayouters;
    private final ChangePalette palette;

    public SketchShapeLayouter(TextMeasurer measurer, ChangeColors changeColors) {
        this.palette = new ChangePalette(changeColors);
        this.textLayouters = new FontLayouters<>(measurer,
            (fontMeasurer, font) -> new ShapeTextLayouter(fontMeasurer, font, palette));
    }

    public ShapeLayout layout(AbstractShapeModel_V001 shape) {
        ShapeTextLayouter textLayouter = textLayouterOf(shape);
        List<String> lines = wrap(shape, textLayouter);
        double minimumHeight = shape.height == null ? 0 : shape.height;
        double height = Math.max(minimumHeight, neededHeight(shape, textLayouter, lines));
        Rectangle2D.Double frame = new Rectangle2D.Double(shape.x, shape.y, shape.width, height);
        Rectangle2D.Double textArea = textAreaOf(shape, frame);

        boolean isRemoved = shape.isRemoved();
        StyleColors colors = colorsOf(shape);
        List<AbstractSceneElement> elements = new ArrayList<>();
        if (shape.change != null) {
            elements.add(frameOf(shape, frame, palette.strong(shape.change.changeSet)));
        }
        elements.addAll(body(shape, frame, colors, isRemoved));
        List<SceneText> placed = textLayouter.place(lines, textArea, alignOf(shape), shape.bold,
            colors.markedText(isRemoved, VEILED_MARKED_TEXT));
        elements.addAll(textMarks(shape, textLayouter.highlighter(), placed));
        elements.addAll(placed);
        if (isRemoved) {
            elements.addAll(textLayouter.highlighter().strikes(placed));
        }
        Rectangle2D.Double textBlock = textLayouter.block(lines.size(), textArea, alignOf(shape));
        return new ShapeLayout(shape, frame, textArea, textBlock, elements);
    }

    /** @return the font of the text of the shape, without bold, which is a flag of its own */
    public static TextFont fontOf(AbstractShapeModel_V001 shape) {
        return TextFont.of(shape.style.font, shape.style.fontSize).withItalic(shape.italic);
    }

    /** @return how the text of the shape is aligned: as it says, else as its kind does by default */
    public static TextAlignModel_V001 alignOf(AbstractShapeModel_V001 shape) {
        return shape.align != null ? shape.align : defaultAlignOf(shape);
    }

    /** @return how the text of the shape is aligned if it doesn't say: boxes and ellipses center it, a text field starts
     * it at the top left */
    public static TextAlignModel_V001 defaultAlignOf(AbstractShapeModel_V001 shape) {
        return shape instanceof AbstractOutlinedShapeModel_V001 ? CENTERED : TOP_LEFT;
    }

    /** The backgrounds behind the text: the changed parts of a changed text, all of the text of a removed shape. */
    private List<AbstractSceneElement> textMarks(AbstractShapeModel_V001 shape, TextHighlighter highlighter,
                                                 List<SceneText> placed) {
        List<AbstractSceneElement> marks = new ArrayList<>();
        if (shape.change == null) {
            marks.addAll(highlighter.changeHighlights(shape.textChange, shape.text, placed));
        }
        if (shape.isRemoved()) {
            marks.addAll(highlighter.wholeHighlights(shape.change.changeSet, placed));
        }
        return marks;
    }

    // ---- what the text gets: a rectangle inside of the shape ----

    /** @return the height which the text of the shape needs at its width, at least one line: the least the shape can be
     * made, whatever its minimum height says */
    public double minimumHeight(AbstractShapeModel_V001 shape) {
        ShapeTextLayouter textLayouter = textLayouterOf(shape);
        return neededHeight(shape, textLayouter, wrap(shape, textLayouter));
    }

    /** @return the width at which the text of a shape fits on its lines as they are broken in the text, without more
     * wrapping; the width the shape has if the text is wider than that, so that its wrapping doesn't change */
    public double fittingWidth(AbstractShapeModel_V001 shape) {
        double widest = textLayouterOf(shape).widestLine(shape.text, shape.bold);
        return widest > textWidth(shape) ? shape.width : widest + 2 * paddingX(shape);
    }

    private ShapeTextLayouter textLayouterOf(AbstractShapeModel_V001 shape) {
        return textLayouters.of(fontOf(shape));
    }

    private List<String> wrap(AbstractShapeModel_V001 shape, ShapeTextLayouter textLayouter) {
        return textLayouter.wrap(shape.text, textWidth(shape), shape.bold);
    }

    private double neededHeight(AbstractShapeModel_V001 shape, ShapeTextLayouter textLayouter, List<String> lines) {
        return heightFor(shape, textLayouter.blockHeight(lines.size()));
    }

    private double textWidth(AbstractShapeModel_V001 shape) {
        if (shape instanceof EllipseModel_V001) {
            return shape.width * ELLIPSE_TEXT_SHARE - 2 * ELLIPSE_TEXT_PADDING;
        }
        return shape.width - 2 * paddingX(shape);
    }

    private double heightFor(AbstractShapeModel_V001 shape, double blockHeight) {
        if (shape instanceof EllipseModel_V001) {
            return (blockHeight + 2 * ELLIPSE_TEXT_PADDING) / ELLIPSE_TEXT_SHARE;
        }
        return blockHeight + 2 * paddingY(shape);
    }

    private Rectangle2D.Double textAreaOf(AbstractShapeModel_V001 shape, Rectangle2D.Double frame) {
        if (shape instanceof EllipseModel_V001) {
            double width = textWidth(shape);
            double height = frame.height * ELLIPSE_TEXT_SHARE - 2 * ELLIPSE_TEXT_PADDING;
            return new Rectangle2D.Double(frame.getCenterX() - width / 2, frame.getCenterY() - height / 2, width, height);
        }
        return new Rectangle2D.Double(frame.x + paddingX(shape), frame.y + paddingY(shape),
            frame.width - 2 * paddingX(shape), frame.height - 2 * paddingY(shape));
    }

    private double paddingX(AbstractShapeModel_V001 shape) {
        return shape instanceof BoxModel_V001 ? PADDING_X : TEXT_FIELD_PADDING;
    }

    private double paddingY(AbstractShapeModel_V001 shape) {
        return shape instanceof BoxModel_V001 ? PADDING_Y : TEXT_FIELD_PADDING;
    }

    // ---- what is drawn ----

    private StyleColors colorsOf(AbstractShapeModel_V001 shape) {
        boolean isOutlined = shape instanceof AbstractOutlinedShapeModel_V001;
        return new StyleColors(shape.style.fill, shape.style.lineColor, shape.style.textColor,
            isOutlined ? SHAPE_FILL : null, STROKE, VEILED_STROKE);
    }

    private List<AbstractSceneElement> body(AbstractShapeModel_V001 shape, Rectangle2D.Double frame, StyleColors colors,
                                            boolean isRemoved) {
        if (shape instanceof BoxModel_V001 box) {
            return List.of(boxOf(box, frame, colors, isRemoved));
        }
        if (shape instanceof EllipseModel_V001 ellipse) {
            return List.of(ellipseOf(ellipse, frame, colors, isRemoved));
        }
        String fill = colors.fill(isRemoved);
        return fill == null ? List.of() : List.of(new SceneRectangle(frame.x, frame.y, frame.width, frame.height, fill, null));
    }

    private SceneRectangle boxOf(BoxModel_V001 box, Rectangle2D.Double frame, StyleColors colors, boolean isRemoved) {
        return new SceneRectangle(frame.x, frame.y, frame.width, frame.height, colors.fill(isRemoved),
            colors.line(isRemoved), SketchOutlines.widthOf(box.outline))
            .withCornerRadius(box.radius).withPattern(SketchOutlines.patternOf(box.outline));
    }

    private SceneEllipse ellipseOf(EllipseModel_V001 ellipse, Rectangle2D.Double frame, StyleColors colors,
                                   boolean isRemoved) {
        return new SceneEllipse(frame.x, frame.y, frame.width, frame.height, colors.fill(isRemoved),
            colors.line(isRemoved), SketchOutlines.widthOf(ellipse.outline)).withPattern(SketchOutlines.patternOf(ellipse.outline));
    }

    /** The frame of an added or removed shape, in the strong color of its change set. */
    private AbstractSceneElement frameOf(AbstractShapeModel_V001 shape, Rectangle2D.Double frame, String strongColor) {
        if (shape instanceof BoxModel_V001 box) {
            return ChangeFrame.of(frame.width, frame.height, strongColor).withCornerRadius(box.radius)
                .translated(frame.x, frame.y);
        }
        if (shape instanceof EllipseModel_V001) {
            return new SceneEllipse(frame.x, frame.y, frame.width, frame.height, null, strongColor, FRAME_STROKE_WIDTH);
        }
        return ChangeFrame.around(frame.width, frame.height, strongColor).translated(frame.x, frame.y);
    }
}
