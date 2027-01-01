package classman.diagram.classdiagram.editor;

import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.render.SceneConnectionLine;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Collection;
import java.util.List;

/** A drag of something over the diagram, which changes the model as the mouse moves and can put it back. */
abstract class Drag {

  /** @return true once the first move has changed the model */
  abstract boolean hasMoved();

  /** Shows the dragged thing where it is when the mouse is at the given point.
   * @param snapTolerance how close, in units of the diagram, the dragged thing has to come to something it can snap to
   * or hang onto before it does */
  abstract void to(Point2D at, double snapTolerance);

  /** Puts everything back where it was before the first move. */
  abstract void cancel();

  /** @return the classes, notes and links which the drag moves, none if it moves none of them */
  Collection<AbstractDiagramElementModel_V001> movedElements() { return List.of(); }

  /** @return the box which the dragged thing is going to be hung onto, null if it is not hung onto anything else */
  Rectangle2D connectionTarget() { return null; }

  /** @return the line of the relation which the dragged thing is going to be hung onto, to be drawn thick, null if it
   * is not hung onto a relation */
  SceneConnectionLine connectionLine() { return null; }
}
