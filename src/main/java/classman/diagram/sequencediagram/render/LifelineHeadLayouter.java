package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ChangeFrame;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.MarkedText;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.SceneVectorImage;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.StereotypeRow;
import classman.diagram.common.render.TaggedValueRows;
import classman.diagram.common.render.TextAnchor;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.render.TextHighlighter;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.common.render.TextWrapper;
import classman.diagram.common.render.VectorImage;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.FRAME_REACH;
import static classman.diagram.common.render.DiagramStyle.PADDING_Y;
import static classman.diagram.common.render.DiagramStyle.STEREOTYPE_ICON_GAP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTOR_ARM_REACH;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTOR_FIGURE_HEIGHT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTOR_TEXT_GAP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.HEAD_PADDING_X;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.MIN_HEAD_WIDTH;

/**
 * Lays out the head of a lifeline: a box, or for an actor a figure, with the stereotype, the name, and below it the
 * type, if there is one. A head with a width of its own wraps the name, the stereotype and the type stay in one line and
 * keep the head from getting narrower. The icon of a stereotype stands right of the name, and takes the place of the
 * figure of an actor. An added or removed lifeline gets a frame, a removed one is veiled and its name struck through. A
 * changed text gets a colored background.
 */
final class LifelineHeadLayouter {
    private static final String TYPE_PREFIX = LifelineArea.TYPE_PREFIX;

    private final TextMeasurer measurer;
    private final TextFont font;
    private final ChangePalette palette;
    private final StereotypeResolver stereotypes;
    private final TextHighlighter highlighter;
    private final TextWrapper wrapper;
    private final TaggedRowsLayouter tagsLayouter;

    /** @param measurer measures texts in the font
     * @param stereotypes tells what a stereotype looks like which refers to a configuration of the host */
    LifelineHeadLayouter(TextMeasurer measurer, TextFont font, ChangePalette palette, StereotypeResolver stereotypes) {
        this.measurer = measurer;
        this.font = font;
        this.palette = palette;
        this.stereotypes = stereotypes;
        this.highlighter = new TextHighlighter(measurer, palette);
        this.wrapper = new TextWrapper(measurer);
        this.tagsLayouter = new TaggedRowsLayouter(measurer, font, highlighter, wrapper);
    }

    LifelineHeadLayout layout(LifelineModel_V001 lifeline) {
        String type = shownTypeOf(lifeline);
        boolean hasType = type != null;
        StereotypeLook look = StereotypeRow.lookOf(lifeline.stereotype, stereotypes);
        LifelineColors colors = new LifelineColors(lifeline, look);
        String stereotype = StereotypeRow.text(lifeline.stereotype, look);
        VectorImage icon = StereotypeRow.iconOf(lifeline.stereotype, look);
        boolean isActor = lifeline.kind == LifelineKind_V001.ACTOR;
        double iconReserve = icon != null && !isActor ? measurer.lineHeight() + STEREOTYPE_ICON_GAP : 0;

        List<MarkedText> tagTexts = TaggedValueRows.texts(lifeline.taggedValues);
        double width = headWidth(lifeline, type, stereotype, iconReserve, tagsLayouter.widestRow(tagTexts));
        double nameWidth = lifeline.width == null ? Double.POSITIVE_INFINITY : width - 2 * HEAD_PADDING_X - iconReserve;
        double top = isActor ? ACTOR_FIGURE_HEIGHT + ACTOR_TEXT_GAP : PADDING_Y;

        List<SceneText> stereotypeTexts = stereotypeTexts(stereotype, width, top, colors);
        double namesTop = top + stereotypeTexts.size() * measurer.lineHeight();
        List<SceneText> names = nameTexts(lifeline, (width - iconReserve) / 2, nameWidth, namesTop, colors);
        double typeBaseline = namesTop + names.size() * measurer.lineHeight() + measurer.ascent();
        List<SceneText> typeTexts = hasType ? typeTexts(type, width, typeBaseline, colors) : List.of();
        double tagsTop = namesTop + (names.size() + (hasType ? 1 : 0)) * measurer.lineHeight();
        TaggedRowsLayout tags = tagsLayouter.layout(lifeline.taggedValues, tagTexts, width, tagsTop,
            !lifeline.isRemoved(), colors.text);
        double height = tagsTop + tags.height + PADDING_Y;

        SceneVectorImage iconElement = icon == null ? null
            : isActor ? new SceneVectorImage((width - ACTOR_FIGURE_HEIGHT) / 2, 0, ACTOR_FIGURE_HEIGHT,
                ACTOR_FIGURE_HEIGHT, icon)
            : StereotypeRow.iconRightOfName(icon, names, width - iconReserve, namesTop, measurer.lineHeight());

        List<AbstractSceneElement> elements = new ArrayList<>(shape(lifeline, icon != null, width, height, colors));
        elements.addAll(backgrounds(lifeline, stereotypeTexts, names, typeTexts, iconElement));
        elements.addAll(tags.backgrounds);
        elements.addAll(stereotypeTexts);
        elements.addAll(names);
        elements.addAll(typeTexts);
        elements.addAll(tags.texts);
        if (iconElement != null) {
            elements.add(iconElement);
        }
        elements.addAll(strikes(lifeline, stereotypeTexts, names, typeTexts, iconElement));
        elements.addAll(tags.strikes);
        double outset = lifeline.change == null ? 0 : FRAME_REACH;
        SceneText stereotypeRow = stereotypeTexts.isEmpty() ? null : stereotypeTexts.get(0);
        Rectangle2D.Double stereotypeText = stereotypeRow == null ? null : stereotypeTextArea(stereotypeRow, top);
        Rectangle2D.Double typeText = typeTexts.isEmpty() ? null
            : new Rectangle2D.Double(typeTexts.get(1).left(), typeBaseline - measurer.ascent(), typeTexts.get(1).width,
                measurer.lineHeight());
        return new LifelineHeadLayout(width, height, elements, outset,
            stereotypeRow == null ? null : stereotypeRowArea(stereotypeRow, top), stereotypeText,
            nameTextArea(names, namesTop), typeText, tags.areas,
            isActor ? ACTOR_FIGURE_HEIGHT / 2 : height / 2, isActor ? ACTOR_ARM_REACH : width / 2);
    }

