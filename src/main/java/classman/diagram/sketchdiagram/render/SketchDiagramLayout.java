package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.shape.ShapeLayout;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.Scene;
import java.util.List;

/** A laid out sketch diagram: the scene, and where its shapes and lines are, for whoever has to find them with the mouse. */
public class SketchDiagramLayout {
    public final Scene scene;
    /** The boxes, ellipses and text fields in the order of the source, which is the order they are drawn. */
    public final List<ShapeLayout> shapes;
    /** The lines in the order of the source, closed ones too. */
    public final List<LineLayout> lines;
    /** The links in the order of the source. */
    public final List<LinkArea> links;

    public SketchDiagramLayout(Scene scene, List<ShapeLayout> shapes, List<LineLayout> lines, List<LinkArea> links) {
        this.scene = scene;
        this.shapes = List.copyOf(shapes);
        this.lines = List.copyOf(lines);
        this.links = List.copyOf(links);
    }
}
