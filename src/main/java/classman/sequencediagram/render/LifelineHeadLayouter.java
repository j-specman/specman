package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.BoxLayout;
import classman.common.render.ChangeFrame;
import classman.common.render.ChangePalette;
import classman.common.render.ColorMix;
import classman.common.render.SceneRectangle;
import classman.common.render.SceneText;
import classman.common.render.StereotypeResolver;
import classman.common.render.StereotypeRow;
import classman.common.render.TextAnchor;
import classman.common.render.TextFont;
import classman.common.render.TextHighlighter;
import classman.common.render.TextMeasurer;
import classman.common.render.TextWrapper;
import classman.sequencediagram.model.v001.LifelineKind_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;

import java.util.ArrayList;
import java.util.List;

import static classman.sequencediagram.render.SequenceDiagramStyle.ACTOR_FIGURE_HEIGHT;
import static classman.sequencediagram.render.SequenceDiagramStyle.ACTOR_TEXT_GAP;
import static classman.sequencediagram.render.SequenceDiagramStyle.HEAD_FILL;
import static classman.common.render.DiagramStyle.FRAME_REACH;
import static classman.common.render.DiagramStyle.PADDING_Y;
import static classman.common.render.DiagramStyle.STROKE;
import static classman.common.render.DiagramStyle.VEILED_MARKED_TEXT;
import static classman.common.render.DiagramStyle.VEILED_STROKE;
import static classman.common.render.DiagramStyle.VEILED_TEXT;
import static classman.common.render.DiagramStyle.VEIL_SHARE;
import static classman.common.render.DiagramStyle.WHITE;
import static classman.sequencediagram.render.SequenceDiagramStyle.HEAD_PADDING_X;
import static classman.sequencediagram.render.SequenceDiagramStyle.MIN_HEAD_WIDTH;

/**
 * Lays out the head of a lifeline: a box, or for an actor a figure, with the stereotype, the name, and below it the
 * type, if there is one. A head with a width of its own wraps the name, the stereotype and the type stay in one line and
 * keep the head from getting narrower. An added or removed lifeline gets a frame, a removed one is veiled and its name
 * struck through. A changed text gets a colored background.
 */
final class LifelineHeadLayouter {
    private static final String TYPE_PREFIX = ": ";

    private final TextMeasurer measurer;
    private final TextFont font;
    private final ChangePalette palette;
    private final StereotypeResolver stereotypes;
    private final TextHighlighter highlighter;
    private final TextWrapper wrapper;

    /** @param measurer measures texts in the font
     * @param stereotypes tells what a stereotype looks like which refers to a configuration of the host */
    LifelineHeadLayouter(TextMeasurer measurer, TextFont font, ChangePalette palette, StereotypeResolver stereotypes) {
        this.measurer = measurer;
        this.font = font;
        this.palette = palette;
        this.stereotypes = stereotypes;
        this.highlighter = new TextHighlighter(measurer, palette);
        this.wrapper = new TextWrapper(measurer);
    }

    BoxLayout layout(LifelineModel_V001 lifeline) {
        boolean hasType = lifeline.type != null && !lifeline.type.isEmpty();
        String stereotype = StereotypeRow.text(lifeline.stereotype,
            StereotypeRow.lookOf(lifeline.stereotype, stereotypes));
        double width = headWidth(lifeline, hasType, stereotype);
        double contentWidth = lifeline.width == null ? Double.POSITIVE_INFINITY : width - 2 * HEAD_PADDING_X;

        boolean isActor = lifeline.kind == LifelineKind_V001.ACTOR;
        double top = isActor ? ACTOR_FIGURE_HEIGHT + ACTOR_TEXT_GAP : PADDING_Y;

        List<SceneText> stereotypeTexts = stereotypeTexts(lifeline, stereotype, width, top);
        double namesTop = top + stereotypeTexts.size() * measurer.lineHeight();
        List<SceneText> names = nameTexts(lifeline, width, contentWidth, namesTop);
        double typeBaseline = namesTop + names.size() * measurer.lineHeight() + measurer.ascent();
        List<SceneText> typeTexts = hasType ? typeTexts(lifeline, width, typeBaseline) : List.of();
        double height = namesTop + (names.size() + (hasType ? 1 : 0)) * measurer.lineHeight() + PADDING_Y;

        List<AbstractSceneElement> elements = new ArrayList<>();
        if (lifeline.change != null) {
            String strongColor = palette.strong(lifeline.change.changeSet);
            elements.add(isActor ? ChangeFrame.around(width, height, strongColor)
                : ChangeFrame.of(width, height, strongColor));
        }
        String fill = lifeline.isRemoved() ? veiledFill() : HEAD_FILL;
        String stroke = lifeline.isRemoved() ? VEILED_STROKE : STROKE;
        if (isActor) {
            elements.addAll(ActorFigure.at(width / 2, fill, stroke));
        }
        else {
            elements.add(new SceneRectangle(0, 0, width, height, fill, stroke));
        }
        elements.addAll(backgrounds(lifeline, stereotypeTexts, names, typeTexts));
        elements.addAll(stereotypeTexts);
        elements.addAll(names);
        elements.addAll(typeTexts);
        elements.addAll(strikes(lifeline, stereotypeTexts, names));
        double outset = lifeline.change == null ? 0 : FRAME_REACH;
        return new BoxLayout(width, height, elements, outset);
    }

