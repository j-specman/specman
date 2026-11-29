package classman.sequencediagram.render;

import classman.classdiagram.render.AbstractSceneElement;
import classman.classdiagram.render.BoxLayout;
import classman.classdiagram.render.ChangePalette;
import classman.classdiagram.render.ClassBoxLayouter;
import classman.classdiagram.render.ColorMix;
import classman.classdiagram.render.SceneRectangle;
import classman.classdiagram.render.SceneText;
import classman.classdiagram.render.TextAnchor;
import classman.classdiagram.render.TextFont;
import classman.classdiagram.render.TextHighlighter;
import classman.classdiagram.render.TextMeasurer;
import classman.sequencediagram.model.v001.LifelineModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static classman.classdiagram.render.DiagramStyle.CLASS_FILL;
import static classman.classdiagram.render.DiagramStyle.FRAME_STROKE_WIDTH;
import static classman.classdiagram.render.DiagramStyle.PADDING_Y;
import static classman.classdiagram.render.DiagramStyle.STROKE;
import static classman.classdiagram.render.DiagramStyle.VEILED_MARKED_TEXT;
import static classman.classdiagram.render.DiagramStyle.VEILED_STROKE;
import static classman.classdiagram.render.DiagramStyle.VEILED_TEXT;
import static classman.classdiagram.render.DiagramStyle.VEIL_SHARE;
import static classman.classdiagram.render.DiagramStyle.WHITE;
import static classman.sequencediagram.render.SequenceStyle.HEAD_PADDING_X;
import static classman.sequencediagram.render.SequenceStyle.MIN_HEAD_WIDTH;

/**
 * Lays out the head of a lifeline: a box with the name, and below it the type, if there is one. An added or removed
 * lifeline gets a frame, a removed one is veiled and its name struck through. A changed text gets a colored background.
 */
final class LifelineHeadLayouter {
    private static final String TYPE_PREFIX = ": ";

    private final TextMeasurer measurer;
    private final TextFont font;
    private final ChangePalette palette;
    private final TextHighlighter highlighter;

    /** @param measurer measures texts in the font */
    LifelineHeadLayouter(TextMeasurer measurer, TextFont font, ChangePalette palette) {
        this.measurer = measurer;
        this.font = font;
        this.palette = palette;
        this.highlighter = new TextHighlighter(measurer, palette);
    }

    BoxLayout layout(LifelineModel_V001 lifeline) {
        boolean hasType = lifeline.type != null && !lifeline.type.isEmpty();
        double nameWidth = measurer.width(lifeline.name, true);
        double typeWidth = hasType ? measurer.width(TYPE_PREFIX + lifeline.type, false) : 0;
        double width = Math.max(MIN_HEAD_WIDTH, Math.max(nameWidth, typeWidth) + 2 * HEAD_PADDING_X);
        double height = 2 * PADDING_Y + (hasType ? 2 : 1) * measurer.lineHeight();

        double baseline = PADDING_Y + measurer.ascent();
        SceneText name = new SceneText(width / 2, baseline, lifeline.name, true, TextAnchor.MIDDLE, nameWidth,
            lifeline.isRemoved() ? VEILED_MARKED_TEXT : null, font);
        List<SceneText> typeTexts = hasType
            ? typeTexts(lifeline, width, typeWidth, baseline + measurer.lineHeight()) : List.of();

        List<AbstractSceneElement> elements = new ArrayList<>();
        if (lifeline.change != null) {
            elements.add(ClassBoxLayouter.frameOf(width, height, palette.strong(lifeline.change.changeSet)));
        }
        elements.add(new SceneRectangle(0, 0, width, height, lifeline.isRemoved() ? veiledFill() : CLASS_FILL,
            lifeline.isRemoved() ? VEILED_STROKE : STROKE));
        elements.addAll(backgrounds(lifeline, name, typeTexts));
        elements.add(name);
        elements.addAll(typeTexts);
        if (lifeline.isRemoved()) {
            elements.addAll(highlighter.strikes(List.of(name)));
        }
        double outset = lifeline.change == null ? 0 : FRAME_STROKE_WIDTH / 2;
        return new BoxLayout(width, height, elements, Map.of(), outset, Map.of());
    }

    /** The colon and the type as two texts on one line, so that the mark of a changed type covers the type only. */
    private List<SceneText> typeTexts(LifelineModel_V001 lifeline, double boxWidth, double textWidth, double baseline) {
        String color = lifeline.isRemoved() ? VEILED_TEXT : null;
        double prefixWidth = measurer.width(TYPE_PREFIX, false);
        double left = (boxWidth - textWidth) / 2;
        return List.of(
            new SceneText(left, baseline, TYPE_PREFIX, false, TextAnchor.START, prefixWidth, color, font),
            new SceneText(left + prefixWidth, baseline, lifeline.type, false, TextAnchor.START,
                measurer.width(lifeline.type, false), color, font));
    }

    private List<SceneRectangle> backgrounds(LifelineModel_V001 lifeline, SceneText name, List<SceneText> typeTexts) {
        if (lifeline.isRemoved()) {
            return highlighter.wholeHighlights(lifeline.change.changeSet, List.of(name));
        }
        List<SceneRectangle> marks = new ArrayList<>(
            highlighter.changeHighlights(lifeline.nameChange, lifeline.name, List.of(name)));
        if (!typeTexts.isEmpty()) {
            marks.addAll(highlighter.changeHighlights(lifeline.typeChange, lifeline.type, List.of(typeTexts.get(1))));
        }
        return marks;
    }

    private String veiledFill() {
        return ColorMix.blend(CLASS_FILL, WHITE, VEIL_SHARE);
    }
}
