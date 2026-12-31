package classman.app;

import classman.diagram.classdiagram.model.v001.change.ChangeResolver_V001;
import classman.diagram.common.model.v001.change.ChangeResolution_V001;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.ArrayList;
import java.util.List;

/**
 * Accepts or rejects the marks of one change set in the whole model: on the packages, classes, members, relations, tagged
 * values and stereotypes of the model, and in the sources of all diagrams. Accepting keeps what was added and the new
 * texts and takes out what was removed, rejecting does the opposite, as in a diagram. What goes takes along what depends
 * on it, see {@link ModelDeletion}. All of it is one step for undo.
 * <p>
 * The classes, members, relations, tagged values and stereotypes are resolved like those of a class diagram, see
 * {@link ModelMirrorEdit}.
 */
class ModelChangeResolution {
  private final ClassmanModel_LIMO model;
  private final ModelMirrorEdit mirrorEdit;
  private final DiagramKinds kinds;

  ModelChangeResolution(ClassmanModel_LIMO model) {
    this.model = model;
    this.mirrorEdit = new ModelMirrorEdit(model);
    this.kinds = StandaloneClassmanServices.kindsOf(model);
  }

  void resolve(String changeSet, ChangeResolution_V001 resolution) {
    model.compose(() -> {
      List<AbstractElement_LIMO> vanishing = resolveClassesAndRelations(changeSet, resolution);
      resolveNodes(model.root(), changeSet, resolution, vanishing);
      if (!vanishing.isEmpty()) {
        new ModelDeletion(model, outermost(vanishing), null).perform();
      }
      resolveDiagrams(changeSet, resolution);
    });
  }

  /** @return the classes and relations which the resolution takes out */
  private List<AbstractElement_LIMO> resolveClassesAndRelations(String changeSet, ChangeResolution_V001 resolution) {
    ChangeResolver_V001 resolver = new ChangeResolver_V001();
    return mirrorEdit.apply(mirror -> {
      if (resolution == ChangeResolution_V001.ACCEPT) {
        resolver.accept(mirror, changeSet);
      }
      else {
        resolver.reject(mirror, changeSet);
      }
    });
  }

  /** Resolves the marks of the packages and diagrams of the model tree. The classes were resolved with the mirror. */
  private void resolveNodes(Package_LIMO parent, String changeSet, ChangeResolution_V001 resolution,
                            List<AbstractElement_LIMO> vanishing) {
    for (AbstractNode_LIMO node : parent.children()) {
      if (node instanceof Classifier_LIMO) {
        continue;
      }
      if (resolution.removesElement(node.change.get(), changeSet)) {
        vanishing.add(node);
        continue;
      }
      resolveNodeMarks(node, changeSet, resolution);
      if (node instanceof Package_LIMO inner) {
        resolveNodes(inner, changeSet, resolution, vanishing);
      }
    }
  }

  private void resolveNodeMarks(AbstractNode_LIMO node, String changeSet, ChangeResolution_V001 resolution) {
    ChangeModel_V001 mark = node.change.get();
    if (mark != null && mark.changeSet.equals(changeSet)) {
      node.change.set(null);
    }
    TextChangeModel_V001 nameMark = node.nameChange.get();
    if (nameMark != null && nameMark.changeSet.equals(changeSet)) {
      if (resolution == ChangeResolution_V001.REJECT && nameMark.backup != null) {
        node.name.set(nameMark.backup);
      }
      node.nameChange.set(null);
    }
  }

  /** @return the elements which are not inside another one of them, because the deletion takes along what is below */
  private static List<AbstractElement_LIMO> outermost(List<AbstractElement_LIMO> elements) {
    List<AbstractElement_LIMO> outermost = new ArrayList<>();
    for (AbstractElement_LIMO element : elements) {
      boolean isInsideAnother = element instanceof AbstractNode_LIMO node && elements.stream()
        .anyMatch(other -> other != node && other instanceof AbstractNode_LIMO outer && node.isInsideOrSame(outer));
      if (!isInsideAnother) {
        outermost.add(element);
      }
    }
    return outermost;
  }

  /** Resolves the marks in the sources of the diagrams which are still there. */
  private void resolveDiagrams(String changeSet, ChangeResolution_V001 resolution) {
    for (Diagram_LIMO diagram : model.diagrams()) {
      String source = diagram.source.get();
      diagram.source.set(resolution == ChangeResolution_V001.ACCEPT ? kinds.accepted(source, changeSet)
        : kinds.rejected(source, changeSet));
    }
  }
}