    /** The width of the head: the one which it has of its own, but not less than the widest word of the name, the whole
     * stereotype and the whole type, else what its texts need.
     * @param stereotype the text of the stereotype row, null if there is none */
    private double headWidth(LifelineModel_V001 lifeline, boolean hasType, String stereotype) {
        double typeWidth = hasType ? measurer.width(TYPE_PREFIX + lifeline.type, false) : 0;
        double stereotypeWidth = stereotype != null ? measurer.width(TextWrapper.oneLine(stereotype), false) : 0;
        double rowsWidth = Math.max(typeWidth, stereotypeWidth);
        if (lifeline.width != null) {
            double narrowest = Math.max(wrapper.longestWord(lifeline.name, true), rowsWidth);
            return Math.max(lifeline.width, narrowest + 2 * HEAD_PADDING_X);
        }
        double nameWidth = measurer.width(lifeline.name, true);
        return Math.max(MIN_HEAD_WIDTH, Math.max(nameWidth, rowsWidth) + 2 * HEAD_PADDING_X);
    }

    /** The stereotype as one centered line, none if there is nothing to show. */
    private List<SceneText> stereotypeTexts(LifelineModel_V001 lifeline, String stereotype, double headWidth,
                                            double top) {
        if (stereotype == null) {
            return List.of();
        }
        String line = TextWrapper.oneLine(stereotype);
        return List.of(new SceneText(headWidth / 2, top + measurer.ascent(), line, false, TextAnchor.MIDDLE,
            measurer.width(line, false), lifeline.isRemoved() ? VEILED_TEXT : null, font));
    }

    /** The name as centered lines, wrapped at spaces where they don't fit into the content width. */
    private List<SceneText> nameTexts(LifelineModel_V001 lifeline, double headWidth, double contentWidth,
                                      double top) {
        String color = lifeline.isRemoved() ? VEILED_MARKED_TEXT : null;
        List<SceneText> names = new ArrayList<>();
        double baseline = top + measurer.ascent();
        for (String line : wrapper.wrap(lifeline.name, contentWidth, contentWidth, true)) {
            names.add(new SceneText(headWidth / 2, baseline, line, true, TextAnchor.MIDDLE,
                measurer.width(line, true), color, font));
            baseline += measurer.lineHeight();
        }
        return names;
    }

    /** The colon and the type as two texts on one line, so that the mark of a changed type covers the type only. */
    private List<SceneText> typeTexts(LifelineModel_V001 lifeline, double headWidth, double baseline) {
        String color = lifeline.isRemoved() ? VEILED_TEXT : null;
        double prefixWidth = measurer.width(TYPE_PREFIX, false);
        double typeWidth = measurer.width(lifeline.type, false);
        double left = (headWidth - prefixWidth - typeWidth) / 2;
        return List.of(
            new SceneText(left, baseline, TYPE_PREFIX, false, TextAnchor.START, prefixWidth, color, font),
            new SceneText(left + prefixWidth, baseline, lifeline.type, false, TextAnchor.START, typeWidth, color, font));
    }

    private List<SceneRectangle> backgrounds(LifelineModel_V001 lifeline, List<SceneText> stereotypeTexts,
                                             List<SceneText> names, List<SceneText> typeTexts) {
        if (lifeline.isRemoved()) {
            return highlighter.wholeHighlights(lifeline.change.changeSet, names);
        }
        List<SceneRectangle> marks = new ArrayList<>(StereotypeRow.backgrounds(highlighter,
            lifeline.stereotypeElementChange, lifeline.stereotypeChange, stereotypeTexts));
        marks.addAll(highlighter.changeHighlights(lifeline.nameChange, lifeline.name, names));
        if (!typeTexts.isEmpty()) {
            marks.addAll(highlighter.changeHighlights(lifeline.typeChange, lifeline.type, List.of(typeTexts.get(1))));
        }
        return marks;
    }

    private List<AbstractSceneElement> strikes(LifelineModel_V001 lifeline, List<SceneText> stereotypeTexts,
                                               List<SceneText> names) {
        if (lifeline.isRemoved()) {
            return new ArrayList<>(highlighter.strikes(names));
        }
        return new ArrayList<>(StereotypeRow.strikes(highlighter, lifeline.stereotypeElementChange, stereotypeTexts));
    }

    private String veiledFill() {
        return ColorMix.blend(HEAD_FILL, WHITE, VEIL_SHARE);
    }
}
