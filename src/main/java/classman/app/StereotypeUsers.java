package classman.app;

import classman.diagram.sequencediagram.model.v001.change.SequenceStereotypeReferences_V001;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.TaggedValue_LIMO;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.Metaclass_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import static classman.diagram.kind.SequenceDiagramKind.KIND_SEQUENCE;

/**
 * The elements which have a stereotype of the profile and lose it when the profile changes: the classes of the model,
 * and the lifelines and fragments of the sequence diagrams. Which of them lose it is told by the metaclass of the element:
 * all of them when the stereotype is deleted, those it no longer applies to when that is narrowed down. The tagged values
 * of those classes and lifelines whose key is one of the tag keys of the stereotype go with it, like they do when the
 * stereotype of an element is changed in an editor. The class diagrams need no change, they show the stereotype and the
 * tagged values of the class of the model.
 */
class StereotypeUsers {
  private final ClassmanModel_LIMO model;
  private final Stereotype_LIMO stereotype;
  private final Predicate<Metaclass_V001> isAffected;
  private final SequenceStereotypeReferences_V001 references = new SequenceStereotypeReferences_V001();

  /** @param isAffected tells for a metaclass whether the elements of it lose the stereotype */
  StereotypeUsers(ClassmanModel_LIMO model, Stereotype_LIMO stereotype, Predicate<Metaclass_V001> isAffected) {
    this.model = model;
    this.stereotype = stereotype;
    this.isAffected = isAffected;
  }

  /** @param question what the user is asked
   * @param confirmLabel the label of the button which goes ahead
   * @return what the user must be told before the stereotype is taken away, null if nobody loses it */
  DeletionWarning warning(String question, String confirmLabel) {
    List<DeletionWarningGroup> groups = new ArrayList<>();
    List<Classifier_LIMO> classifiers = affectedClassifiers();
    addGroup(groups, headingOf(classifiers), classifiers.stream().map(ElementDescriptions::of).toList());
    addGroup(groups, AppTexts.DELETION_STEREOTYPE_DIAGRAMS, elementsInDiagrams());
    List<String> taggedValues = taggedValuesWhichGo();
    addGroup(groups, AppTexts.DELETION_STEREOTYPE_TAGGED_VALUES, taggedValues);
    String lead = taggedValues.isEmpty() ? AppTexts.STEREOTYPE_DELETION_ALSO
      : AppTexts.STEREOTYPE_DELETION_WITH_TAGGED_VALUES;
    return groups.isEmpty() ? null : new DeletionWarning(question, lead, groups, confirmLabel);
  }

  /** Takes the stereotype away from the elements which lose it. It doesn't make an undo step of its own, the caller
   * composes it with what else it does. */
  void takeStereotypeAway() {
    for (Classifier_LIMO classifier : affectedClassifiers()) {
      classifier.stereotypeId.set(null);
      classifier.taggedValues.set(classifier.taggedValues.get().stream().filter(tag -> !isDefinedByStereotype(tag)).toList());
    }
    for (Diagram_LIMO diagram : sequenceDiagrams()) {
      diagram.source.set(references.withoutId(diagram.source.get(), stereotype.id(), stereotype.tagKeys.get(), isAffected));
    }
  }

  /** The heading names what the classifiers are: classes, interfaces or enums if they are all of one kind, else
   * classifiers. */
  private static String headingOf(List<Classifier_LIMO> classifiers) {
    Set<ClassKind_V001> kinds = classifiers.stream().map(Classifier_LIMO::kind).collect(Collectors.toSet());
    return kinds.size() == 1 ? AppTexts.classifiersOfKind(kinds.iterator().next())
      : AppTexts.DELETION_STEREOTYPE_CLASSIFIERS;
  }

  private void addGroup(List<DeletionWarningGroup> groups, String title, List<String> lines) {
    if (!lines.isEmpty()) {
      groups.add(new DeletionWarningGroup(title, lines));
    }
  }

  private List<Classifier_LIMO> affectedClassifiers() {
    return model.classifiers().stream()
      .filter(classifier -> stereotype.id().equals(classifier.stereotypeId.get()))
      .filter(classifier -> isAffected.test(Metaclass_V001.of(classifier.kind())))
      .toList();
  }

  private List<String> elementsInDiagrams() {
    List<String> lines = new ArrayList<>();
    for (Diagram_LIMO diagram : sequenceDiagrams()) {
      for (String user : references.describedUsersOfId(diagram.source.get(), stereotype.id(), isAffected)) {
        lines.add(user + " in diagram \"" + diagram.name.get() + "\"");
      }
    }
    return lines;
  }

  /** @return the tagged values which go with the stereotype, the ones of the classes first, then the ones of the lifelines */
  private List<String> taggedValuesWhichGo() {
    List<String> lines = new ArrayList<>();
    for (Classifier_LIMO classifier : affectedClassifiers()) {
      for (TaggedValue_LIMO tag : classifier.taggedValues.get()) {
        if (isDefinedByStereotype(tag)) {
          lines.add(ElementDescriptions.of(classifier) + ": " + textOf(tag));
        }
      }
    }
    for (Diagram_LIMO diagram : sequenceDiagrams()) {
      lines.addAll(references.describedTaggedValuesOfId(diagram.source.get(), stereotype.id(), stereotype.tagKeys.get(),
        " in diagram \"" + diagram.name.get() + "\"", isAffected));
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
    return model.diagrams().stream().filter(diagram -> diagram.kind().equals(KIND_SEQUENCE)).toList();
  }
}
