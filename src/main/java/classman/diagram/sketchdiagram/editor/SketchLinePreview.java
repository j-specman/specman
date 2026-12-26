package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.StylePreview;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.common.render.Scene;
import classman.diagram.sketchdiagram.model.v001.LineEndModel_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.render.SketchDiagramRenderer;

/** The diagram which the style dialog of lines shows: a straight line with the look the user has chosen, or a triangle
 * if the first selected line is closed. With a change set it is marked as added. */
final class SketchLinePreview {
    private static final int LENGTH = 160;
    private static final int HEIGHT = 60;

    private SketchLinePreview() {
    }

    /** @param template the line whose kind and look the preview has, as far as the user did not choose
     * @param look what the user chose so far
     * @param changeSet the change set which marks the line, null for no mark */
    static Scene scene(SketchDiagramRenderer renderer, LineModel_V001 template, ElementStyleModel_V001 style,
                       LineLookChoice look, String changeSet) {
        LineModel_V001 line = template.isClosed() ? triangle() : straight();
        line.style = style.copy();
        line.startArrowhead = look.startArrowhead != null ? look.startArrowhead : template.startArrowhead;
        line.endArrowhead = look.endArrowhead != null ? look.endArrowhead : template.endArrowhead;
        line.startArrowSize = look.startArrowSize != null ? look.startArrowSize : template.startArrowSize;
        line.endArrowSize = look.endArrowSize != null ? look.endArrowSize : template.endArrowSize;
        line.outline = look.outline.appliedTo(template.outline);
        if (changeSet != null) {
            line.change = new ChangeModel_V001(ChangeType_V001.ADDED, changeSet);
        }
        SketchDiagramModel_V001 diagram = new SketchDiagramModel_V001(null);
        diagram.elements.add(line);
        return renderer.laidOut(diagram).scene;
    }

    private static LineModel_V001 straight() {
        return new LineModel_V001(LineEndModel_V001.free(0, 0), LineEndModel_V001.free(LENGTH, 0));
    }

    private static LineModel_V001 triangle() {
        LineModel_V001 line = new LineModel_V001(LineEndModel_V001.free(0, HEIGHT), LineEndModel_V001.free(0, HEIGHT));
        line.waypoints.add(new PositionModel_V001(LENGTH / 2, 0));
        line.waypoints.add(new PositionModel_V001(LENGTH, HEIGHT));
        return line;
    }
}
