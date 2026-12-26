package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.render.SceneRelationLine;
import classman.diagram.common.editor.AttachCandidate;
import classman.diagram.common.render.AttachTarget;

import java.awt.geom.Rectangle2D;
import java.util.function.Supplier;

/** Something which a connection which the user draws can end at: a class, an attribute or a relation. */
abstract class ConnectionTarget {

  /** @return the class, attribute or relation which this target stands for */
  abstract Object element();

  /** @return the area which is framed while the connection would end here, null if the target has none */
  abstract Rectangle2D frame();

  /** @return the line which is drawn thick while the connection would end here, null if the target is no relation */
  SceneRelationLine thickLine() {
    return null;
  }

  /** @return the ID of the target, which it gets from the supplier first if it has none */
  abstract String ensureId(Supplier<String> newId);

  /** @return the ID the target has now, null if it has none */
  abstract String id();

  /** Takes the ID away which {@link #ensureId} has given. */
  abstract void takeIdBack();

  /** @return where a dashed line which leads to the target ends at it, made from the shown picture, not found by an
   * ID, so also for a target which has none yet. Only for what a line can lead to, not for a note. */
  AttachTarget attachTarget() {
    throw new UnsupportedOperationException("No line leads to this");
  }

  /** @param newId gives an ID which no element has
   * @return the target as something the end of a dashed line or a dependency can be hung onto */
  AttachCandidate asCandidate(Supplier<String> newId) {
    return new AttachCandidate(this::id, () -> ensureId(newId), this::takeIdBack, attachTarget(), frame(), thickLine());
  }

  static Rectangle2D.Double asDouble(Rectangle2D area) {
    return new Rectangle2D.Double(area.getX(), area.getY(), area.getWidth(), area.getHeight());
  }
}
