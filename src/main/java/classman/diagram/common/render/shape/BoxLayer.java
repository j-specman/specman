package classman.diagram.common.render.shape;

import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.TextMeasurer;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Lays out the boxes which lie below all other parts of a class or sequence diagram, in the order of the source: the
 * last one is on top. A box takes no part in the layout of the diagram, so the layer is the same for both forms. */
public class BoxLayer {
    private final ShapeLayouter shapeLayouter;

    public BoxLayer(TextMeasurer measurer, ChangeColors changeColors) {
        this.shapeLayouter = new ShapeLayouter(measurer, changeColors);
    }

    /** @param boxes the boxes in the order they are drawn */
    public BoxLayerLayout layout(List<BoxModel_V001> boxes) {
        List<AbstractSceneElement> elements = new ArrayList<>();
        List<ShapeLayout> layouts = new ArrayList<>();
        Rectangle2D.Double covered = null;
        for (BoxModel_V001 box : boxes) {
            ShapeLayout layout = shapeLayouter.layout(box);
            layouts.add(layout);
            elements.addAll(layout.below);
            elements.addAll(layout.elements);
            covered = BoxGeometry.union(covered, layout.frame);
        }
        return new BoxLayerLayout(elements, layouts, covered);
    }
}
