package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.Arrowheads;
import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.Circles;
import classman.diagram.common.render.PathGeometry;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.TextAnchor;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.ARROW_HALF_WIDTH;
import static classman.diagram.common.render.DiagramStyle.STROKE_WIDTH;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.EMPTY_TEXT_WIDTH;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.END_CROSS_HALF;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.OPEN_END_RADIUS;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.SELF_LOOP_HEIGHT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.SELF_LOOP_REACH;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.TEXT_ARROW_GAP;

/** Lays out a message or a return: the arrow between two lifelines with its text above it. A return and a create are dashed. */
final class MessageLayouter {
    /** What the sum of fractions may be off by, so that a y which is a whole number is not rounded up to the next one. */
    private static final double ROUNDING_ERROR = 1e-6;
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
     * @param fromX the x where the arrow starts, the middle of the dot of a found message; for a self message where its
     * loop leaves the bar
     * @param toX the x where the arrow ends, the middle of the dot of a lost message; for a self message where its loop
     * meets the bar */
    MessageLayout layout(MessageModel_V001 message, double fromX, double toX, double top) {
        List<String> lines = linesOf(message);
        double arrowY = arrowY(top, lines.size());
        return message.isSelf() ? loop(message, lines, fromX, toX, arrowY, top)
            : straight(message, lines, fromX, toX, arrowY, top);
    }

    private MessageLayout straight(MessageModel_V001 message, List<String> lines, double fromX,
                                   double toX, double arrowY, double top) {
        Point2D.Double start = new Point2D.Double(fromX, arrowY);
        Point2D.Double end = new Point2D.Double(toX, arrowY);
        List<Point2D.Double> path = List.of(start, end);
        List<SceneText> texts = textsAt(message, lines, path, (fromX + toX) / 2, TextAnchor.MIDDLE, top);
        String color = markLayouter.lineColor(message);
        double direction = fromX < toX ? 1 : -1;
        double lineFromX = message.isFound() ? fromX + direction * OPEN_END_RADIUS : fromX;
        double lineToX = toX - direction * endGap(message);

        SceneLine line = new SceneLine(lineFromX, arrowY, lineToX, arrowY, isDashed(message.kind),
            color, STROKE_WIDTH);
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
        Rectangle2D.Double textArea = textAreaOf(texts, (fromX + toX) / 2, top);
        return assembled(message, path, texts, line, marks, new Point2D.Double((fromX + toX) / 2, arrowY),
            boundsOf(message, texts, textArea, fromX, toX, arrowY), textArea);
    }

    /** The loop of a message from a lifeline to itself: out to the right, down by {@link
     * SequenceDiagramStyle#SELF_LOOP_HEIGHT}, back to the left. Its text stands above the arrow which leaves, starting
     * at the bar. */
    private MessageLayout loop(MessageModel_V001 message, List<String> lines, double fromX,
                               double toX, double arrowY, double top) {
        double loopX = Math.max(fromX, toX) + SELF_LOOP_REACH;
        double arrivalY = arrowY + SELF_LOOP_HEIGHT;
        List<Point2D.Double> path = List.of(new Point2D.Double(fromX, arrowY), new Point2D.Double(loopX, arrowY),
            new Point2D.Double(loopX, arrivalY), new Point2D.Double(toX, arrivalY));
        double textLeft = fromX + TEXT_ARROW_GAP;
        List<SceneText> texts = textsAt(message, lines, path, textLeft, TextAnchor.START, top);
        String color = markLayouter.lineColor(message);
        ScenePolyline line = new ScenePolyline(new double[] {fromX, loopX, loopX, toX},
            new double[] {arrowY, arrowY, arrivalY, arrivalY}, isDashed(message.kind), color, STROKE_WIDTH);
        List<AbstractSceneElement> marks = List.of(arrowhead(message.kind, path.get(3), new double[] {1, 0}, color));
        Rectangle2D.Double textArea = textAreaOf(texts, textLeft + EMPTY_TEXT_WIDTH / 2, top);
        Rectangle2D.Double bounds = new Rectangle2D.Double(Math.min(fromX, toX), arrowY - ARROW_HALF_WIDTH,
            loopX - Math.min(fromX, toX), SELF_LOOP_HEIGHT + 2 * ARROW_HALF_WIDTH);
        return assembled(message, path, texts, line, marks, new Point2D.Double(loopX, (arrowY + arrivalY) / 2),
            texts.isEmpty() ? bounds : BoxGeometry.union(bounds, textArea), textArea);
    }

