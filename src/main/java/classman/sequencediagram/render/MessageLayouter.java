package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.Arrowheads;
import classman.common.render.BoxGeometry;
import classman.common.render.ChangePalette;
import classman.common.render.SceneLine;
import classman.common.render.SceneText;
import classman.common.render.TextAnchor;
import classman.common.render.TextFont;
import classman.common.render.TextMeasurer;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.common.render.DiagramStyle.ARROW_HALF_WIDTH;
import static classman.common.render.DiagramStyle.STROKE_WIDTH;
import static classman.sequencediagram.render.SequenceDiagramStyle.EMPTY_TEXT_WIDTH;
import static classman.sequencediagram.render.SequenceDiagramStyle.TEXT_ARROW_GAP;

/** Lays out a message or a return: the arrow between two lifelines with its text above it. A return is dashed. */
final class MessageLayouter {
    private final TextMeasurer measurer;
    private final TextFont font;
    private final MessageMarkLayouter markLayouter;

    /** @param measurer measures texts in the font */
    MessageLayouter(TextMeasurer measurer, TextFont font, ChangePalette palette) {
        this.measurer = measurer;
        this.font = font;
        this.markLayouter = new MessageMarkLayouter(measurer, palette);
    }

    /** @param top where the text of the message starts. A message without text takes the room of one line. */
    MessageLayout layout(MessageModel_V001 message, double fromX, double toX, double top) {
        List<String> lines = linesOf(message);
        double arrowY = top + Math.max(1, lines.size()) * measurer.lineHeight() + TEXT_ARROW_GAP;
        List<SceneText> texts = texts(lines, (fromX + toX) / 2, top);
        Point2D.Double start = new Point2D.Double(fromX, arrowY);
        Point2D.Double end = new Point2D.Double(toX, arrowY);
        String color = markLayouter.lineColor(message);

        List<AbstractSceneElement> elements = new ArrayList<>(markLayouter.underlay(message, List.of(start, end), texts));
        elements.add(new SceneLine(fromX, arrowY, toX, arrowY, message.kind == MessageKind_V001.RETURN, color,
            STROKE_WIDTH));
        double[] directionIntoLine = {fromX < toX ? -1 : 1, 0};
        elements.add(arrowhead(message.kind, end, directionIntoLine, color));
        elements.addAll(texts);
        elements.addAll(markLayouter.overlay(message, texts, new Point2D.Double((fromX + toX) / 2, arrowY)));
        Rectangle2D.Double textArea = textAreaOf(texts, (fromX + toX) / 2, top);
        return new MessageLayout(elements, arrowY, boundsOf(texts, textArea, fromX, toX, arrowY), textArea);
    }

    /** The filled arrowhead of a synchronous call, the open one of the other kinds. */
    private AbstractSceneElement arrowhead(MessageKind_V001 kind, Point2D.Double tip, double[] directionIntoLine,
                                           String color) {
        return kind == MessageKind_V001.MESSAGE
            ? Arrowheads.filled(tip, directionIntoLine, color) : Arrowheads.open(tip, directionIntoLine, color);
    }

    /** The area which the text covers, or where it would stand if there is none: as wide as a short text, centered. */
    private Rectangle2D.Double textAreaOf(List<SceneText> texts, double middle, double top) {
        Rectangle2D.Double area = null;
        for (SceneText text : texts) {
            area = BoxGeometry.union(area, new Rectangle2D.Double(text.left(), text.y - measurer.ascent(), text.width,
                measurer.lineHeight()));
        }
        return area != null ? area
            : new Rectangle2D.Double(middle - EMPTY_TEXT_WIDTH / 2, top, EMPTY_TEXT_WIDTH, measurer.lineHeight());
    }

    /** The area of the arrow, and of the text if there is one: the place for a missing text is no part of the picture. */
    private Rectangle2D.Double boundsOf(List<SceneText> texts, Rectangle2D.Double textArea, double fromX, double toX,
                                        double arrowY) {
        Rectangle2D.Double bounds = new Rectangle2D.Double(Math.min(fromX, toX), arrowY - ARROW_HALF_WIDTH,
            Math.abs(toX - fromX), 2 * ARROW_HALF_WIDTH);
        return texts.isEmpty() ? bounds : BoxGeometry.union(bounds, textArea);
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
