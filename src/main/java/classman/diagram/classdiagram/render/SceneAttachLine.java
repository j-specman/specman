package classman.diagram.classdiagram.render;

import classman.diagram.common.render.ScenePolyline;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.model.v001.AttachLineModel_V001;
import classman.diagram.common.render.SceneConnectionLine;

import java.util.List;

/** The dashed line from a note, a class or a link to the element it is attached to: an anchor line or an association class
 * link. It has no marks at its ends. */
public class SceneAttachLine extends SceneConnectionLine {
    public final AttachLineModel_V001 attachLine;
    /** The note, class or link the line starts at. */
    public final AbstractDiagramElementModel_V001 startElement;

    public SceneAttachLine(AttachLineModel_V001 attachLine, AbstractDiagramElementModel_V001 startElement, ScenePolyline line) {
        super(line, List.of());
        this.attachLine = attachLine;
        this.startElement = startElement;
    }

    @Override
    public SceneAttachLine withStrokeWidth(double width) {
        return new SceneAttachLine(attachLine, startElement, line.withStrokeWidth(width).withRoundCorners());
    }
}
