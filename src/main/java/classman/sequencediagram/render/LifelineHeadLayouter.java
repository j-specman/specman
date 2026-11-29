package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.BoxLayout;
import classman.common.render.ChangeFrame;
import classman.common.render.ChangePalette;
import classman.common.render.ColorMix;
import classman.common.render.SceneRectangle;
import classman.common.render.SceneText;
import classman.common.render.TextAnchor;
import classman.common.render.TextFont;
import classman.common.render.TextHighlighter;
import classman.common.render.TextMeasurer;
import classman.common.render.TextWrapper;
import classman.sequencediagram.model.v001.LifelineModel_V001;

import java.util.ArrayList;
import java.util.List;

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
 * Lays out the head of a lifeline: a box with the name, and below it the type, if there is one. A head with a width of
 * its own wraps the name and cuts the type off. An added or removed
 * lifeline gets a frame, a removed one is veiled and its name struck through. A changed text gets a colored background.
 */
final class LifelineHeadLayouter {
    private static final String TYPE_PREFIX = ": ";

    private final TextMeasurer measurer;
    private final TextFont font;
    private final ChangePalette palette;
    private final TextHighlighter highlighter;
    private final TextWrapper wrapper;

    /** @param measurer measures texts in the font */
    LifelineHeadLayouter(TextMeasurer measurer, TextFont font, ChangePalette palette) {
        this.measurer = measurer;
        this.font = font;
        this.palette = palette;
        this.highlighter = new TextHighlighter(measurer, palette);
        this.wrapper = new TextWrapper(measurer);
    }

    BoxLayout layout(LifelineModel_V001 lifeline) {
        boolean hasType = lifeline.type != null && !lifeline.type.isEmpty();
        double width = headWidth(lifeline, hasType);
        double contentWidth = lifeline.width == null ? Double.POSITIVE_INFINITY : width - 2 * HEAD_PADDING_X;

        List<SceneText> names = nameTexts(lifeline, width, contentWidth);
        double typeBaseline = PADDING_Y + names.size() * measurer.lineHeight() + measurer.ascent();
        List<SceneText> typeTexts = hasType ? typeTexts(lifeline, width, contentWidth, typeBaseline) : List.of();
        double height = 2 * PADDING_Y + (names.size() + (hasType ? 1 : 0)) * measurer.lineHeight();

        List<AbstractSceneElement> elements = new ArrayList<>();
        if (lifeline.change != null) {
            elements.add(ChangeFrame.of(width, height, palette.strong(lifeline.change.changeSet)));
        }
        elements.add(new SceneRectangle(0, 0, width, height, lifeline.isRemoved() ? veiledFill() : HEAD_FILL,
            lifeline.isRemoved() ? VEILED_STROKE : STROKE));
        elements.addAll(backgrounds(lifeline, names, typeTexts));
        elements.addAll(names);
        elements.addAll(typeTexts);
        if (lifeline.isRemoved()) {
            elements.addAll(highlighter.strikes(names));
        }
        double outset = lifeline.change == null ? 0 : FRAME_REACH;
        return new BoxLayout(width, height, elements, outset);
    }

    /** The width of the head: the one which it has of its own, but not less than the widest word of the name, else what
     * its texts need. */
    private double headWidth(LifelineModel_V001 lifeline, boolean hasType) {
        if (lifeline.width != null) {
            return Math.max(lifeline.width, wrapper.longestWord(lifeline.name, true) + 2 * HEAD_PADDING_X);
        }
        double nameWidth = measurer.width(lifeline.name, true);
        double typeWidth = hasType ? measurer.width(TYPE_PREFIX + lifeline.type, false) : 0;
        return Math.max(MIN_HEAD_WIDTH, Math.max(nameWidth, typeWidth) + 2 * HEAD_PADDING_X);
    }

    /** The name as centered lines, wrapped at spaces where they don't fit into the content width. */
    private List<SceneText> nameTexts(LifelineModel_V001 lifeline, double headWidth, double contentWidth) {
        String color = lifeline.isRemoved() ? VEILED_MARKED_TEXT : null;
        List<SceneText> names = new ArrayList<>();
        double baseline = PADDING_Y + measurer.ascent();
        for (String line : wrapper.wrap(lifeline.name, contentWidth, contentWidth, true)) {
            names.add(new SceneText(headWidth / 2, baseline, line, true, TextAnchor.MIDDLE,
                measurer.width(line, true), color, font));
            baseline += measurer.lineHeight();
        }
        return names;
    }

    /** The colon and the type, cut off where it doesn't fit into the content width, as two texts on one line, so that
     * the mark of a changed type covers the type only. */
    private List<SceneText> typeTexts(LifelineModel_V001 lifeline, double headWidth, double contentWidth,
                                      double baseline) {
        String color = lifeline.isRemoved() ? VEILED_TEXT : null;
        double prefixWidth = measurer.width(TYPE_PREFIX, false);
        String shownType = wrapper.clip(lifeline.type, contentWidth - prefixWidth, false);
        double typeWidth = measurer.width(shownType, false);
        double left = (headWidth - prefixWidth - typeWidth) / 2;
        return List.of(
            new SceneText(left, baseline, TYPE_PREFIX, false, TextAnchor.START, prefixWidth, color, font),
            new SceneText(left + prefixWidth, baseline, shownType, false, TextAnchor.START, typeWidth, color, font));
    }

    private List<SceneRectangle> backgrounds(LifelineModel_V001 lifeline, List<SceneText> names,
                                             List<SceneText> typeTexts) {
        if (lifeline.isRemoved()) {
            return highlighter.wholeHighlights(lifeline.change.changeSet, names);
        }
        List<SceneRectangle> marks = new ArrayList<>(
            highlighter.changeHighlights(lifeline.nameChange, lifeline.name, names));
        if (!typeTexts.isEmpty()) {
            marks.addAll(highlighter.changeHighlights(lifeline.typeChange, lifeline.type, List.of(typeTexts.get(1))));
        }
        return marks;
    }

    private String veiledFill() {
        return ColorMix.blend(HEAD_FILL, WHITE, VEIL_SHARE);
    }
}
