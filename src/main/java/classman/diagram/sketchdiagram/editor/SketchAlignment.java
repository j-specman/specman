package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.render.BoxGeometry;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/** Aligns and distributes elements of a sketch, as PowerPoint does for selected objects: aligned elements meet the edge
 * or the middle of the frame around all of them, distributed elements get equal gaps between them while the outermost
 * two stay. The elements are moved exactly, the grid doesn't matter. */
final class SketchAlignment {
    static final int MINIMUM_TO_ALIGN = 2;
    static final int MINIMUM_TO_DISTRIBUTE = 3;

    private final SketchMover mover;

    SketchAlignment(SketchMover mover) {
        this.mover = mover;
    }

    /** @param boundsOf the frame of an element as it is drawn, null for an element without one
     * @return true if an element was moved */
    boolean align(List<AbstractElementModel_V001> elements, Function<AbstractElementModel_V001, Rectangle2D.Double> boundsOf,
                  SketchAlign kind) {
        List<Framed> framed = framed(elements, boundsOf);
        if (framed.size() < MINIMUM_TO_ALIGN) {
            return false;
        }
        Rectangle2D.Double all = union(framed);
        boolean hasMoved = false;
        for (Framed element : framed) {
            hasMoved |= move(element, kind.shiftX(element.frame, all), kind.shiftY(element.frame, all));
        }
        return hasMoved;
    }

    /** @return true if an element was moved */
    boolean distribute(List<AbstractElementModel_V001> elements, Function<AbstractElementModel_V001, Rectangle2D.Double> boundsOf,
                       boolean isHorizontal) {
        List<Framed> framed = new ArrayList<>(framed(elements, boundsOf));
        if (framed.size() < MINIMUM_TO_DISTRIBUTE) {
            return false;
        }
        framed.sort(Comparator.comparingDouble(element -> isHorizontal ? element.frame.getMinX() : element.frame.getMinY()));
        Rectangle2D.Double all = union(framed);
        double sizes = framed.stream().mapToDouble(element -> isHorizontal ? element.frame.getWidth() : element.frame.getHeight()).sum();
        double span = isHorizontal ? all.getWidth() : all.getHeight();
        double gap = (span - sizes) / (framed.size() - 1);
        double next = isHorizontal ? all.getMinX() : all.getMinY();
        boolean hasMoved = false;
        for (Framed element : framed) {
            double shift = next - (isHorizontal ? element.frame.getMinX() : element.frame.getMinY());
            hasMoved |= isHorizontal ? move(element, shift, 0) : move(element, 0, shift);
            next += gap + (isHorizontal ? element.frame.getWidth() : element.frame.getHeight());
        }
        return hasMoved;
    }

    private boolean move(Framed element, double dx, double dy) {
        int stepX = (int) Math.round(dx);
        int stepY = (int) Math.round(dy);
        if (stepX == 0 && stepY == 0) {
            return false;
        }
        mover.translate(element.element, stepX, stepY);
        return true;
    }

    private List<Framed> framed(List<AbstractElementModel_V001> elements,
                                Function<AbstractElementModel_V001, Rectangle2D.Double> boundsOf) {
        List<Framed> framed = new ArrayList<>();
        for (AbstractElementModel_V001 element : elements) {
            Rectangle2D.Double frame = boundsOf.apply(element);
            if (frame != null) {
                framed.add(new Framed(element, frame));
            }
        }
        return framed;
    }

    private Rectangle2D.Double union(List<Framed> framed) {
        Rectangle2D.Double union = null;
        for (Framed element : framed) {
            union = BoxGeometry.union(union, element.frame);
        }
        return union;
    }
}
