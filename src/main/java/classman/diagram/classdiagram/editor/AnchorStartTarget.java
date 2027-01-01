package classman.diagram.classdiagram.editor;

import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.function.Supplier;

/** A note or a link as the start of an anchor line. */
class AnchorStartTarget extends ConnectionTarget {
  private final AbstractDiagramElementModel_V001 start;
  private final Rectangle2D area;

  AnchorStartTarget(AbstractDiagramElementModel_V001 start, Rectangle2D area) {
    this.start = start;
    this.area = area;
  }

  @Override
  Object element() { return start; }

  @Override
  Rectangle2D frame() { return area; }

  @Override
  String ensureId(Supplier<String> newId) {
    if (start.id == null) {
      start.id = newId.get();
    }
    return start.id;
  }

  @Override
  String id() { return start.id; }

  @Override
  void takeIdBack() { start.id = null; }
}