    /** The area of the name: all its lines, the widest one decides the width. */
    private Rectangle2D.Double nameTextArea(List<SceneText> names, double top) {
        double left = names.stream().mapToDouble(SceneText::left).min().orElse(0);
        double right = names.stream().mapToDouble(line -> line.left() + line.width).max().orElse(left);
        return new Rectangle2D.Double(left, top, right - left, names.size() * measurer.lineHeight());
    }

    /** The area of the stereotype row with its angle brackets. */
    private Rectangle2D.Double stereotypeRowArea(SceneText row, double top) {
        return new Rectangle2D.Double(row.left(), top, row.width, measurer.lineHeight());
    }

    /** The area of the text between the angle brackets of the stereotype row, which is where the user types it. */
    private Rectangle2D.Double stereotypeTextArea(SceneText row, double top) {
        double prefixWidth = measurer.width(StereotypeRow.PREFIX, false);
        double suffixWidth = measurer.width(StereotypeRow.SUFFIX, false);
        return new Rectangle2D.Double(row.left() + prefixWidth, top, row.width - prefixWidth - suffixWidth,
            measurer.lineHeight());
    }

    /** The frame of an added or removed lifeline, and the box, or the figure of an actor, which an icon replaces. */
    private List<AbstractSceneElement> shape(LifelineModel_V001 lifeline, boolean hasIcon, double width, double height,
                                             LifelineColors colors) {
        boolean isActor = lifeline.kind == LifelineKind_V001.ACTOR;
        List<AbstractSceneElement> shape = new ArrayList<>();
        if (lifeline.change != null) {
            String strongColor = palette.strong(lifeline.change.changeSet);
            shape.add(isActor ? ChangeFrame.around(width, height, strongColor)
                : ChangeFrame.of(width, height, strongColor));
        }
        if (!isActor) {
            shape.add(new SceneRectangle(0, 0, width, height, colors.fill, colors.stroke));
        }
        else if (!hasIcon) {
            shape.addAll(ActorFigure.at(width / 2, colors.fill, colors.stroke));
        }
        return shape;
    }

    /** The width of the head: the one which it has of its own, but not less than the widest word of the name, the whole
     * stereotype and the whole type, else what its texts need.
     * @param stereotype the text of the stereotype row, null if there is none
     * @param iconReserve the room which the icon beside the name takes away from the name, 0 if there is none
     * @param tagsWidth the width of the widest row of tagged values, which only counts for a head without its own width:
     * with one, the rows are cut off */
    private double headWidth(LifelineModel_V001 lifeline, String type, String stereotype, double iconReserve,
                             double tagsWidth) {
        double typeWidth = type != null ? measurer.width(TYPE_PREFIX + type, false) : 0;
        double stereotypeWidth = stereotype != null ? measurer.width(TextWrapper.oneLine(stereotype), false) : 0;
        double rowsWidth = Math.max(typeWidth, stereotypeWidth);
        if (lifeline.width != null) {
            double narrowest = Math.max(wrapper.longestWord(lifeline.name, true) + iconReserve, rowsWidth);
            return Math.max(lifeline.width, narrowest + 2 * HEAD_PADDING_X);
        }
        double nameWidth = measurer.width(lifeline.name, true) + iconReserve;
        return Math.max(MIN_HEAD_WIDTH, Math.max(nameWidth, Math.max(rowsWidth, tagsWidth)) + 2 * HEAD_PADDING_X);
    }

