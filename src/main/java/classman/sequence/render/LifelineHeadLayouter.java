package classman.sequence.render;

import classman.render.AbstractSceneElement;
import classman.render.BoxLayout;
import classman.render.SceneRectangle;
import classman.render.SceneText;
import classman.render.TextAnchor;
import classman.render.TextFont;
import classman.render.TextMeasurer;
import classman.sequence.model.v001.LifelineModel_V001;

import java.util.ArrayList;
import java.util.List;

import static classman.render.DiagramStyle.CLASS_FILL;
import static classman.render.DiagramStyle.PADDING_Y;
import static classman.render.DiagramStyle.STROKE;
import static classman.sequence.render.SequenceStyle.HEAD_PADDING_X;
import static classman.sequence.render.SequenceStyle.MIN_HEAD_WIDTH;

/** Lays out the head of a lifeline: a box with the name, and below it the type, if there is one. */
final class LifelineHeadLayouter {
    private final TextMeasurer measurer;
    private final TextFont font;

    /** @param measurer measures texts in the font */
    LifelineHeadLayouter(TextMeasurer measurer, TextFont font) {
        this.measurer = measurer;
        this.font = font;
    }

    BoxLayout layout(LifelineModel_V001 lifeline) {
        boolean hasType = lifeline.type != null && !lifeline.type.isEmpty();
        String typeText = hasType ? ": " + lifeline.type : null;
        double nameWidth = measurer.width(lifeline.name, true);
        double textWidth = hasType ? Math.max(nameWidth, measurer.width(typeText, false)) : nameWidth;
        double width = Math.max(MIN_HEAD_WIDTH, textWidth + 2 * HEAD_PADDING_X);
        double height = 2 * PADDING_Y + (hasType ? 2 : 1) * measurer.lineHeight();

        List<AbstractSceneElement> elements = new ArrayList<>();
        elements.add(new SceneRectangle(0, 0, width, height, CLASS_FILL, STROKE));
        double baseline = PADDING_Y + measurer.ascent();
        elements.add(centered(lifeline.name, true, width, baseline));
        if (hasType) {
            elements.add(centered(typeText, false, width, baseline + measurer.lineHeight()));
        }
        return new BoxLayout(width, height, elements);
    }

    private SceneText centered(String text, boolean bold, double boxWidth, double baseline) {
        return new SceneText(boxWidth / 2, baseline, text, bold, TextAnchor.MIDDLE, measurer.width(text, bold), null,
            font);
    }
}
