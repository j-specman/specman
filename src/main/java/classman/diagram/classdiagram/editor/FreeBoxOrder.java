package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.render.ClassDiagramScene;
import classman.diagram.common.editor.ElementOrdering;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.render.shape.ShapeLayout;
import classman.model.v001.shared.AbstractElementModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Changes the order of the free boxes of a diagram, which decides which one is drawn on top. The boxes may stand
 * anywhere among the other elements in the source: they change places among themselves, the other elements stay where
 * they are. */
final class FreeBoxOrder {
  /** How far the box moves in the order of the boxes. */
  enum Step { TO_FRONT, FORWARD, BACKWARD, TO_BACK }

  private final ElementOrdering ordering = new ElementOrdering();

  /** Moves the box in the order of the boxes. Forward and backward step over the next box which overlaps it.
   * @return true if the order has changed */
  boolean move(ClassDiagramModel_V001 model, ClassDiagramScene scene, BoxModel_V001 box, Step step) {
    List<Integer> places = new ArrayList<>();
    List<AbstractElementModel_V001> boxes = new ArrayList<>();
    for (int i = 0; i < model.elements.size(); i++) {
      if (model.elements.get(i) instanceof BoxModel_V001 freeBox) {
        places.add(i);
        boxes.add(freeBox);
      }
    }
    List<AbstractElementModel_V001> moved = List.of(box);
    boolean hasChanged = switch (step) {
      case TO_FRONT -> ordering.toFront(boxes, moved);
      case TO_BACK -> ordering.toBack(boxes, moved);
      case FORWARD -> ordering.forward(boxes, moved, (first, second) -> overlap(scene, first, second));
      case BACKWARD -> ordering.backward(boxes, moved, (first, second) -> overlap(scene, first, second));
    };
    if (hasChanged) {
      for (int i = 0; i < places.size(); i++) {
        model.elements.set(places.get(i), (AbstractDiagramElementModel_V001) boxes.get(i));
      }
    }
    return hasChanged;
  }

  private static boolean overlap(ClassDiagramScene scene, AbstractElementModel_V001 first,
                                 AbstractElementModel_V001 second) {
    ShapeLayout a = scene.freeBoxOf((AbstractDiagramElementModel_V001) first);
    ShapeLayout b = scene.freeBoxOf((AbstractDiagramElementModel_V001) second);
    return a != null && b != null && a.frame.intersects(b.frame);
  }
}
