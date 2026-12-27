package classman.app;

import classman.diagram.kind.SequenceDiagramKind;
import classman.diagram.sequencediagram.model.v001.change.SequenceStereotypeReferences_V001;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.TaggedValue_LIMO;
import classman.model.v001.shared.ChangeType_V001;

import java.util.ArrayList;
import java.util.List;

/**
 * Deleting a stereotype of the profile: It is taken away from every class, and from every lifeline and fragment of the
 * sequence diagrams which has it, so that no diagram keeps an ID which leads nowhere. The tagged values of those classes
 * and lifelines whose key is one of the tag keys of the stereotype go with it, like they do when the stereotype of an
 * element is changed in an editor. All of it is one step for undo. The class diagrams need no change, they show the
 * stereotype and the tagged values of the class of the model.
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
    List<String> taggedValues = taggedValuesWhichGo();
    addGroup(groups, AppTexts.DELETION_STEREOTYPE_TAGGED_VALUES, taggedValues);
    String lead = taggedValues.isEmpty() ? AppTexts.STEREOTYPE_DELETION_ALSO
      : AppTexts.STEREOTYPE_DELETION_WITH_TAGGED_VALUES;
    return groups.isEmpty() ? null : new DeletionWarning(
      AppTexts.deletionQuestion("stereotype", stereotype.name.get()), lead, groups);
  }

  void perform() {
    model.compose(() -> {
      for (Classifier_LIMO classifier : classesWithStereotype()) {
        classifier.stereotypeId.set(null);
        classifier.taggedValues.set(classifier.taggedValues.get().stream().filter(tag -> !isDefinedByStereotype(tag))
          .toList());
      }
      for (Diagram_LIMO diagram : sequenceDiagrams()) {
        diagram.source.set(references.withoutId(diagram.source.get(), stereotype.id(), stereotype.tagKeys.get()));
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

  /** @return the tagged values which go with the stereotype, the ones of the classes first, then the ones of the lifelines */
  private List<String> taggedValuesWhichGo() {
    List<String> lines = new ArrayList<>();
    for (Classifier_LIMO classifier : classesWithStereotype()) {
      for (TaggedValue_LIMO tag : classifier.taggedValues.get()) {
        if (isDefinedByStereotype(tag)) {
          lines.add(ElementDescriptions.of(classifier) + ": " + textOf(tag));
        }
      }
    }
    for (Diagram_LIMO diagram : sequenceDiagrams()) {
      lines.addAll(references.describedTaggedValuesOfId(diagram.source.get(), stereotype.id(), stereotype.tagKeys.get(),
        " in diagram \"" + diagram.name.get() + "\""));
    }
    return lines;
  }

  /** A tagged value which a change set has removed already is left alone, its removal is recorded. */
  private boolean isDefinedByStereotype(TaggedValue_LIMO tag) {
    boolean isRemovedAlready = tag.change() != null && tag.change().type == ChangeType_V001.REMOVED;
    return !isRemovedAlready && stereotype.tagKeys.get().contains(tag.key());
  }

  private static String textOf(TaggedValue_LIMO tag) {
    return tag.value() == null || tag.value().isEmpty() ? tag.key() : tag.key() + "=" + tag.value();
  }

  private List<Diagram_LIMO> sequenceDiagrams() {
    return model.diagrams().stream().filter(diagram -> diagram.kind().equals(SequenceDiagramKind.KEYWORD)).toList();
  }
}
