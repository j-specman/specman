package classman.app;

import classman.diagram.classdiagram.model.v001.change.ChangeSetRenamer_V001;
import classman.diagram.common.model.v001.change.ChangeMarkRenamer_V001;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;

/**
 * Gives all marks of one change set to another one, in the whole model: on the packages, classes, members, relations and
 * tagged values of the model, and in the sources of all diagrams. Nothing else about a mark changes, a text mark keeps its
 * backup. A mark has exactly one change set, so the two sets never meet on the same place. All of it is one step for undo.
 */
class ModelChangeSetMerge {
  private final ClassmanModel_LIMO model;
  private final ModelMirrorEdit mirrorEdit;
  private final DiagramKinds kinds;

  ModelChangeSetMerge(ClassmanModel_LIMO model) {
    this.model = model;
    this.mirrorEdit = new ModelMirrorEdit(model);
    this.kinds = StandaloneClassmanServices.kindsOf(model);
  }

  /** Gives the marks of the change set {@code from} to the change set {@code to}. */
  void merge(String from, String to) {
    if (from.equals(to)) {
      return;
    }
    model.compose(() -> {
      mirrorEdit.apply(mirror -> new ChangeSetRenamer_V001().rename(mirror, from, to));
      renameNodeMarks(model.root(), from, to);
      renameDiagrams(from, to);
    });
  }

  /** Renames the marks of the packages and diagrams of the model tree. The classes were renamed with the mirror. */
  private void renameNodeMarks(Package_LIMO parent, String from, String to) {
    for (AbstractNode_LIMO node : parent.children()) {
      if (node instanceof Classifier_LIMO) {
        continue;
      }
      node.change.set(ChangeMarkRenamer_V001.renamed(node.change.get(), from, to));
      node.nameChange.set(ChangeMarkRenamer_V001.renamed(node.nameChange.get(), from, to));
      if (node instanceof Package_LIMO inner) {
        renameNodeMarks(inner, from, to);
      }
    }
  }

  private void renameDiagrams(String from, String to) {
    for (Diagram_LIMO diagram : model.diagrams()) {
      diagram.source.set(kinds.renamed(diagram.source.get(), from, to));
    }
  }
}
