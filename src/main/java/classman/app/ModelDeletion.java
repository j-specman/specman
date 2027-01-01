package classman.app;

import classman.diagram.classdiagram.model.v001.change.PlacementRemover_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.DeletionScope;
import classman.model.live.Diagram_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;

/**
 * Deleting elements of the model with everything which depends on them: below a node, the relations and association
 * class links which end at them, and their places in the class diagrams, which go with the relations and anchor lines
 * which lead to them. Notes of the diagrams stay. Deleted diagrams take the links to them along, in all other
 * diagrams. All of it is one step for undo.
 * <p>
 * The diagram which asks for the deletion from its editor is left alone: the editor has taken the elements out of it
 * already, and the host stores what it reports.
 */
class ModelDeletion {
  private final ClassmanModel_LIMO model;
  private final DeletionScope scope;
  private final Diagram_LIMO askingDiagram;
  /** The IDs of everything of the scope which a diagram can place. */
  private final Set<String> placedIds = new HashSet<>();
  private final LifelineTypeRemoval lifelineTypes;
  private final DiagramLinkRemoval diagramLinks;
  private final SourceRewriter_V001 rewriter = new SourceRewriter_V001();
  private final PlacementRemover_V001 remover = new PlacementRemover_V001();

  /** Deletes the node, which is asked for by the model tree. */
  ModelDeletion(ClassmanModel_LIMO model, AbstractNode_LIMO node) {
    this(model, List.of(node), null);
  }

  /** @param askingDiagram the diagram whose editor asks for the deletion, null if none does */
  ModelDeletion(ClassmanModel_LIMO model, List<? extends AbstractElement_LIMO> targets, Diagram_LIMO askingDiagram) {
    this.model = model;
    this.askingDiagram = askingDiagram;
    this.scope = model.scopeOfDeleting(targets);
    placedIds.addAll(scope.elementIds());
    scope.relations().forEach(relation -> placedIds.add(relation.id()));
    scope.assocLinks().forEach(link -> placedIds.add(link.id()));
    lifelineTypes = new LifelineTypeRemoval(scope.elementIds());
    diagramLinks = new DiagramLinkRemoval(idsOfDeletedDiagrams());
  }

  /** @return what the user must be told before it is deleted, null if nothing goes but what was asked for */
  DeletionWarning warning() {
    List<DeletionWarningGroup> groups = new ArrayList<>();
    addGroup(groups, AppTexts.DELETION_INSIDE, inside());
    addGroup(groups, AppTexts.DELETION_RELATIONS, scope.relations().stream()
      .filter(relation -> !scope.targets().contains(relation)).map(ElementDescriptions::of).toList());
    addGroup(groups, AppTexts.DELETION_LINKS, scope.assocLinks().stream()
      .filter(link -> !scope.targets().contains(link)).map(ElementDescriptions::of).toList());
    addGroup(groups, AppTexts.DELETION_PLACEMENTS, placingDiagrams().stream().map(diagram -> diagram.name.get()).toList());
    addGroup(groups, AppTexts.DELETION_LIFELINES, lifelinesWhichLoseTheirClass());
    addGroup(groups, AppTexts.DELETION_DIAGRAM_LINKS, linksToDeletedDiagrams());
    return groups.isEmpty() ? null : new DeletionWarning(question(), groups);
  }

  private Set<String> idsOfDeletedDiagrams() {
    Set<String> ids = new HashSet<>();
    scope.nodes().stream().filter(Diagram_LIMO.class::isInstance).forEach(node -> ids.add(node.id()));
    return ids;
  }

  /** @return the links of the diagrams which stay which lead to a diagram which goes, each with its diagram */
  private List<String> linksToDeletedDiagrams() {
    List<String> lines = new ArrayList<>();
    for (Diagram_LIMO diagram : survivingDiagrams()) {
      for (String link : diagramLinks.linksIn(diagram)) {
        lines.add(diagram.name.get() + ": " + link);
      }
    }
    return lines;
  }

