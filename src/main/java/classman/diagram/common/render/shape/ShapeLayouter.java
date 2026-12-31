package classman.diagram.common.render.shape;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ChangeFrame;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.FontLayouters;
import classman.diagram.common.render.LineMarks;
import classman.diagram.common.render.PathGeometry;
import classman.diagram.common.render.SceneEllipse;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.ProblemIcon;
import classman.diagram.common.render.SceneVectorImage;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.StyleColors;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.render.TextHighlighter;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.common.model.v001.shape.AbstractOutlinedShapeModel_V001;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.model.v001.shape.EllipseModel_V001;
import classman.diagram.common.model.v001.shape.IconModel_V001;
import classman.diagram.common.model.v001.shape.HorizontalAlign_V001;
import classman.diagram.common.model.v001.shape.TextAlignModel_V001;
import classman.diagram.common.model.v001.shape.VerticalAlign_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.FRAME_STROKE_WIDTH;
import static classman.diagram.common.render.DiagramStyle.PADDING_X;
import static classman.diagram.common.render.DiagramStyle.PADDING_Y;
import static classman.diagram.common.render.DiagramStyle.STROKE;
import static classman.diagram.common.render.DiagramStyle.VEILED_MARKED_TEXT;
import static classman.diagram.common.render.DiagramStyle.VEILED_STROKE;
import static classman.diagram.common.render.shape.ShapeStyle.ELLIPSE_TEXT_PADDING;
import static classman.diagram.common.render.shape.ShapeStyle.ELLIPSE_TEXT_SHARE;
import static classman.diagram.common.render.shape.ShapeStyle.REMOVED_ICON_OPACITY;
import static classman.diagram.common.render.shape.ShapeStyle.REMOVED_ICON_STRIKE_COLOR;
import static classman.diagram.common.render.shape.ShapeStyle.REMOVED_ICON_STRIKE_SHARE;
import static classman.diagram.common.render.shape.ShapeStyle.SHAPE_FILL;
import static classman.diagram.common.render.shape.ShapeStyle.TEXT_FIELD_PADDING;

/**
 * Lays out boxes, ellipses and text fields. The width stays as it is, the height is the one of the shape if its text fits,
 * else the height grows downwards. An added or removed shape gets a frame in the color of its change set, a removed one is
 * veiled and its text struck through, a changed text gets a colored background.
 */
public class ShapeLayouter {
    /** How small a shape without text can be made: a dot of a circle which stands for a connection point. */
    public static final double LEAST_EMPTY_SIZE = 4;

    private static final TextAlignModel_V001 CENTERED =
        new TextAlignModel_V001(HorizontalAlign_V001.CENTER, VerticalAlign_V001.MIDDLE);
    private static final TextAlignModel_V001 TOP_LEFT =
        new TextAlignModel_V001(HorizontalAlign_V001.LEFT, VerticalAlign_V001.TOP);

    private final FontLayouters<ShapeTextLayouter> textLayouters;
    private final ChangePalette palette;
    private final StereotypeResolver icons;

    public ShapeLayouter(TextMeasurer measurer, ChangeColors changeColors) {
        this(measurer, changeColors, StereotypeResolver.NONE);
    }

