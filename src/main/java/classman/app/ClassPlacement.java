package classman.app;

import classman.diagram.classdiagram.model.v001.AbstractBoxModel_V001;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.model.v001.AssocClassLinkModel_V001;
import classman.diagram.classdiagram.model.v001.AssociationRelationModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.DependencyRelationModel_V001;
import classman.diagram.classdiagram.model.v001.ExtendsRelationModel_V001;
import classman.diagram.classdiagram.model.v001.ImplementsRelationModel_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.diagram.classdiagram.render.ClassDiagramScene;
import classman.diagram.classdiagram.render.DiagramRenderer;
import classman.diagram.classdiagram.render.SceneElementArea;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.model.live.AssocLink_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Relation_LIMO;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Puts classes of the model into a class diagram: each gets a place in the stored text of the diagram, with the
 * relations and association class links which lead to the classes already there. A relation or link which the diagram
 * left out before, because the user hid it, stays out as long as both its classes were there. The rest, name, members and
 * look, the diagram takes from the model, see {@link ClassDiagramProjection}. Classes which are placed together stand
 * side by side, as far apart as their width and a gap. It is one step for undo.
 */
class ClassPlacement {
  /** The space between two classes which are placed together. */
  static final int GAP = 40;

  private final ClassmanModel_LIMO model;
  private final DiagramRenderer renderer;
  private final SourceRewriter_V001 rewriter = new SourceRewriter_V001();

  /** @param renderer tells how wide the classes are drawn, so that they don't overlap */
  ClassPlacement(ClassmanModel_LIMO model, DiagramRenderer renderer) {
    this.model = model;
    this.renderer = renderer;
  }

  /** Places the classes which the diagram doesn't have yet in a row, the first with its top left corner at the point.
   * Classes which are placed already are left alone, and so is a diagram which can't be read.
   * @return the classes which were placed, none if the diagram stayed as it was */
  List<Classifier_LIMO> place(Diagram_LIMO diagram, List<Classifier_LIMO> classes, Point at) {
    Set<String> placedBefore = PlacedElements.idsIn(diagram.source.get());
    List<Classifier_LIMO> added = new ArrayList<>();
    for (Classifier_LIMO classifier : classes) {
      if (!placedBefore.contains(classifier.id()) && !added.contains(classifier)) {
        added.add(classifier);
      }
    }
    String withClasses = rewriter.rewritten(diagram.source.get(), stored -> addTo(stored, added, placedBefore, at));
    if (withClasses.equals(diagram.source.get())) {
      return List.of();
    }
    Map<String, Double> widths = widthsOf(withClasses, added);
    String arranged = rewriter.rewritten(withClasses, stored -> arrange(stored, added, widths, at));
    model.compose(() -> diagram.source.set(arranged));
    return added;
  }

  private void addTo(ClassDiagramModel_V001 stored, List<Classifier_LIMO> added, Set<String> placedBefore, Point at) {
    added.forEach(classifier -> stored.elements.add(boxOf(classifier, at.x, at.y)));
    Set<String> placedNow = new HashSet<>(placedBefore);
    added.forEach(classifier -> placedNow.add(classifier.id()));
    addRelations(stored, placedBefore, placedNow);
  }

  /** @return how wide each of the classes is drawn, as the diagram shows it, with the members which the model gives it */
  private Map<String, Double> widthsOf(String source, List<Classifier_LIMO> classes) {
    ClassDiagramModel_V001 shown = rewriter.read(new ClassDiagramProjection(model).project(source));
    Map<String, Double> widths = new HashMap<>();
    if (shown == null) {
      return widths;
    }
    ClassDiagramScene scene = renderer.layout(shown);
    for (Classifier_LIMO classifier : classes) {
      SceneElementArea area = scene.elementAreaOf(shown.boxWithId(classifier.id()));
      if (area != null) {
        widths.put(classifier.id(), area.area.getWidth());
      }
    }
    return widths;
  }

  /** Puts the new classes side by side, the first at the point, each right of the one before with a gap. */
  private static void arrange(ClassDiagramModel_V001 stored, List<Classifier_LIMO> added, Map<String, Double> widths,
                              Point at) {
    double x = at.x;
    for (Classifier_LIMO classifier : added) {
      AbstractBoxModel_V001 box = stored.boxWithId(classifier.id());
      if (box != null) {
        box.position = new PositionModel_V001((int) Math.round(x), at.y);
        x += widths.getOrDefault(classifier.id(), 0.0) + GAP;
      }
    }
  }

  private static ClassModel_V001 boxOf(Classifier_LIMO classifier, int x, int y) {
    ClassModel_V001 box = new ClassModel_V001(classifier.name.get(), classifier.kind());
    box.id = classifier.id();
    box.position = new PositionModel_V001(x, y);
    return box;
  }

  /** Adds the relations and links of which both classes are placed now and one of them was not before. */
  private void addRelations(ClassDiagramModel_V001 stored, Set<String> placedBefore, Set<String> placedNow) {
    Set<String> relationIds = new HashSet<>();
    stored.relations().forEach(relation -> relationIds.add(relation.id));
    Set<String> relationsAdded = new HashSet<>();
    for (Relation_LIMO relation : model.relations()) {
      if (!relationIds.contains(relation.id()) && isNewlyPlaced(relation, placedBefore, placedNow)) {
        stored.elements.add(relationBoxOf(relation));
        relationIds.add(relation.id());
        relationsAdded.add(relation.id());
      }
    }
    Set<String> linkIds = new HashSet<>();
    stored.assocClassLinks().forEach(link -> linkIds.add(link.id));
    for (AssocLink_LIMO link : model.assocLinks()) {
      boolean isClassNew = placedNow.contains(link.classId()) && !placedBefore.contains(link.classId());
      boolean isLinkNew = isClassNew || relationsAdded.contains(link.relationId());
      if (!linkIds.contains(link.id()) && isLinkNew && placedNow.contains(link.classId())
        && relationIds.contains(link.relationId())) {
        AssocClassLinkModel_V001 box = new AssocClassLinkModel_V001(link.classId(), link.relationId());
        box.id = link.id();
        stored.elements.add(box);
        linkIds.add(link.id());
      }
    }
  }

  /** @return whether both ends of the relation are in classes which are placed now and at least one of them was not */
  private static boolean isNewlyPlaced(Relation_LIMO relation, Set<String> placedBefore, Set<String> placedNow) {
    Classifier_LIMO source = relation.sourceClass();
    Classifier_LIMO target = relation.targetClass();
    if (source == null || target == null || !placedNow.contains(source.id()) || !placedNow.contains(target.id())) {
      return false;
    }
    return !placedBefore.contains(source.id()) || !placedBefore.contains(target.id());
  }

  private static AbstractRelationModel_V001 relationBoxOf(Relation_LIMO relation) {
    AbstractRelationModel_V001 box = switch (relation.type.get()) {
      case ASSOCIATION, AGGREGATION, COMPOSITION -> new AssociationRelationModel_V001(relation.type.get(),
        relation.fromId.get(), relation.toId.get());
      case EXTENDS -> new ExtendsRelationModel_V001(relation.fromId.get(), relation.toId.get());
      case IMPLEMENTS -> new ImplementsRelationModel_V001(relation.fromId.get(), relation.toId.get());
      case DEPENDENCY -> new DependencyRelationModel_V001(relation.fromId.get(), relation.toId.get());
    };
    box.id = relation.id();
    return box;
  }
}
