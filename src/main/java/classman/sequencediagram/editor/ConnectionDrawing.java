package classman.sequencediagram.editor;

import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The drawing of a line with the mouse, from the element it started at to the element it would end at. */
interface ConnectionDrawing {
  /** Moves the free end of the line to the point of the diagram and finds what the line would end at there. */
  void to(Point2D point, SequenceDiagramLayout layout);

  /** @return the line from where it started to where the mouse is */
  Line2D line();

  /** @return the frames around what the line would end at, none if there is nothing */
  List<Rectangle2D> frames();

  /** @return the ghosts, shown dashed, of what would be made for the line, none for most lines */
  default List<Rectangle2D> ghostBars() {
    return List.of();
  }
}
