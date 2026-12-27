package classman.app;

import classman.diagram.kind.SequenceDiagramKind;
import classman.diagram.sequencediagram.model.v001.change.SequenceStereotypeReferences_V001;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Deleting a stereotype of the profile: It is taken away from every class, and from every lifeline and fragment of the
 * sequence diagrams which has it, so that no diagram keeps an ID which leads nowhere. All of it is one step for undo.
 * The class diagrams need no change, they show the stereotype of the class of the model.
 */
class StereotypeDeletion {
  private final ClassmanModel_LIMO model;
  private final Stereotype_LIMO stereotype;
  private final SequenceStereotypeReferences_V001 references = new SequenceStereotypeReferences_V001();

  StereotypeDeletion(ClassmanModel_LIMO model, Stereotype_LIMO stereotype) {
    this.model = model;
    this.stereotype = stereotype;
  }

  /** @return what the user must be told before it is deleted, null if nobody has the stereotype */
  DeletionWarning warning() {
    List<DeletionWarningGroup> groups = new ArrayList<>();
    addGroup(groups, AppTexts.DELETION_STEREOTYPE_CLASSES, classesWithStereotype().stream()
      .map(ElementDescriptions::of).toList());
    addGroup(groups, AppTexts.DELETION_STEREOTYPE_DIAGRAMS, elementsInDiagrams());
    return groups.isEmpty() ? null : new DeletionWarning(
      AppTexts.deletionQuestion("stereotype", stereotype.name.get()), AppTexts.STEREOTYPE_DELETION_ALSO, groups);
  }

  void perform() {
    model.compose(() -> {
      for (Classifier_LIMO classifier : classesWithStereotype()) {
        classifier.stereotypeId.set(null);
      }
      for (Diagram_LIMO diagram : sequenceDiagrams()) {
        diagram.source.set(references.withoutIds(diagram.source.get(), Set.of(stereotype.id())));
      }
      model.removeStereotype(stereotype);
    });
  }

  private void addGroup(List<DeletionWarningGroup> groups, String title, List<String> lines) {
    if (!lines.isEmpty()) {
      groups.add(new DeletionWarningGroup(title, lines));
    }
  }

  private List<Classifier_LIMO> classesWithStereotype() {
    return model.classifiers().stream().filter(classifier -> stereotype.id().equals(classifier.stereotypeId.get())).toList();
  }

  private List<String> elementsInDiagrams() {
    List<String> lines = new ArrayList<>();
    for (Diagram_LIMO diagram : sequenceDiagrams()) {
      for (String user : references.describedUsersOfId(diagram.source.get(), stereotype.id())) {
        lines.add(user + " in diagram \"" + diagram.name.get() + "\"");
      }
    }
    return lines;
  }

  private List<Diagram_LIMO> sequenceDiagrams() {
    return model.diagrams().stream().filter(diagram -> diagram.kind().equals(SequenceDiagramKind.KEYWORD)).toList();
  }
}