    /** The stereotype as one centered line, none if there is nothing to show. */
    private List<SceneText> stereotypeTexts(String stereotype, double headWidth, double top, LifelineColors colors) {
        if (stereotype == null) {
            return List.of();
        }
        String line = TextWrapper.oneLine(stereotype);
        return List.of(new SceneText(headWidth / 2, top + measurer.ascent(), line, false, TextAnchor.MIDDLE,
            measurer.width(line, false), colors.text, font));
    }

    /** The name as lines centered at the given x, wrapped at spaces where they don't fit into the width. */
    private List<SceneText> nameTexts(LifelineModel_V001 lifeline, double centerX, double width, double top,
                                      LifelineColors colors) {
        List<SceneText> names = new ArrayList<>();
        double baseline = top + measurer.ascent();
        for (String line : wrapper.wrap(lifeline.name, width, width, true)) {
            names.add(new SceneText(centerX, baseline, line, true, TextAnchor.MIDDLE, measurer.width(line, true),
                colors.name, font));
            baseline += measurer.lineHeight();
        }
        return names;
    }

    /** The colon and the type as two texts on one line, so that the mark of a changed type covers the type only. */
    private List<SceneText> typeTexts(String type, double headWidth, double baseline,
                                      LifelineColors colors) {
        double prefixWidth = measurer.width(TYPE_PREFIX, false);
        double typeWidth = measurer.width(type, false);
        double left = (headWidth - prefixWidth - typeWidth) / 2;
        return List.of(
            new SceneText(left, baseline, TYPE_PREFIX, false, TextAnchor.START, prefixWidth, colors.text, font),
            new SceneText(left + prefixWidth, baseline, type, false, TextAnchor.START, typeWidth, colors.text,
                font));
    }

    private List<SceneRectangle> backgrounds(LifelineModel_V001 lifeline, List<SceneText> stereotypeTexts,
                                             List<SceneText> names, List<SceneText> typeTexts,
                                             SceneVectorImage iconElement) {
        if (lifeline.isRemoved()) {
            return highlighter.wholeHighlights(lifeline.change.changeSet, names);
        }
        List<SceneRectangle> marks = new ArrayList<>(StereotypeRow.backgrounds(highlighter,
            lifeline.stereotypeElementChange, lifeline.stereotypeChange, stereotypeTexts));
        if (iconElement != null) {
            marks.addAll(StereotypeRow.iconBackgrounds(palette, lifeline.stereotypeElementChange,
                lifeline.stereotypeChange, iconElement));
        }
        marks.addAll(highlighter.changeHighlights(lifeline.nameChange, lifeline.name, names));
        if (!typeTexts.isEmpty()) {
            List<SceneText> type = List.of(typeTexts.get(1));
            marks.addAll(isTypeRemoved(lifeline) ? highlighter.wholeHighlights(lifeline.typeChange.changeSet, type)
                : highlighter.changeHighlights(lifeline.typeChange, lifeline.type, type));
        }
        return marks;
    }

    /** @return the text of the type as the head shows it: the type, or the type which a change set has removed, null if
     * the head shows none */
    private static String shownTypeOf(LifelineModel_V001 lifeline) {
        if (lifeline.type != null && !lifeline.type.isEmpty()) {
            return lifeline.type;
        }
        return isTypeRemoved(lifeline) ? lifeline.typeChange.backup : null;
    }

    /** @return whether a change set has removed the type, which then stays as the empty text with the mark and shows
     * struck through with the type it had */
    private static boolean isTypeRemoved(LifelineModel_V001 lifeline) {
        boolean isEmpty = lifeline.type != null && lifeline.type.isEmpty();
        return isEmpty && lifeline.typeChange != null && lifeline.typeChange.backup != null
            && !lifeline.typeChange.backup.isEmpty();
    }

    private List<AbstractSceneElement> strikes(LifelineModel_V001 lifeline, List<SceneText> stereotypeTexts,
                                               List<SceneText> names, List<SceneText> typeTexts,
                                               SceneVectorImage iconElement) {
        if (lifeline.isRemoved()) {
            return new ArrayList<>(highlighter.strikes(names));
        }
        List<AbstractSceneElement> strikes = new ArrayList<>(
            StereotypeRow.strikes(highlighter, lifeline.stereotypeElementChange, stereotypeTexts));
        if (iconElement != null) {
            strikes.addAll(StereotypeRow.iconStrikes(lifeline.stereotypeElementChange, iconElement));
        }
        if (!typeTexts.isEmpty() && isTypeRemoved(lifeline)) {
            strikes.addAll(highlighter.strikes(List.of(typeTexts.get(1))));
        }
        return strikes;
    }
}