    private MessageLayout assembled(MessageModel_V001 message, List<Point2D.Double> path,
                                    List<SceneText> texts, AbstractSceneElement line, List<AbstractSceneElement> marks,
                                    Point2D.Double crossCenter, Rectangle2D.Double bounds, Rectangle2D.Double textArea) {
        List<AbstractSceneElement> elements = new ArrayList<>(markLayouter.underlay(message, path, texts));
        elements.add(line);
        elements.addAll(marks);
        elements.addAll(texts);
        elements.addAll(markLayouter.overlay(message, texts, crossCenter));
        return new MessageLayout(elements, line, marks, path, bounds, textArea);
    }

    /** @return the y of an arrow below a text of the given number of lines starting at top; no text takes one line. It is
     * a whole number, rounded up, because the y which the editor writes into the source is one: a row which the editor
     * pins where it stands then doesn't move by the rest. */
    double arrowY(double top, int lineCount) {
        return Math.ceil(top + Math.max(1, lineCount) * measurer.lineHeight() + TEXT_ARROW_GAP - ROUNDING_ERROR);
    }

    /** @param wantedY the y which the event asks for, null if it asks for none
     * @return the wanted y, but not above the row directly below top: the order of the events is the time, and a place
     * above that row would swap them. Without a wanted y the row directly below top. */
    double arrowY(double top, int lineCount, Integer wantedY) {
        double nextRow = arrowY(top, lineCount);
        return wantedY == null ? nextRow : Math.max(wantedY, nextRow);
    }

    /** @param top where the text of the message starts if it follows the row before it in the usual distance
     * @return where the text of the message starts, so that its arrow stands at the y which the message asks for, but not
     * higher than the usual distance below the row before. Without a y the usual distance. */
    double rowTop(MessageModel_V001 message, double top) {
        int lineCount = linesOf(message).size();
        return top + arrowY(top, lineCount, message.y) - arrowY(top, lineCount);
    }

    /** @return the distance from the top of the text of the message, or of the place for it, to its arrow */
    double textToArrow(MessageModel_V001 message) {
        return arrowY(0, linesOf(message).size());
    }

    /** @return where the text of the message starts, so that its arrow stands at exactly the y of the message: for a message
     * which takes no row */
    double rowTopAt(MessageModel_V001 message) {
        return message.y - arrowY(0, linesOf(message).size());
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

    /** The text stands above the arrow, where the anchor at defaultX says, or where the user has put it: its middle at a
     * percent of the length of the arrow and a distance from it. The row of the message is the same either way, see
     * {@link #layout}. */
    private List<SceneText> textsAt(MessageModel_V001 message, List<String> lines, List<Point2D.Double> arrow,
                                    double defaultX, TextAnchor defaultAnchor, double top) {
        if (message.textPlace == null || lines.isEmpty()) {
            return texts(lines, defaultX, defaultAnchor, top);
        }
        double distance = message.textPlace.distanceAlong(PathGeometry.length(arrow));
        Point2D.Double middle = PathGeometry.pointBesideExtended(arrow, distance, message.textPlace.across);
        return texts(lines, middle.x, TextAnchor.MIDDLE, middle.y - lines.size() * measurer.lineHeight() / 2);
    }

    /** The lines stand one below the other from top. A text of one line stands where the anchor says. A text of several
     * lines is flush left: the block stands with its middle at x if the anchor is the middle, and each line starts at the
     * left side of the block. */
    private List<SceneText> texts(List<String> lines, double x, TextAnchor anchor, double top) {
        boolean isBlock = anchor == TextAnchor.MIDDLE && lines.size() > 1;
        double left = isBlock ? x - widestOf(lines) / 2 : x;
        TextAnchor lineAnchor = isBlock ? TextAnchor.START : anchor;
        List<SceneText> texts = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            double baseline = top + i * measurer.lineHeight() + measurer.ascent();
            texts.add(new SceneText(left, baseline, lines.get(i), false, lineAnchor,
                measurer.width(lines.get(i), false), null, font));
        }
        return texts;
    }

    private double widestOf(List<String> lines) {
        double widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, measurer.width(line, false));
        }
        return widest;
    }
}
