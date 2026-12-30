package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.Info_LIMO;
import classman.model.live.Method_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.TaggedValue_LIMO;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Finds the mark which an element of the model carries itself. What lies below it is not asked. */
final class ElementMarks {
  private ElementMarks() {
  }

  /** @return the mark which says that a change set added, removed or changed the element, null if there is none. An
   * addition or removal of the element comes before the change of a text. */
  static TreeMark of(AbstractElement_LIMO element) {
    ChangeModel_V001 elementMark = element.change.get();
    if (elementMark != null) {
      return new TreeMark(elementMark.changeSet, elementMark.type == ChangeType_V001.REMOVED);
    }
    if (element instanceof Classifier_LIMO classifier) {
      TreeMark classifierMark = classifierPartMark(classifier);
      if (classifierMark != null) {
        return classifierMark;
      }
    }
    TreeMark textMark = textChangesOf(element).stream()
      .filter(change -> change != null)
      .findFirst()
      .map(change -> new TreeMark(change.changeSet, false))
      .orElse(null);
    if (textMark == null && element instanceof AbstractMember_LIMO member) {
      return memberPartMark(member);
    }
    return textMark;
  }

  /** @return the mark of an info of the member, like [Pflicht], or of a parameter of a method */
  private static TreeMark memberPartMark(AbstractMember_LIMO member) {
    List<Info_LIMO> parts = new ArrayList<>(member.infos.get());
    if (member instanceof Method_LIMO method) {
      parts.addAll(method.parameters.get());
    }
    for (Info_LIMO part : parts) {
      if (part.change() != null) {
        return new TreeMark(part.change().changeSet, false);
      }
      if (part.textChange() != null) {
        return new TreeMark(part.textChange().changeSet, false);
      }
    }
    return null;
  }

  /** @return the mark of the stereotype or of a tagged value of the class, which the tree doesn't show as rows of their own */
  private static TreeMark classifierPartMark(Classifier_LIMO classifier) {
    if (classifier.stereotypeMark.get() != null) {
      return new TreeMark(classifier.stereotypeMark.get().changeSet, false);
    }
    for (TaggedValue_LIMO tag : classifier.taggedValues.get()) {
      if (tag.change() != null) {
        return new TreeMark(tag.change().changeSet, false);
      }
      for (TextChangeModel_V001 change : Arrays.asList(tag.keyChange(), tag.valueChange())) {
        if (change != null) {
          return new TreeMark(change.changeSet, false);
        }
      }
    }
    return null;
  }

  private static List<TextChangeModel_V001> textChangesOf(AbstractElement_LIMO element) {
    if (element instanceof AbstractMember_LIMO member) {
      return Arrays.asList(member.visibilityChange.get(), member.nameChange.get(), member.typeChange.get());
    }
    if (element instanceof Relation_LIMO relation) {
      return Arrays.asList(relation.fromMultiplicityChange.get(), relation.toMultiplicityChange.get(),
        relation.labelChange.get());
    }
    if (element instanceof Classifier_LIMO classifier) {
      return Arrays.asList(classifier.nameChange.get(), classifier.stereotypeTextChange.get());
    }
    if (element instanceof AbstractNode_LIMO node) {
      return Arrays.asList(node.nameChange.get());
    }
    return List.of();
  }
}
