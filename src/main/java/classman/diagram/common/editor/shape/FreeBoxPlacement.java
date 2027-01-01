package classman.diagram.common.editor.shape;

import classman.diagram.common.model.v001.shape.BoxModel_V001;

import java.awt.geom.Point2D;
import java.util.List;

/** A new free box which the mouse pulls open after the tool of the palette was switched on: a press puts its top left
 * corner, the mouse moves its bottom right corner. The box is no part of the diagram until the mouse has moved or is
 * released, so that a press which is cancelled leaves nothing behind. */
public final class FreeBoxPlacement {
  private final FreeBoxTool tool;
  private final BoxModel_V001 box;
  private final ShapeDrag drag;
  private final FreeBoxEditing editing;
  private boolean isPut;

  FreeBoxPlacement(FreeBoxTool tool, BoxModel_V001 box, ShapeDrag drag, FreeBoxEditing editing) {
    this.tool = tool;
    this.box = box;
    this.drag = drag;
    this.editing = editing;
  }

  public BoxModel_V001 box() {
    return box;
  }

  public boolean isText() {
    return tool == FreeBoxTool.TEXT;
  }

  public boolean isPut() {
    return isPut;
  }

  /** Puts the box into the elements of the diagram, on top of the boxes which are there, unless it is there already.
   * @return true if this call has put it */
  public boolean putInto(List<? super BoxModel_V001> elements) {
    if (isPut) {
      return false;
    }
    editing.insert(elements, box);
    isPut = true;
    return true;
  }

  /** Lets the bottom right corner of the box follow the mouse. */
  public void to(Point2D at) {
    drag.to(at, false);
  }

  /** Takes the box out of the diagram again, if it was put there. */
  public void takeOutOf(List<? super BoxModel_V001> elements) {
    if (isPut) {
      elements.remove(box);
      isPut = false;
    }
  }
}
