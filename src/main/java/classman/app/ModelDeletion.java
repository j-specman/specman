package classman.app;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.change.PlacementRemover_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.diagram.kind.ClassDiagramKind;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.DeletionScope;
import classman.model.live.Diagram_LIMO;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Deleting a node of the model tree with everything which depends on it: below it, the relations and association class
 * links which end at it, and its places in the class diagrams, which go with the relations and anchor lines which
 * lead to them. Notes of the diagrams stay. All of it is one step for undo.
 */
class ModelDeletion {
  private final ClassmanModel_LIMO model;
  private final DeletionScope scope;
  private final Set<String> elementIds;
  private final SourceRewriter_V001 rewriter = new SourceRewriter_V001();
  private final PlacementRemover_V001 remover = new PlacementRemover_V001();

  ModelDeletion(ClassmanModel_LIMO model, AbstractNode_LIMO node) {
    this.model = model;
    this.scope = model.scopeOfDeleting(node);
    this.elementIds = scope.elementIds();
  }

  /** @return what the user must be told before it is deleted, null if nothing goes but the node itself */
  DeletionWarning warning() {
    List<DeletionWarningGroup> groups = new ArrayList<>();
    addGroup(groups, AppTexts.DELETION_INSIDE, inside());
    addGroup(groups, AppTexts.DELETION_RELATIONS, scope.relations().stream().map(ElementDescriptions::of).toList());
    addGroup(groups, AppTexts.DELETION_LINKS, scope.assocLinks().stream().map(ElementDescriptions::of).toList());
    addGroup(groups, AppTexts.DELETION_PLACEMENTS, placingDiagrams().stream().map(diagram -> diagram.name.get()).toList());
    if (groups.isEmpty()) {
      return null;
    }
    AbstractNode_LIMO node = scope.node();
    return new DeletionWarning(AppTexts.deletionQuestion(ElementDescriptions.kindOf(node), node.name.get()), groups);
  }

  void perform() {
    model.delete(scope, this::takePlacementsOut);
  }

  private void addGroup(List<DeletionWarningGroup> groups, String title, List<String> lines) {
    if (!lines.isEmpty()) {
      groups.add(new DeletionWarningGroup(title, lines));
    }
  }

  private List<String> inside() {
    return scope.nodes().stream().skip(1).map(ElementDescriptions::of).toList();
  }

  private void takePlacementsOut() {
    Set<String> ids = new HashSet<>(elementIds);
    scope.relations().forEach(relation -> ids.add(relation.id()));
    for (Diagram_LIMO diagram : survivingClassDiagrams()) {
      diagram.source.set(rewriter.rewritten(diagram.source.get(), stored -> remover.remove(stored, ids)));
    }
  }

  /** @return the class diagrams which stay and show something which goes */
  private List<Diagram_LIMO> placingDiagrams() {
    List<Diagram_LIMO> placing = new ArrayList<>();
    for (Diagram_LIMO diagram : survivingClassDiagrams()) {
      if (placesSomethingWhichGoes(diagram)) {
        placing.add(diagram);
      }
    }
    return placing;
  }

  private boolean placesSomethingWhichGoes(Diagram_LIMO diagram) {
    ClassDiagramModel_V001 stored = rewriter.read(diagram.source.get());
    if (stored == null) {
      return false;
    }
    for (ClassModel_V001 box : stored.classes()) {
      if (box.id != null && elementIds.contains(box.id)) {
        return true;
      }
    }
    return false;
  }

  private List<Diagram_LIMO> survivingClassDiagrams() {
    List<Diagram_LIMO> surviving = new ArrayList<>();
    for (Diagram_LIMO diagram : model.diagrams()) {
      if (diagram.kind().equals(ClassDiagramKind.KEYWORD) && !scope.nodes().contains(diagram)) {
        surviving.add(diagram);
      }
    }
    return surviving;
  }
}
