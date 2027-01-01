package classman.diagram.common.editor.shape;

import classman.diagram.common.editor.ElementOrdering;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.render.shape.ShapeLayout;
import classman.model.v001.shared.AbstractElementModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Changes the order of the free boxes of a diagram, which decides which one is drawn on top. The boxes may stand
 * anywhere among the other elements in the source: they change places among themselves, the other elements stay where
 * they are. */
public final class FreeBoxOrder {
  /** How far the box moves in the order of the boxes. */
  public enum Step { TO_FRONT, FORWARD, BACKWARD, TO_BACK }

  private final ElementOrdering ordering = new ElementOrdering();

  /** Moves the box in the order of the boxes. Forward and backward step over the next box which overlaps it.
   * @param elements the top level elements of the diagram, which hold the boxes
   * @param layoutOf where a box is drawn, null if the diagram doesn't show it
   * @return true if the order has changed */
  public boolean move(List<? super BoxModel_V001> elements, Function<AbstractShapeModel_V001, ShapeLayout> layoutOf,
                      BoxModel_V001 box, Step step) {
    List<Integer> places = new ArrayList<>();
    List<AbstractElementModel_V001> boxes = new ArrayList<>();
    for (int i = 0; i < elements.size(); i++) {
      if (elements.get(i) instanceof BoxModel_V001 freeBox) {
        places.add(i);
        boxes.add(freeBox);
      }
    }
    List<AbstractElementModel_V001> moved = List.of(box);
    boolean hasChanged = switch (step) {
      case TO_FRONT -> ordering.toFront(boxes, moved);
      case TO_BACK -> ordering.toBack(boxes, moved);
      case FORWARD -> ordering.forward(boxes, moved, (first, second) -> overlap(layoutOf, first, second));
      case BACKWARD -> ordering.backward(boxes, moved, (first, second) -> overlap(layoutOf, first, second));
    };
    if (hasChanged) {
      for (int i = 0; i < places.size(); i++) {
        elements.set(places.get(i), (BoxModel_V001) boxes.get(i));
      }
    }
    return hasChanged;
  }

  private static boolean overlap(Function<AbstractShapeModel_V001, ShapeLayout> layoutOf,
                                 AbstractElementModel_V001 first, AbstractElementModel_V001 second) {
    ShapeLayout a = layoutOf.apply((AbstractShapeModel_V001) first);
    ShapeLayout b = layoutOf.apply((AbstractShapeModel_V001) second);
    return a != null && b != null && a.frame.intersects(b.frame);
  }
}