    /** @param icons gives the picture which an icon refers to by the name of a configuration of the host */
    public ShapeLayouter(TextMeasurer measurer, ChangeColors changeColors, StereotypeResolver icons) {
        this.icons = icons;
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
        List<AbstractSceneElement> below = new ArrayList<>();
        if (shape.change != null) {
            below.add(frameOf(shape, frame, palette.strong(shape.change.changeSet)));
        }
        List<AbstractSceneElement> elements = new ArrayList<>(body(shape, frame, colors, isRemoved));
        List<SceneText> placed = textLayouter.place(lines, textArea, alignOf(shape), shape.bold,
            colors.markedText(isRemoved, VEILED_MARKED_TEXT));
        elements.addAll(textMarks(shape, textLayouter.highlighter(), placed));
        elements.addAll(placed);
        if (isRemoved) {
            elements.addAll(textLayouter.highlighter().strikes(placed));
        }
        Rectangle2D.Double textBlock = textLayouter.block(lines.size(), textArea, alignOf(shape));
        if (isRemoved && shape instanceof AbstractOutlinedShapeModel_V001) {
            elements.addAll(LineMarks.cross(PathGeometry.quarterPoint(ShapePaths.of(shape, frame))));
        }
        return new ShapeLayout(shape, frame, textArea, textBlock, below, elements);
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
     * made, whatever its minimum height says; for a shape without text {@link #LEAST_EMPTY_SIZE} */
    public double minimumHeight(AbstractShapeModel_V001 shape) {
        if (hasNoText(shape)) {
            return LEAST_EMPTY_SIZE;
        }
        ShapeTextLayouter textLayouter = textLayouterOf(shape);
        return neededHeight(shape, textLayouter, wrap(shape, textLayouter));
    }

    /** @return true if the shape is a box or an ellipse without text, so that its size says how large it is; a text field
     * is made for its text and always has the size of it */
    public static boolean hasNoText(AbstractShapeModel_V001 shape) {
        boolean isOutlinedOrIcon = shape instanceof AbstractOutlinedShapeModel_V001 || shape instanceof IconModel_V001;
        return isOutlinedOrIcon && (shape.text == null || shape.text.isEmpty());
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

    /** A shape without text and with a height of its own is as high as it says; without a height it is as high as one with
     * one line of text, so that it can be seen and picked. */
    private double neededHeight(AbstractShapeModel_V001 shape, ShapeTextLayouter textLayouter, List<String> lines) {
        if (hasNoText(shape) && shape.height != null) {
            return 0;
        }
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

    /** The text of a box keeps away from the rounded corners: its margin at the sides grows with the radius, but the text
     * keeps at least half of the width. */
    private double paddingX(AbstractShapeModel_V001 shape) {
        if (shape instanceof BoxModel_V001 box) {
            return Math.max(PADDING_X, Math.min(PADDING_X + box.radius, box.width / 4.0));
        }
        return TEXT_FIELD_PADDING;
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
            return ShapeOutlines.looked(box.id, box.outline, List.of(boxOf(box, frame, colors, isRemoved)));
        }
        if (shape instanceof EllipseModel_V001 ellipse) {
            return ShapeOutlines.looked(ellipse.id, ellipse.outline, List.of(ellipseOf(ellipse, frame, colors, isRemoved)));
        }
        if (shape instanceof IconModel_V001 icon) {
            return iconOf(icon, frame, isRemoved);
        }
        String fill = colors.fill(isRemoved);
        return fill == null ? List.of() : List.of(new SceneRectangle(frame.x, frame.y, frame.width, frame.height, fill, null));
    }

    /** The icon of the configuration of the host which the icon names; a name the host doesn't know, or one without an
     * icon, gets the icon which says so. */
    private List<AbstractSceneElement> iconOf(IconModel_V001 icon, Rectangle2D.Double frame, boolean isRemoved) {
        StereotypeLook look = icons.lookOf(icon.iconName);
        SceneVectorImage image = new SceneVectorImage(frame.x, frame.y, frame.width, frame.height,
            IconProblem.of(look) == IconProblem.NONE ? look.icon : ProblemIcon.get());
        double opacity = (double) icon.opacity / IconModel_V001.FULL_OPACITY;
        if (!isRemoved) {
            return List.of(opacity < 1 ? image.faded(opacity) : image);
        }
        double strikeWidth = REMOVED_ICON_STRIKE_SHARE * Math.min(frame.width, frame.height);
        return List.of(image.faded(opacity * REMOVED_ICON_OPACITY), new SceneLine(frame.x, frame.getCenterY(), frame.getMaxX(),
            frame.getCenterY(), false, REMOVED_ICON_STRIKE_COLOR, strikeWidth));
    }

    private SceneRectangle boxOf(BoxModel_V001 box, Rectangle2D.Double frame, StyleColors colors, boolean isRemoved) {
        return new SceneRectangle(frame.x, frame.y, frame.width, frame.height, colors.fill(isRemoved),
            colors.line(isRemoved), ShapeOutlines.widthOf(box.outline))
            .withCornerRadius(box.radius).withPattern(ShapeOutlines.patternOf(box.outline));
    }

    private SceneEllipse ellipseOf(EllipseModel_V001 ellipse, Rectangle2D.Double frame, StyleColors colors,
                                   boolean isRemoved) {
        return new SceneEllipse(frame.x, frame.y, frame.width, frame.height, colors.fill(isRemoved),
            colors.line(isRemoved), ShapeOutlines.widthOf(ellipse.outline)).withPattern(ShapeOutlines.patternOf(ellipse.outline));
    }

    /** The frame of an added or removed shape, in the strong color of its change set. */
    private AbstractSceneElement frameOf(AbstractShapeModel_V001 shape, Rectangle2D.Double frame, String strongColor) {
        if (shape instanceof BoxModel_V001 box) {
            return ChangeFrame.of(frame.width, frame.height, strongColor).withCornerRadius(box.radius)
                .translated(frame.x, frame.y);
        }
        if (shape instanceof EllipseModel_V001) {
            return new SceneEllipse(frame.x, frame.y, frame.width, frame.height, null, strongColor, FRAME_STROKE_WIDTH)
                .keepingVisible();
        }
        return ChangeFrame.around(frame.width, frame.height, strongColor).translated(frame.x, frame.y);
    }
}
