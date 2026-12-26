package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.render.ClassDiagramScene;
import classman.diagram.classdiagram.model.v001.AbstractBoxModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.classdiagram.render.SceneElementArea;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fixes the places of the boxes of a diagram while one of them is changed by dragging. A box without a position
 * stands where the layout puts it, depending on the other boxes without one: so on the first change all of them get
 * the position they have, and only the dragged box changes after that. Everything can be put back. */
class PositionFreezer {
  private final ClassDiagramScene startScene;
  private final List<AbstractBoxModel_V001> placedBoxes;
  private Map<AbstractBoxModel_V001, PositionModel_V001> positionsBefore;

  /** @param startScene the diagram as it is before the first change
   * @param placedBoxes the classes and notes of the diagram, which the layout stacks if they have no position */
  PositionFreezer(ClassDiagramScene startScene, List<AbstractBoxModel_V001> placedBoxes) {
    this.startScene = startScene;
    this.placedBoxes = placedBoxes;
  }

  boolean isFrozen() { return positionsBefore != null; }

  /** Remembers all positions and gives each box without one the position it has in the start scene. Does nothing if
   * that was done already. */
  void freeze() {
    if (positionsBefore != null) {
      return;
    }
    positionsBefore = new LinkedHashMap<>();
    for (AbstractBoxModel_V001 placed : placedBoxes) {
      positionsBefore.put(placed, placed.position);
    }
    for (AbstractBoxModel_V001 placed : placedBoxes) {
      SceneElementArea area = startScene.elementAreaOf(placed);
      if (placed.position == null && area != null) {
        placed.position = new PositionModel_V001((int) Math.round(area.area.getX()), (int) Math.round(area.area.getY()));
      }
    }
  }

  /** Puts all positions back as they were before {@link #freeze}. */
  void restore() {
    if (positionsBefore != null) {
      positionsBefore.forEach((box, position) -> box.position = position);
      positionsBefore = null;
    }
  }
}
