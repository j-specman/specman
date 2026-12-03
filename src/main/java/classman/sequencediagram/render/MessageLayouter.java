package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.Arrowheads;
import classman.common.render.BoxGeometry;
import classman.common.render.ChangePalette;
import classman.common.render.Circles;
import classman.common.render.PathGeometry;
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
import static classman.sequencediagram.render.SequenceDiagramStyle.END_CROSS_HALF;
import static classman.sequencediagram.render.SequenceDiagramStyle.OPEN_END_RADIUS;
import static classman.sequencediagram.render.SequenceDiagramStyle.TEXT_ARROW_GAP;

/** Lays out a message or a return: the arrow between two lifelines with its text above it. A return and a create are dashed. */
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

    /** @param top where the text of the message starts. A message without text takes the room of one line.
     * @param fromX the x where the arrow starts, the middle of the dot of a found message
     * @param toX the x where the arrow ends, the middle of the dot of a lost message */
    MessageLayout layout(MessageModel_V001 message, double fromX, double toX, double top) {
        List<String> lines = linesOf(message);
        double arrowY = arrowY(top, lines.size());
        Point2D.Double start = new Point2D.Double(fromX, arrowY);
        Point2D.Double end = new Point2D.Double(toX, arrowY);
        List<SceneText> texts = textsAt(message, lines, start, end, top);
        String color = markLayouter.lineColor(message);
        double direction = fromX < toX ? 1 : -1;
        double lineFromX = message.isFound() ? fromX + direction * OPEN_END_RADIUS : fromX;
        double lineToX = toX - direction * endGap(message);

        List<AbstractSceneElement> elements = new ArrayList<>(markLayouter.underlay(message, List.of(start, end), texts));
        SceneLine line = new SceneLine(lineFromX, arrowY, lineToX, arrowY, isDashed(message.kind),
            color, STROKE_WIDTH);
        elements.add(line);
        List<AbstractSceneElement> marks = new ArrayList<>();
        marks.add(arrowhead(message.kind, new Point2D.Double(lineToX, arrowY), new double[] {-direction, 0}, color));
        if (message.isFound()) {
            marks.add(Circles.at(fromX, arrowY, OPEN_END_RADIUS, color, color));
        }
        if (message.isLost()) {
            marks.add(Circles.at(toX, arrowY, OPEN_END_RADIUS, color, color));
        }
        if (message.kind == MessageKind_V001.DELETE) {
            marks.addAll(EndCross.at(toX, arrowY, color));
        }
        elements.addAll(marks);
        elements.addAll(texts);
        elements.addAll(markLayouter.overlay(message, texts, new Point2D.Double((fromX + toX) / 2, arrowY)));
        Rectangle2D.Double textArea = textAreaOf(texts, (fromX + toX) / 2, top);
        return new MessageLayout(elements, line, marks, arrowY,
            boundsOf(message, texts, textArea, fromX, toX, arrowY), textArea);
    }

    /** @return the y of an arrow below a text of the given number of lines starting at top; no text takes one line */
    double arrowY(double top, int lineCount) {
        return top + Math.max(1, lineCount) * measurer.lineHeight() + TEXT_ARROW_GAP;
    }

    /** @param wantedY the y which the event asks for, null if it asks for none
     * @return the wanted y, but not above the row directly below top: the order of the events is the time, and a place
     * above that row would swap them. Without a wanted y the row directly below top. */
    double arrowY(double top, int lineCount, Integer wantedY) {
        double nextRow = arrowY(top, lineCount);
        return wantedY == null ? nextRow : Math.max(wantedY, nextRow);
    }

    /** @return where the text of the message starts, so that its arrow stands at the y which the message asks for */
    double rowTop(MessageModel_V001 message, double top) {
        int lineCount = linesOf(message).size();
        return top + arrowY(top, lineCount, message.y) - arrowY(top, lineCount);
    }

    private boolean isDashed(MessageKind_V001 kind) {
        return kind == MessageKind_V001.RETURN || kind == MessageKind_V001.CREATE;
    }

    /** How far the arrow stops before the middle of its end: at the dot of a lost message, at the cross of a delete. */
    private double endGap(MessageModel_V001 message) {
        if (message.isLost()) {
            return OPEN_END_RADIUS;
        }
        return message.kind == MessageKind_V001.DELETE ? END_CROSS_HALF : 0;
    }

    /** The filled arrowhead of a synchronous call and of a delete, the open one of the other kinds. */
    private AbstractSceneElement arrowhead(MessageKind_V001 kind, Point2D.Double tip, double[] directionIntoLine,
                                           String color) {
        return kind == MessageKind_V001.MESSAGE || kind == MessageKind_V001.DELETE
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

    /** The area of the arrow, and of the text if there is one: the place for a missing text is no part of the picture.
     * The dot of a lost or found message reaches beyond the middle which gives its place. */
    private Rectangle2D.Double boundsOf(MessageModel_V001 message, List<SceneText> texts,
                                        Rectangle2D.Double textArea, double fromX, double toX, double arrowY) {
        double reach = message.isLost() || message.isFound() ? OPEN_END_RADIUS : 0;
        Rectangle2D.Double bounds = new Rectangle2D.Double(Math.min(fromX, toX) - reach, arrowY - ARROW_HALF_WIDTH,
            Math.abs(toX - fromX) + 2 * reach, 2 * ARROW_HALF_WIDTH);
        if (message.kind == MessageKind_V001.DELETE) {
            bounds = BoxGeometry.union(bounds, new Rectangle2D.Double(toX - END_CROSS_HALF, arrowY - END_CROSS_HALF,
                2 * END_CROSS_HALF, 2 * END_CROSS_HALF));
        }
        return texts.isEmpty() ? bounds : BoxGeometry.union(bounds, textArea);
    }

    private List<String> linesOf(MessageModel_V001 message) {
        if (message.text == null || message.text.isEmpty()) {
            return List.of();
        }
        return List.of(message.text.split("\n", -1));
    }

    /** The text stands centered above the arrow, or where the user has put it: its middle at a percent of the length of
     * the arrow and a distance from it. The row of the message is the same either way, see {@link #layout}. */
    private List<SceneText> textsAt(MessageModel_V001 message, List<String> lines, Point2D.Double start,
                                    Point2D.Double end, double top) {
        if (message.textPlace == null || lines.isEmpty()) {
            return texts(lines, (start.x + end.x) / 2, top);
        }
        List<Point2D.Double> arrow = List.of(start, end);
        double distance = message.textPlace.distanceAlong(PathGeometry.length(arrow));
        Point2D.Double middle = PathGeometry.pointBesideExtended(arrow, distance, message.textPlace.across);
        return texts(lines, middle.x, middle.y - lines.size() * measurer.lineHeight() / 2);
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
