package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.render.RelationAttachTarget;
import classman.diagram.classdiagram.render.SceneRelationLine;
import classman.diagram.common.render.AttachTarget;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.function.Supplier;

/** A relation as the end of a connection: it is marked by its line, which is drawn thick. */
class RelationTarget extends ConnectionTarget {
  private final SceneRelationLine relationLine;

  RelationTarget(SceneRelationLine relationLine) {
    this.relationLine = relationLine;
  }

  @Override
  Object element() { return relationLine.relation; }

  @Override
  Rectangle2D frame() { return null; }

  @Override
  SceneRelationLine thickLine() { return relationLine; }

  @Override
  String ensureId(Supplier<String> newId) {
    if (relationLine.relation.id == null) {
      relationLine.relation.id = newId.get();
    }
    return relationLine.relation.id;
  }

  @Override
  String id() { return relationLine.relation.id; }

  @Override
  void takeIdBack() { relationLine.relation.id = null; }

  @Override
  AttachTarget attachTarget() {
    return new RelationAttachTarget(relationLine.points().stream()
      .map(point -> new Point2D.Double(point.getX(), point.getY())).toList());
  }
}
