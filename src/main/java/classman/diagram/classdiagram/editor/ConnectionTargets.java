package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.render.ClassDiagramScene;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.render.SceneRelationLine;
import classman.diagram.classdiagram.render.SceneTextArea;
import classman.diagram.classdiagram.render.TextKind;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** The things a connection can end at in a diagram as it is shown now. */
class ConnectionTargets {
  private final ClassDiagramModel_V001 model;
  private final ClassDiagramScene scene;

  ConnectionTargets(ClassDiagramModel_V001 model, ClassDiagramScene scene) {
    this.model = model;
    this.scene = scene;
  }

  /** @return the class which the point is on or at most the tolerance away from, null if there is none */
  ClassTarget closestClass(Point2D point, double tolerance) {
    return closestClass(point, tolerance, box -> true);
  }

  /** @param allowed tells which of the classes count, the others are not there for this search
   * @return the class which the point is on or at most the tolerance away from, null if there is none */
  ClassTarget closestClass(Point2D point, double tolerance, Predicate<ClassModel_V001> allowed) {
    Map<ClassModel_V001, Rectangle2D> areas = new LinkedHashMap<>();
    for (ClassModel_V001 box : model.classes()) {
      if (allowed.test(box)) {
        areas.put(box, scene.elementAreaOf(box).area);
      }
    }
    ClassModel_V001 closest = ClassPicker.closest(areas, point, tolerance);
    return closest != null ? new ClassTarget(closest, areas.get(closest)) : null;
  }

  /** @return what the anchor of a note can end at below the point: the attribute or method whose line the point is on, else a
   * relation whose line is at most the tolerance away, else a class like {@link #closestClass} finds it. The attribute
   * wins over its class, so the user takes the class by its name or by the space around the attributes. What a change
   * set has removed is no target, nor are the attributes of a class which it has removed. */
  ConnectionTarget closestForAnchor(Point2D point, double tolerance) {
    MemberTarget member = memberAt(point);
    if (member != null && !member.owner.isRemoved()) {
      return member;
    }
    RelationTarget relation = closestRelation(point, tolerance, candidate -> true);
    if (relation != null) {
      return relation;
    }
    return closestClass(point, tolerance, box -> !box.isRemoved());
  }

  /** @param allowed tells for a class, and for an attribute with its class, whether a dependency may start or end
   * there; for a class the attribute is null
   * @return the attribute or method whose line the point is on, else the class like {@link #closestClass} finds it, as far as
   * allowed; null if there is none. The attribute wins over its class, as for the anchor. */
  ConnectionTarget closestForDependency(Point2D point, double tolerance,
                                        BiPredicate<ClassModel_V001, AbstractMemberModel_V001> allowed) {
    MemberTarget member = memberAt(point);
    if (member != null && allowed.test(member.owner, member.member)) {
      return member;
    }
    return closestClass(point, tolerance, box -> allowed.test(box, null));
  }

  /** Only the attributes and methods of the classes of the diagram, which are not removed, count: a note can't be attached to the
   * others. */
  private MemberTarget memberAt(Point2D point) {
    for (int i = scene.textAreas.size() - 1; i >= 0; i--) {
      SceneTextArea text = scene.textAreas.get(i);
      if (isMemberLineOfClass(text) && text.area.contains(point)
        && (text.member.change == null || text.member.change.type != ChangeType_V001.REMOVED)) {
        return new MemberTarget((ClassModel_V001) text.element, text.member, text.attachArea);
      }
    }
    return null;
  }

  private boolean isMemberLineOfClass(SceneTextArea text) {
    return text.kind.compartment() != null && text.member != null
      && text.element instanceof ClassModel_V001 owner && model.classes().contains(owner);
  }

  /** @param allowed tells which of the relations count, the others are not there for this search. A relation which a
   * change set has removed never counts.
   * @return the relation whose line is at most the tolerance away from the point, the closest one, null if there is
   * none */
  RelationTarget closestRelation(Point2D point, double tolerance, Predicate<AbstractRelationModel_V001> allowed) {
    SceneRelationLine closest = null;
    double closestDistance = tolerance;
    for (SceneRelationLine candidate : scene.relationLines) {
      boolean removed = candidate.relation.isRemoved();
      double distance = candidate.distanceTo(point);
      if (!removed && allowed.test(candidate.relation) && distance <= closestDistance) {
        closest = candidate;
        closestDistance = distance;
      }
    }
    return closest != null ? new RelationTarget(closest) : null;
  }
}
