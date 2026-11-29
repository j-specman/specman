package classman.sequence.render;

import classman.render.AbstractSceneElement;
import classman.render.Arrowheads;
import classman.render.BoxGeometry;
import classman.render.SceneLine;
import classman.render.SceneText;
import classman.render.TextAnchor;
import classman.render.TextFont;
import classman.render.TextMeasurer;
import classman.sequence.model.v001.MessageKind_V001;
import classman.sequence.model.v001.MessageModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.render.DiagramStyle.ARROW_HALF_WIDTH;
import static classman.render.DiagramStyle.STROKE;
import static classman.render.DiagramStyle.STROKE_WIDTH;
import static classman.sequence.render.SequenceStyle.TEXT_ARROW_GAP;

/** Lays out a message or a return: the arrow between two lifelines with its text above it. A return is dashed. */
final class MessageLayouter {
    private final TextMeasurer measurer;
    private final TextFont font;

    /** @param measurer measures texts in the font */
    MessageLayouter(TextMeasurer measurer, TextFont font) {
        this.measurer = measurer;
        this.font = font;
    }

    /** @param top where the text of the message starts. A message without text takes the room of one line. */
    MessageLayout layout(MessageModel_V001 message, double fromX, double toX, double top) {
        List<String> lines = linesOf(message);
        double arrowY = top + Math.max(1, lines.size()) * measurer.lineHeight() + TEXT_ARROW_GAP;
        boolean isReturn = message.kind == MessageKind_V001.RETURN;
        List<AbstractSceneElement> elements = new ArrayList<>();
        elements.add(new SceneLine(fromX, arrowY, toX, arrowY, isReturn, STROKE, STROKE_WIDTH));
        double[] directionIntoLine = {fromX < toX ? -1 : 1, 0};
        elements.add(Arrowheads.open(new Point2D.Double(toX, arrowY), directionIntoLine, STROKE));
        Rectangle2D.Double bounds = new Rectangle2D.Double(Math.min(fromX, toX), arrowY - ARROW_HALF_WIDTH,
            Math.abs(toX - fromX), 2 * ARROW_HALF_WIDTH);
        for (SceneText text : texts(lines, (fromX + toX) / 2, top)) {
            elements.add(text);
            bounds = BoxGeometry.union(bounds, new Rectangle2D.Double(text.left(), text.y - measurer.ascent(),
                text.width, measurer.lineHeight()));
        }
        return new MessageLayout(elements, arrowY, bounds);
    }

    private List<String> linesOf(MessageModel_V001 message) {
        if (message.text == null || message.text.isEmpty()) {
            return List.of();
        }
        return List.of(message.text.split("\n", -1));
    }

    private List<SceneText> texts(List<String> lines, double middle, double top) {
        List<SceneText> texts = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            double baseline = top + i * measurer.lineHeight() + measurer.ascent();
            texts.add(new SceneText(middle, baseline, lines.get(i), false, TextAnchor.MIDDLE,
                measurer.width(lines.get(i), false), null, font));
        }
        return texts;
    }
}
