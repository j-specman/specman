package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** A drag of one element of the diagram, which changes the model as the mouse moves and can put it back. */
interface DiagramGesture {
  /** @return true once the first move has changed the model */
  boolean hasMoved();

  /** Shows the dragged element where it is when the mouse is at the given point. */
  void to(Point2D at);

  /** Puts everything back where it was before the first move. */
  void cancel();

  /** Does what has to be done when the user lets go of the dragged element, before the diagram is checked and reported.
   * Nothing for most drags. What it writes is taken back by {@link #cancel()}.
   * @throws IllegalArgumentException if the diagram can't be laid out; the drag is cancelled then */
  default void finish() {
  }

  /** @return false if the diagram, laid out after the drag, is not fine to keep, so the drag is cancelled at its end */
  default boolean isAcceptable(SequenceDiagramLayout layout) {
    return true;
  }

  /** @return true if letting go now would not work, because the drag would be cancelled at its end: the user is told
   * while the mouse is still down. A gesture which changes the model only when it is let go tries that and takes it back. */
  default boolean isDropForbidden(SequenceDiagramLayout layout) {
    return hasMoved() && !isAcceptable(layout);
  }

  /** @return what is to be framed because the dragged end would be hung onto it, null if nothing is */
  default Rectangle2D connectionTarget() {
    return null;
  }

  /** @return what the canvas shows while the gesture is on, instead of the marks of the selection, null if it shows
   * none of its own */
  default SelectionMarks marks() {
    return null;
  }
}
