package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.LineMarks;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.TextHighlighter;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.STROKE;
import static classman.diagram.common.render.DiagramStyle.VEILED_LINE;

/**
 * Makes the change marks of a message. An added or removed message gets a thick line in the color of the change set
 * under its own line. A removed one is veiled, with a cross on its line and a text which is struck through. A text which
 * a change set changed gets a colored background. The mark of the text of an added or removed message is not shown.
 */
final class MessageMarkLayouter {
    private final TextHighlighter highlighter;
    private final ChangePalette palette;

    MessageMarkLayouter(TextMeasurer measurer, ChangePalette palette) {
        this.highlighter = new TextHighlighter(measurer, palette);
        this.palette = palette;
    }

    /** The color of the arrow: the usual stroke color, veiled for a removed message. */
    String lineColor(MessageModel_V001 message) {
        return message.isRemoved() ? VEILED_LINE : STROKE;
    }

    /** What goes below the arrow. */
    List<AbstractSceneElement> underlay(MessageModel_V001 message, List<Point2D.Double> path, List<SceneText> lines) {
        if (message.change == null) {
            return new ArrayList<>(highlighter.changeHighlights(message.textChange, message.text, lines));
        }
        List<AbstractSceneElement> underlay = new ArrayList<>();
        underlay.add(LineMarks.thickLine(path, palette.strong(message.change.changeSet)));
        underlay.addAll(highlighter.wholeHighlights(message.change.changeSet, lines));
        return underlay;
    }

    /** What goes above the arrow and the text: the strike through the text, and the cross. */
    List<AbstractSceneElement> overlay(MessageModel_V001 message, List<SceneText> lines, Point2D.Double crossCenter) {
        List<AbstractSceneElement> overlay = new ArrayList<>();
        if (message.isRemoved()) {
            overlay.addAll(highlighter.strikes(lines));
            overlay.addAll(LineMarks.cross(crossCenter));
        }
        return overlay;
    }
}
