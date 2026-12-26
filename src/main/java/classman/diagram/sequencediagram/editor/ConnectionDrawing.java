package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The drawing of a line with the mouse, from the element it started at to the element it would end at. */
interface ConnectionDrawing {
  /** Moves the free end of the line to the point of the diagram and finds what the line would end at there. */
  void to(Point2D point, SequenceDiagramLayout layout);

  /** @return the line from where it started to where the mouse is, null for the drawing of an area, see {@link #area()} */
  Line2D line();

  /** @return the frames around what the line would end at, none if there is nothing */
  List<Rectangle2D> frames();

  /** @return the ghosts, shown dashed, of what would be made for the line, none for most lines */
  default List<Rectangle2D> ghostBars() {
    return List.of();
  }

  /** @return the area which is drawn instead of a line, null if the drawing is a line or has not been dragged yet */
  default Rectangle2D area() {
    return null;
  }

  /** @return true if letting go now would make nothing, and the user is told while the mouse is still down */
  default boolean isForbidden() {
    return false;
  }
}
