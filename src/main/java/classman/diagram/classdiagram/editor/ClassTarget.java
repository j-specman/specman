package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.model.v001.ClassModel_V001;

import classman.diagram.classdiagram.render.ClassAttachTarget;
import classman.diagram.common.render.AttachTarget;

import java.awt.geom.Rectangle2D;
import java.util.function.Supplier;

/** A class as the end of a connection. */
class ClassTarget extends ConnectionTarget {
  final ClassModel_V001 box;
  private final Rectangle2D area;

  ClassTarget(ClassModel_V001 box, Rectangle2D area) {
    this.box = box;
    this.area = area;
  }

  @Override
  Object element() { return box; }

  @Override
  Rectangle2D frame() { return area; }

  @Override
  String ensureId(Supplier<String> newId) {
    if (box.id == null) {
      box.id = newId.get();
    }
    return box.id;
  }

  @Override
  String id() { return box.id; }

  @Override
  void takeIdBack() { box.id = null; }

  @Override
  AttachTarget attachTarget() { return new ClassAttachTarget(asDouble(area)); }
}