  /** @return the lifelines of the sequence diagrams which stay, whose type is a class which goes, each with its diagram */
  private List<String> lifelinesWhichLoseTheirClass() {
    List<String> lines = new ArrayList<>();
    for (Diagram_LIMO diagram : survivingDiagrams(SEQUENCE_KIND)) {
      for (String lifeline : lifelineTypes.lifelinesIn(diagram.source.get())) {
        lines.add(diagram.name.get() + ": " + lifeline);
      }
    }
    return lines;
  }

  void perform() {
    model.delete(scope, this::takePlacementsOut);
  }

  /**
   * Marks everything which would go as removed by the change set, and deletes nothing: the nodes with what lies below
   * them, their members, and the relations and association class links which end at them. An element which has a mark
   * already keeps it. It is one step for undo.
   */
  void markAsRemoved(String changeSet) {
    ChangeModel_V001 removed = new ChangeModel_V001(ChangeType_V001.REMOVED, changeSet);
    model.compose(() -> {
      List<AbstractElement_LIMO> marked = new ArrayList<>();
      scope.elementIds().forEach(id -> marked.add(model.find(id)));
      marked.addAll(scope.relations());
      marked.addAll(scope.assocLinks());
      for (AbstractElement_LIMO element : marked) {
        if (element.change.get() == null) {
          element.change.set(removed);
        }
      }
      for (Diagram_LIMO diagram : survivingDiagrams()) {
        setSourceIfChanged(diagram, diagramLinks.markedRemovedIn(diagram, changeSet));
      }
    });
  }

  private String question() {
    List<AbstractElement_LIMO> targets = scope.targets();
    if (targets.size() > 1) {
      return AppTexts.deletionQuestionMany(targets.size());
    }
    return ElementDescriptions.question(targets.get(0));
  }

  private void addGroup(List<DeletionWarningGroup> groups, String title, List<String> lines) {
    if (!lines.isEmpty()) {
      groups.add(new DeletionWarningGroup(title, lines));
    }
  }

  private List<String> inside() {
    return scope.nodes().stream().filter(node -> !scope.rootNodes().contains(node))
      .map(ElementDescriptions::of).toList();
  }

  private void takePlacementsOut() {
    for (Diagram_LIMO diagram : survivingDiagrams()) {
      setSourceIfChanged(diagram, diagramLinks.withoutLinksIn(diagram));
    }
    for (Diagram_LIMO diagram : survivingDiagrams(CLASS_KIND)) {
      diagram.source.set(rewriter.rewritten(diagram.source.get(), stored -> remover.remove(stored, placedIds)));
    }
    for (Diagram_LIMO diagram : survivingDiagrams(SEQUENCE_KIND)) {
      String withoutTypes = lifelineTypes.withoutTypesIn(diagram.source.get());
      if (!withoutTypes.equals(diagram.source.get())) {
        diagram.source.set(withoutTypes);
      }
    }
  }

  /** @return the class diagrams which stay and show something which goes */
  private List<Diagram_LIMO> placingDiagrams() {
    List<Diagram_LIMO> placing = new ArrayList<>();
    for (Diagram_LIMO diagram : survivingDiagrams(CLASS_KIND)) {
      if (!Collections.disjoint(PlacedElements.idsIn(diagram.source.get()), placedIds)) {
        placing.add(diagram);
      }
    }
    return placing;
  }

  private static void setSourceIfChanged(Diagram_LIMO diagram, String source) {
    if (!source.equals(diagram.source.get())) {
      diagram.source.set(source);
    }
  }

  /** @return the diagrams of the kind which stay, apart from the one which asks for the deletion */
  private List<Diagram_LIMO> survivingDiagrams(String kind) {
    return survivingDiagrams().stream().filter(diagram -> diagram.kind().equals(kind)).toList();
  }

  /** @return the diagrams which stay, apart from the one which asks for the deletion */
  private List<Diagram_LIMO> survivingDiagrams() {
    List<Diagram_LIMO> surviving = new ArrayList<>();
    for (Diagram_LIMO diagram : model.diagrams()) {
      if (diagram != askingDiagram && !scope.nodes().contains(diagram)) {
        surviving.add(diagram);
      }
    }
    return surviving;
  }
}
